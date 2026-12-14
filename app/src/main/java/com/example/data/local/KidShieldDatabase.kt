package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AppRuleEntity::class,
        ActivityEventEntity::class,
        AuthorizedLinkEntity::class,
        AuthorizedConsoleEntity::class,
        SpotifyTrackEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class KidShieldDatabase : RoomDatabase() {
    abstract fun appRuleDao(): AppRuleDao
    abstract fun activityEventDao(): ActivityEventDao
    abstract fun authorizedLinkDao(): AuthorizedLinkDao
    abstract fun authorizedConsoleDao(): AuthorizedConsoleDao
    abstract fun spotifyTrackDao(): SpotifyTrackDao

    companion object {
        @Volatile
        private var INSTANCE: KidShieldDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `authorized_links` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `linkType` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `url` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `authorized_consoles` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `platform` TEXT NOT NULL,
                        `consoleName` TEXT NOT NULL,
                        `companionUrl` TEXT NOT NULL,
                        `dailyLimitMinutes` INTEGER NOT NULL,
                        `isAuthorized` INTEGER NOT NULL,
                        `lastSyncedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `spotify_tracks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `spotifyUrl` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `addedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): KidShieldDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KidShieldDatabase::class.java,
                    "kidshield_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
