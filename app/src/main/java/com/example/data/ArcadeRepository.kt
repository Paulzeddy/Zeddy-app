package com.example.data

import com.example.model.GameCategory
import com.example.model.GameRegistry
import com.example.util.ArcadeBackupPayload
import com.example.util.ProgressBackupHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ArcadeRepository(private val dao: ArcadeDao) {

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun yesterdayKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    val allRecords: Flow<Map<String, GameRecordEntity>> =
        dao.observeAllRecords().map { list -> list.associateBy { it.gameId } }

    val allAchievements: Flow<Map<String, AchievementEntity>> =
        dao.observeAllAchievements().map { list -> list.associateBy { it.achievementId } }

    val profile: Flow<PlayerProfileEntity> =
        dao.observeProfile().map { it ?: PlayerProfileEntity() }

    val leaderboard: Flow<List<LocalLeaderboardEntity>> =
        dao.observeTopLeaderboard()

    fun observeTodayChallenges(): Flow<List<DailyChallengeEntity>> =
        dao.observeDailyChallenges(todayKey())

    suspend fun ensureInitialized() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
        val dateKey = todayKey()
        val existingDailies = dao.getDailyChallengesOnce(dateKey)
        if (existingDailies.size < 3) {
            val seed = dateKey.hashCode() and 0x7FFFFFFF
            val categories = GameCategory.entries
            val chosen = List(3) { slot ->
                val cat = categories[(seed + slot * 2) % categories.size]
                val pool = GameRegistry.getByCategory(cat)
                val game = pool[(seed / (slot + 1) + slot * 7) % pool.size]
                val multiplier = when (slot) {
                    0 -> 1.0f
                    1 -> 1.4f
                    else -> 1.9f
                }
                DailyChallengeEntity(
                    challengeKey = "${dateKey}_$slot",
                    dateKey = dateKey,
                    slotIndex = slot,
                    gameId = game.id,
                    targetScore = (game.dailyTargetBase * multiplier).toInt().coerceAtLeast(50)
                )
            }
            dao.upsertDailyChallenges(chosen)
        }
        recomputeAchievements(singleRunHigh = 0)
    }

    suspend fun toggleFavorite(gameId: String) {
        val current = dao.getRecord(gameId) ?: GameRecordEntity(gameId = gameId)
        dao.upsertRecord(current.copy(isFavorite = !current.isFavorite))
        recomputeAchievements(singleRunHigh = 0)
    }

    suspend fun recordGameOpened(gameId: String) {
        val now = System.currentTimeMillis()
        val current = dao.getRecord(gameId) ?: GameRecordEntity(gameId = gameId)
        dao.upsertRecord(current.copy(lastPlayedAt = now))
        touchDailyStreak()
    }

    suspend fun recordSessionResult(
        gameId: String,
        score: Int,
        won: Boolean,
        difficulty: Int
    ): Int {
        val now = System.currentTimeMillis()
        val current = dao.getRecord(gameId) ?: GameRecordEntity(gameId = gameId)
        val newHigh = maxOf(current.highScore, score)
        val updated = current.copy(
            highScore = newHigh,
            totalScore = current.totalScore + score.coerceAtLeast(0),
            timesPlayed = current.timesPlayed + 1,
            timesCompleted = current.timesCompleted + if (won) 1 else 0,
            lastPlayedAt = now,
            preferredDifficulty = difficulty
        )
        dao.upsertRecord(updated)

        // Update daily challenges if this game matches any today slot
        val dateKey = todayKey()
        val dailies = dao.getDailyChallengesOnce(dateKey)
        var dailyBonusXp = 0
        val updatedDailies = dailies.map { challenge ->
            if (challenge.gameId == gameId) {
                val newlyCompleted = !challenge.completed && (score >= challenge.targetScore || won)
                if (newlyCompleted) dailyBonusXp += 150
                challenge.copy(
                    bestScore = maxOf(challenge.bestScore, score),
                    completed = challenge.completed || score >= challenge.targetScore || won
                )
            } else {
                challenge
            }
        }
        if (updatedDailies != dailies) {
            dao.upsertDailyChallenges(updatedDailies)
        }

        val earnedXp = 15 + (score / 25).coerceAtMost(80) + (if (won) 40 else 0) + dailyBonusXp
        val earnedCoins = (score / 12).coerceIn(10, 140) + (if (won) 45 else 0) + (if (dailyBonusXp > 0) 60 else 0)
        touchDailyStreak(addXp = earnedXp, addCoins = earnedCoins)

        // Record Local Family & Friends Leaderboard entry when score > 0
        if (score > 0) {
            val activeProf = dao.getProfileOnce() ?: PlayerProfileEntity()
            dao.insertLeaderboardEntry(
                LocalLeaderboardEntity(
                    gameId = gameId,
                    playerName = activeProf.playerName,
                    avatarIndex = activeProf.avatarIndex,
                    score = score,
                    achievedAt = now
                )
            )
        }

        val achievementXp = recomputeAchievements(singleRunHigh = score)
        if (achievementXp > 0) {
            val prof = dao.getProfileOnce() ?: PlayerProfileEntity()
            dao.upsertProfile(
                prof.copy(
                    totalXp = prof.totalXp + achievementXp,
                    arcadeCoins = prof.arcadeCoins + achievementXp / 2
                )
            )
        }
        return earnedXp + achievementXp
    }

    private suspend fun touchDailyStreak(addXp: Int = 0, addCoins: Int = 0) {
        val prof = dao.getProfileOnce() ?: PlayerProfileEntity()
        val today = todayKey()
        val yesterday = yesterdayKey()
        val newStreak = when (prof.lastActiveDate) {
            today -> maxOf(1, prof.currentStreak)
            yesterday -> prof.currentStreak + 1
            else -> 1
        }
        val bestStreak = maxOf(prof.bestStreak, newStreak)
        dao.upsertProfile(
            prof.copy(
                currentStreak = newStreak,
                bestStreak = bestStreak,
                lastActiveDate = today,
                totalXp = prof.totalXp + addXp,
                arcadeCoins = prof.arcadeCoins + addCoins
            )
        )
    }

    private suspend fun recomputeAchievements(singleRunHigh: Int): Int {
        val records = dao.getAllRecordsOnce()
        val prof = dao.getProfileOnce() ?: PlayerProfileEntity()
        val existing = dao.getAllAchievementsOnce().associateBy { it.achievementId }
        val completedDailies = dao.countCompletedDailies()

        val uniquePlayed = records.count { it.timesPlayed > 0 }
        val totalPlays = records.sumOf { it.timesPlayed }
        val totalWins = records.sumOf { it.timesCompleted }
        val totalScore = records.sumOf { it.totalScore }.toInt()
        val favCount = records.count { it.isFavorite }
        val maxSingleScore = maxOf(singleRunHigh, records.maxOfOrNull { it.highScore } ?: 0)
        val categoriesPlayed = records
            .filter { it.timesPlayed > 0 }
            .mapNotNull { GameRegistry.byId[it.gameId]?.category }
            .distinct()
            .size

        var bonusXp = 0
        val now = System.currentTimeMillis()
        val updated = GameRegistry.achievements.map { def ->
            val prev = existing[def.id]
            val rawProgress = when (def.id) {
                "first_play", "plays_10", "plays_50", "plays_200" -> totalPlays
                "explorer_5", "explorer_15", "explorer_35", "explorer_100" -> uniquePlayed
                "wins_1", "wins_10", "wins_50" -> totalWins
                "score_1k", "score_10k", "score_50k" -> totalScore
                "favorites_5" -> favCount
                "all_categories" -> categoriesPlayed
                "daily_1", "daily_7" -> completedDailies
                "streak_3" -> prof.bestStreak
                "high_score_500" -> maxSingleScore
                else -> 0
            }.coerceAtMost(def.target)

            val wasUnlocked = prev?.unlockedAt != null
            val isUnlockedNow = wasUnlocked || rawProgress >= def.target
            if (!wasUnlocked && isUnlockedNow) {
                bonusXp += def.xpReward
            }
            AchievementEntity(
                achievementId = def.id,
                progress = rawProgress,
                target = def.target,
                unlockedAt = if (isUnlockedNow) (prev?.unlockedAt ?: now) else null
            )
        }
        dao.upsertAchievements(updated)
        return bonusXp
    }

    suspend fun updateProfileName(name: String) {
        val prof = dao.getProfileOnce() ?: PlayerProfileEntity()
        val cleaned = name.trim().ifEmpty { "Player One" }.take(24)
        dao.upsertProfile(prof.copy(playerName = cleaned))
    }

    suspend fun updateThemeMode(mode: Int) {
        val prof = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(prof.copy(darkThemeMode = mode.coerceIn(0, 5)))
    }

    suspend fun updateHaptics(enabled: Boolean) {
        val prof = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(prof.copy(hapticsEnabled = enabled))
    }

    suspend fun updateSoundEffects(enabled: Boolean) {
        val prof = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(prof.copy(soundEffectsEnabled = enabled))
    }

    suspend fun updateAvatarIndex(index: Int) {
        val prof = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(prof.copy(avatarIndex = index.coerceIn(0, 7)))
    }

    suspend fun updateMusicEnabled(enabled: Boolean) {
        val prof = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(prof.copy(musicEnabled = enabled))
    }

    suspend fun updateMusicPlaylistMode(mode: Int) {
        val prof = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(prof.copy(musicPlaylistMode = mode.coerceIn(0, 3)))
    }

    suspend fun updateOnlineRadioEnabled(enabled: Boolean) {
        val prof = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(prof.copy(onlineRadioEnabled = enabled))
    }

    suspend fun buyOrEquipBoardTheme(themeIndex: Int, price: Int): Boolean {
        val prof = dao.getProfileOnce() ?: PlayerProfileEntity()
        val owned = prof.ownedBoardThemes.split(",").mapNotNull { it.trim().toIntOrNull() }.toMutableSet()
        owned.add(0)
        if (themeIndex in owned) {
            dao.upsertProfile(prof.copy(selectedBoardTheme = themeIndex))
            return true
        }
        if (prof.arcadeCoins < price) return false
        owned.add(themeIndex)
        dao.upsertProfile(
            prof.copy(
                arcadeCoins = prof.arcadeCoins - price,
                selectedBoardTheme = themeIndex,
                ownedBoardThemes = owned.sorted().joinToString(",")
            )
        )
        return true
    }

    suspend fun buyOrEquipTitle(title: String, price: Int): Boolean {
        val prof = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (prof.activePlayerTitle == title) return true
        if (prof.arcadeCoins < price) return false
        dao.upsertProfile(
            prof.copy(
                arcadeCoins = prof.arcadeCoins - price,
                activePlayerTitle = title
            )
        )
        return true
    }

    suspend fun exportBackupJson(): String {
        val payload = ArcadeBackupPayload(
            profile = dao.getProfileOnce() ?: PlayerProfileEntity(),
            records = dao.getAllRecordsOnce(),
            achievements = dao.getAllAchievementsOnce(),
            dailyChallenges = dao.getAllDailyChallengesOnce(),
            soccerCareer = dao.getSoccerCareerOnce(),
            leaderboard = dao.getAllLeaderboardOnce()
        )
        return ProgressBackupHelper.serialize(payload)
    }

    suspend fun importBackupJson(jsonText: String): Result<Int> = runCatching {
        val payload = ProgressBackupHelper.deserialize(jsonText)
        dao.clearAllRecords()
        dao.clearAllAchievements()
        dao.clearDailyChallenges()
        dao.clearLeaderboard()
        dao.upsertProfile(payload.profile)
        if (payload.records.isNotEmpty()) dao.upsertRecords(payload.records)
        if (payload.achievements.isNotEmpty()) dao.upsertAchievements(payload.achievements)
        if (payload.dailyChallenges.isNotEmpty()) dao.upsertDailyChallenges(payload.dailyChallenges)
        if (payload.leaderboard.isNotEmpty()) dao.insertLeaderboardEntries(payload.leaderboard)
        payload.soccerCareer?.let { dao.upsertSoccerCareer(it) }
        ensureInitialized()
        payload.records.size
    }

    suspend fun resetAllStats() {
        dao.clearAllRecords()
        dao.clearAllAchievements()
        dao.clearDailyChallenges()
        dao.clearLeaderboard()
        val prof = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            prof.copy(currentStreak = 0, bestStreak = 0, lastActiveDate = "", totalXp = 0, avatarIndex = 0)
        )
        ensureInitialized()
    }
}
