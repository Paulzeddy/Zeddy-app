package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ArcadeDao {
    @Query("SELECT * FROM game_records")
    fun observeAllRecords(): Flow<List<GameRecordEntity>>

    @Query("SELECT * FROM game_records WHERE gameId = :gameId LIMIT 1")
    suspend fun getRecord(gameId: String): GameRecordEntity?

    @Query("SELECT * FROM game_records")
    suspend fun getAllRecordsOnce(): List<GameRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: GameRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecords(records: List<GameRecordEntity>)

    @Query("DELETE FROM game_records")
    suspend fun clearAllRecords()

    @Query("SELECT * FROM achievements")
    fun observeAllAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAllAchievementsOnce(): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievements(items: List<AchievementEntity>)

    @Query("DELETE FROM achievements")
    suspend fun clearAllAchievements()

    @Query("SELECT * FROM daily_challenges WHERE dateKey = :dateKey ORDER BY slotIndex ASC")
    fun observeDailyChallenges(dateKey: String): Flow<List<DailyChallengeEntity>>

    @Query("SELECT * FROM daily_challenges WHERE dateKey = :dateKey ORDER BY slotIndex ASC")
    suspend fun getDailyChallengesOnce(dateKey: String): List<DailyChallengeEntity>

    @Query("SELECT * FROM daily_challenges")
    suspend fun getAllDailyChallengesOnce(): List<DailyChallengeEntity>

    @Query("SELECT COUNT(*) FROM daily_challenges WHERE completed = 1")
    suspend fun countCompletedDailies(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyChallenges(items: List<DailyChallengeEntity>)

    @Query("DELETE FROM daily_challenges")
    suspend fun clearDailyChallenges()

    @Query("SELECT * FROM player_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM soccer_career WHERE id = 1 LIMIT 1")
    fun observeSoccerCareer(): Flow<SoccerCareerEntity?>

    @Query("SELECT * FROM soccer_career WHERE id = 1 LIMIT 1")
    suspend fun getSoccerCareerOnce(): SoccerCareerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSoccerCareer(career: SoccerCareerEntity)

    @Query("SELECT * FROM local_leaderboard ORDER BY score DESC, achievedAt DESC LIMIT 120")
    fun observeTopLeaderboard(): Flow<List<LocalLeaderboardEntity>>

    @Query("SELECT * FROM local_leaderboard ORDER BY score DESC, achievedAt DESC LIMIT 200")
    suspend fun getAllLeaderboardOnce(): List<LocalLeaderboardEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaderboardEntry(entry: LocalLeaderboardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaderboardEntries(entries: List<LocalLeaderboardEntity>)

    @Query("DELETE FROM local_leaderboard")
    suspend fun clearLeaderboard()
}
