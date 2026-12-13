package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        GameRecordEntity::class,
        AchievementEntity::class,
        DailyChallengeEntity::class,
        PlayerProfileEntity::class,
        SoccerCareerEntity::class,
        LocalLeaderboardEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class ArcadeDatabase : RoomDatabase() {
    abstract fun arcadeDao(): ArcadeDao

    companion object {
        @Volatile
        private var INSTANCE: ArcadeDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_profile ADD COLUMN avatarIndex INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `soccer_career` (
                        `id` INTEGER NOT NULL,
                        `coins` INTEGER NOT NULL,
                        `kitIndex` INTEGER NOT NULL,
                        `division` INTEGER NOT NULL,
                        `matchesWon` INTEGER NOT NULL,
                        `totalGoals` INTEGER NOT NULL,
                        `squadJson` TEXT NOT NULL,
                        `ownedMarketIds` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE soccer_career ADD COLUMN activeTournamentId TEXT NOT NULL DEFAULT 'LEAGUE'")
                db.execSQL("ALTER TABLE soccer_career ADD COLUMN tournamentRound INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE soccer_career ADD COLUMN wonCupsJson TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_profile ADD COLUMN arcadeCoins INTEGER NOT NULL DEFAULT 250")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN selectedBoardTheme INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN ownedBoardThemes TEXT NOT NULL DEFAULT '0'")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN musicEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN activePlayerTitle TEXT NOT NULL DEFAULT 'Arcade Rookie'")

                db.execSQL("ALTER TABLE soccer_career ADD COLUMN clubName TEXT NOT NULL DEFAULT 'Zeddy FC'")
                db.execSQL("ALTER TABLE soccer_career ADD COLUMN formationId TEXT NOT NULL DEFAULT '4-3-3'")
                db.execSQL("ALTER TABLE soccer_career ADD COLUMN stadiumLevel INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE soccer_career ADD COLUMN commentaryVoiceEnabled INTEGER NOT NULL DEFAULT 1")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `local_leaderboard` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `gameId` TEXT NOT NULL,
                        `playerName` TEXT NOT NULL,
                        `avatarIndex` INTEGER NOT NULL,
                        `score` INTEGER NOT NULL,
                        `achievedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_profile ADD COLUMN musicPlaylistMode INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN onlineRadioEnabled INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE soccer_career ADD COLUMN matchesPlayed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE soccer_career ADD COLUMN matchesDrawn INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE soccer_career ADD COLUMN kitPrimaryIndex INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE soccer_career ADD COLUMN kitTrimIndex INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE soccer_career ADD COLUMN kitPattern INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE soccer_career ADD COLUMN crestIconIndex INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE soccer_career ADD COLUMN topScorersJson TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): ArcadeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ArcadeDatabase::class.java,
                    "mega_arcade_offline.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
