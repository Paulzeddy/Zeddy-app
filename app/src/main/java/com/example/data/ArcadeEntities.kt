package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_records")
data class GameRecordEntity(
    @PrimaryKey val gameId: String,
    val highScore: Int = 0,
    val totalScore: Long = 0L,
    val timesPlayed: Int = 0,
    val timesCompleted: Int = 0,
    val isFavorite: Boolean = false,
    val lastPlayedAt: Long = 0L,
    val preferredDifficulty: Int = 1
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val achievementId: String,
    val progress: Int = 0,
    val target: Int = 1,
    val unlockedAt: Long? = null
)

@Entity(tableName = "daily_challenges")
data class DailyChallengeEntity(
    @PrimaryKey val challengeKey: String,
    val dateKey: String,
    val slotIndex: Int,
    val gameId: String,
    val targetScore: Int,
    val bestScore: Int = 0,
    val completed: Boolean = false
)

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val playerName: String = "Player One",
    val darkThemeMode: Int = 1, // 0=System, 1=Neon Midnight, 2=Light Crisp, 3=Emerald Stadium, 4=Royal Gold, 5=Sunset Cyber
    val hapticsEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastActiveDate: String = "",
    val totalXp: Int = 0,
    val avatarIndex: Int = 0,
    val arcadeCoins: Int = 250,
    val selectedBoardTheme: Int = 0,
    val ownedBoardThemes: String = "0",
    val musicEnabled: Boolean = false,
    val activePlayerTitle: String = "Arcade Rookie",
    val musicPlaylistMode: Int = 0, // 0=Auto-DJ, 1=Arcade Action, 2=Stadium Hype, 3=Chill Puzzle
    val onlineRadioEnabled: Boolean = false
)

@Entity(tableName = "soccer_career")
data class SoccerCareerEntity(
    @PrimaryKey val id: Int = 1,
    val coins: Int = 500,
    val kitIndex: Int = 0,
    val division: Int = 1,
    val matchesWon: Int = 0,
    val totalGoals: Int = 0,
    val squadJson: String = "",
    val ownedMarketIds: String = "",
    val activeTournamentId: String = "LEAGUE",
    val tournamentRound: Int = 0,
    val wonCupsJson: String = "",
    val clubName: String = "Zeddy FC",
    val formationId: String = "4-3-3",
    val stadiumLevel: Int = 1,
    val commentaryVoiceEnabled: Boolean = true,
    val matchesPlayed: Int = 0,
    val matchesDrawn: Int = 0,
    val kitPrimaryIndex: Int = 0,
    val kitTrimIndex: Int = 0,
    val kitPattern: Int = 0,
    val crestIconIndex: Int = 0,
    val topScorersJson: String = ""
)

@Entity(tableName = "local_leaderboard")
data class LocalLeaderboardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameId: String,
    val playerName: String,
    val avatarIndex: Int = 0,
    val score: Int,
    val achievedAt: Long = System.currentTimeMillis()
)
