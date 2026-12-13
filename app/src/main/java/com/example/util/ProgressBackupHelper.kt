package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.AchievementEntity
import com.example.data.DailyChallengeEntity
import com.example.data.GameRecordEntity
import com.example.data.LocalLeaderboardEntity
import com.example.data.PlayerProfileEntity
import com.example.data.SoccerCareerEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class ArcadeBackupPayload(
    val profile: PlayerProfileEntity,
    val records: List<GameRecordEntity>,
    val achievements: List<AchievementEntity>,
    val dailyChallenges: List<DailyChallengeEntity>,
    val soccerCareer: SoccerCareerEntity? = null,
    val leaderboard: List<LocalLeaderboardEntity> = emptyList()
)

/**
 * 100% offline JSON backup & restore utility using Android Storage Access Framework (zero permissions).
 * Fully backwards-compatible with v1 and v2 backup files.
 */
object ProgressBackupHelper {

    private const val FORMAT_VERSION = 4

    fun serialize(payload: ArcadeBackupPayload): String {
        val root = JSONObject().apply {
            put("app", "Jean Paul Zeddy's Game")
            put("formatVersion", FORMAT_VERSION)
            put("exportedAt", System.currentTimeMillis())

            put("profile", JSONObject().apply {
                put("playerName", payload.profile.playerName)
                put("darkThemeMode", payload.profile.darkThemeMode)
                put("hapticsEnabled", payload.profile.hapticsEnabled)
                put("soundEffectsEnabled", payload.profile.soundEffectsEnabled)
                put("currentStreak", payload.profile.currentStreak)
                put("bestStreak", payload.profile.bestStreak)
                put("lastActiveDate", payload.profile.lastActiveDate)
                put("totalXp", payload.profile.totalXp)
                put("avatarIndex", payload.profile.avatarIndex)
                put("arcadeCoins", payload.profile.arcadeCoins)
                put("selectedBoardTheme", payload.profile.selectedBoardTheme)
                put("ownedBoardThemes", payload.profile.ownedBoardThemes)
                put("musicEnabled", payload.profile.musicEnabled)
                put("activePlayerTitle", payload.profile.activePlayerTitle)
                put("musicPlaylistMode", payload.profile.musicPlaylistMode)
                put("onlineRadioEnabled", payload.profile.onlineRadioEnabled)
            })

            put("records", JSONArray().apply {
                payload.records.forEach { r ->
                    put(JSONObject().apply {
                        put("gameId", r.gameId)
                        put("highScore", r.highScore)
                        put("totalScore", r.totalScore)
                        put("timesPlayed", r.timesPlayed)
                        put("timesCompleted", r.timesCompleted)
                        put("isFavorite", r.isFavorite)
                        put("lastPlayedAt", r.lastPlayedAt)
                        put("preferredDifficulty", r.preferredDifficulty)
                    })
                }
            })

            put("achievements", JSONArray().apply {
                payload.achievements.forEach { a ->
                    put(JSONObject().apply {
                        put("achievementId", a.achievementId)
                        put("progress", a.progress)
                        put("target", a.target)
                        if (a.unlockedAt != null) put("unlockedAt", a.unlockedAt)
                    })
                }
            })

            put("dailyChallenges", JSONArray().apply {
                payload.dailyChallenges.forEach { d ->
                    put(JSONObject().apply {
                        put("challengeKey", d.challengeKey)
                        put("dateKey", d.dateKey)
                        put("slotIndex", d.slotIndex)
                        put("gameId", d.gameId)
                        put("targetScore", d.targetScore)
                        put("bestScore", d.bestScore)
                        put("completed", d.completed)
                    })
                }
            })

            payload.soccerCareer?.let { sc ->
                put("soccerCareer", JSONObject().apply {
                    put("coins", sc.coins)
                    put("kitIndex", sc.kitIndex)
                    put("division", sc.division)
                    put("matchesWon", sc.matchesWon)
                    put("totalGoals", sc.totalGoals)
                    put("squadJson", sc.squadJson)
                    put("ownedMarketIds", sc.ownedMarketIds)
                    put("activeTournamentId", sc.activeTournamentId)
                    put("tournamentRound", sc.tournamentRound)
                    put("wonCupsJson", sc.wonCupsJson)
                    put("clubName", sc.clubName)
                    put("formationId", sc.formationId)
                    put("stadiumLevel", sc.stadiumLevel)
                    put("commentaryVoiceEnabled", sc.commentaryVoiceEnabled)
                    put("matchesPlayed", sc.matchesPlayed)
                    put("matchesDrawn", sc.matchesDrawn)
                    put("kitPrimaryIndex", sc.kitPrimaryIndex)
                    put("kitTrimIndex", sc.kitTrimIndex)
                    put("kitPattern", sc.kitPattern)
                    put("crestIconIndex", sc.crestIconIndex)
                    put("topScorersJson", sc.topScorersJson)
                })
            }

            put("leaderboard", JSONArray().apply {
                payload.leaderboard.forEach { lb ->
                    put(JSONObject().apply {
                        put("gameId", lb.gameId)
                        put("playerName", lb.playerName)
                        put("avatarIndex", lb.avatarIndex)
                        put("score", lb.score)
                        put("achievedAt", lb.achievedAt)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun deserialize(jsonText: String): ArcadeBackupPayload {
        val root = JSONObject(jsonText)
        val pObj = root.optJSONObject("profile") ?: JSONObject()
        val profile = PlayerProfileEntity(
            id = 1,
            playerName = pObj.optString("playerName", "Player One").trim().ifEmpty { "Player One" }.take(24),
            darkThemeMode = pObj.optInt("darkThemeMode", 1).coerceIn(0, 5),
            hapticsEnabled = pObj.optBoolean("hapticsEnabled", true),
            soundEffectsEnabled = pObj.optBoolean("soundEffectsEnabled", true),
            currentStreak = pObj.optInt("currentStreak", 0).coerceAtLeast(0),
            bestStreak = pObj.optInt("bestStreak", 0).coerceAtLeast(0),
            lastActiveDate = pObj.optString("lastActiveDate", ""),
            totalXp = pObj.optInt("totalXp", 0).coerceAtLeast(0),
            avatarIndex = pObj.optInt("avatarIndex", 0).coerceIn(0, 7),
            arcadeCoins = pObj.optInt("arcadeCoins", 250).coerceAtLeast(0),
            selectedBoardTheme = pObj.optInt("selectedBoardTheme", 0).coerceIn(0, 4),
            ownedBoardThemes = pObj.optString("ownedBoardThemes", "0").ifBlank { "0" },
            musicEnabled = pObj.optBoolean("musicEnabled", false),
            activePlayerTitle = pObj.optString("activePlayerTitle", "Arcade Rookie").ifBlank { "Arcade Rookie" },
            musicPlaylistMode = pObj.optInt("musicPlaylistMode", 0).coerceIn(0, 3),
            onlineRadioEnabled = pObj.optBoolean("onlineRadioEnabled", false)
        )

        val records = mutableListOf<GameRecordEntity>()
        val recArr = root.optJSONArray("records")
        if (recArr != null) {
            for (i in 0 until recArr.length()) {
                val o = recArr.optJSONObject(i) ?: continue
                val gameId = o.optString("gameId", "")
                if (gameId.isBlank()) continue
                records.add(
                    GameRecordEntity(
                        gameId = gameId,
                        highScore = o.optInt("highScore", 0).coerceAtLeast(0),
                        totalScore = o.optLong("totalScore", 0L).coerceAtLeast(0L),
                        timesPlayed = o.optInt("timesPlayed", 0).coerceAtLeast(0),
                        timesCompleted = o.optInt("timesCompleted", 0).coerceAtLeast(0),
                        isFavorite = o.optBoolean("isFavorite", false),
                        lastPlayedAt = o.optLong("lastPlayedAt", 0L).coerceAtLeast(0L),
                        preferredDifficulty = o.optInt("preferredDifficulty", 1).coerceIn(1, 3)
                    )
                )
            }
        }

        val achievements = mutableListOf<AchievementEntity>()
        val achArr = root.optJSONArray("achievements")
        if (achArr != null) {
            for (i in 0 until achArr.length()) {
                val o = achArr.optJSONObject(i) ?: continue
                val id = o.optString("achievementId", "")
                if (id.isBlank()) continue
                achievements.add(
                    AchievementEntity(
                        achievementId = id,
                        progress = o.optInt("progress", 0).coerceAtLeast(0),
                        target = o.optInt("target", 1).coerceAtLeast(1),
                        unlockedAt = if (o.has("unlockedAt") && !o.isNull("unlockedAt")) o.optLong("unlockedAt") else null
                    )
                )
            }
        }

        val dailies = mutableListOf<DailyChallengeEntity>()
        val dailyArr = root.optJSONArray("dailyChallenges")
        if (dailyArr != null) {
            for (i in 0 until dailyArr.length()) {
                val o = dailyArr.optJSONObject(i) ?: continue
                val key = o.optString("challengeKey", "")
                if (key.isBlank()) continue
                dailies.add(
                    DailyChallengeEntity(
                        challengeKey = key,
                        dateKey = o.optString("dateKey", ""),
                        slotIndex = o.optInt("slotIndex", 0),
                        gameId = o.optString("gameId", ""),
                        targetScore = o.optInt("targetScore", 100).coerceAtLeast(50),
                        bestScore = o.optInt("bestScore", 0).coerceAtLeast(0),
                        completed = o.optBoolean("completed", false)
                    )
                )
            }
        }

        val soccerObj = root.optJSONObject("soccerCareer")
        val soccerCareer = soccerObj?.let { sc ->
            SoccerCareerEntity(
                id = 1,
                coins = sc.optInt("coins", 500).coerceAtLeast(0),
                kitIndex = sc.optInt("kitIndex", 0).coerceAtLeast(0),
                division = sc.optInt("division", 1).coerceAtLeast(1),
                matchesWon = sc.optInt("matchesWon", 0).coerceAtLeast(0),
                totalGoals = sc.optInt("totalGoals", 0).coerceAtLeast(0),
                squadJson = sc.optString("squadJson", ""),
                ownedMarketIds = sc.optString("ownedMarketIds", ""),
                activeTournamentId = sc.optString("activeTournamentId", "LEAGUE"),
                tournamentRound = sc.optInt("tournamentRound", 0).coerceAtLeast(0),
                wonCupsJson = sc.optString("wonCupsJson", ""),
                clubName = sc.optString("clubName", "Zeddy FC").ifBlank { "Zeddy FC" },
                formationId = sc.optString("formationId", "4-3-3").ifBlank { "4-3-3" },
                stadiumLevel = sc.optInt("stadiumLevel", 1).coerceIn(1, 5),
                commentaryVoiceEnabled = sc.optBoolean("commentaryVoiceEnabled", true),
                matchesPlayed = sc.optInt("matchesPlayed", 0).coerceAtLeast(0),
                matchesDrawn = sc.optInt("matchesDrawn", 0).coerceAtLeast(0),
                kitPrimaryIndex = sc.optInt("kitPrimaryIndex", 0).coerceIn(0, 7),
                kitTrimIndex = sc.optInt("kitTrimIndex", 0).coerceIn(0, 7),
                kitPattern = sc.optInt("kitPattern", 0).coerceIn(0, 3),
                crestIconIndex = sc.optInt("crestIconIndex", 0).coerceIn(0, 5),
                topScorersJson = sc.optString("topScorersJson", "")
            )
        }

        val leaderboard = mutableListOf<LocalLeaderboardEntity>()
        val lbArr = root.optJSONArray("leaderboard")
        if (lbArr != null) {
            for (i in 0 until lbArr.length()) {
                val o = lbArr.optJSONObject(i) ?: continue
                val gid = o.optString("gameId", "")
                if (gid.isBlank()) continue
                leaderboard.add(
                    LocalLeaderboardEntity(
                        gameId = gid,
                        playerName = o.optString("playerName", "Player").ifBlank { "Player" },
                        avatarIndex = o.optInt("avatarIndex", 0).coerceIn(0, 7),
                        score = o.optInt("score", 0).coerceAtLeast(0),
                        achievedAt = o.optLong("achievedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        return ArcadeBackupPayload(
            profile = profile,
            records = records,
            achievements = achievements,
            dailyChallenges = dailies,
            soccerCareer = soccerCareer,
            leaderboard = leaderboard
        )
    }

    suspend fun writeToUri(context: Context, uri: Uri, jsonText: String): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(jsonText.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Unable to open destination file")
        }
    }

    suspend fun readFromUri(context: Context, uri: Uri): Result<String> = runCatching {
        withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to open backup file")
        }
    }
}
