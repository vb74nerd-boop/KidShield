package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_rules")
data class AppRuleEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val dailyLimitMinutes: Int, // 0 = no per-app limit
    val isBlocked: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "activity_events")
data class ActivityEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val detail: String,
    val eventType: String, // RULE_CHANGE, LIMIT_REACHED, PIN_SECURITY, MONITORING
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "authorized_links")
data class AuthorizedLinkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val linkType: String, // YOUTUBE_CHANNEL, TV_STREAMING, WEBSITE, APP_LINK
    val label: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "authorized_consoles")
data class AuthorizedConsoleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val platform: String, // PLAYSTATION, XBOX, NINTENDO_SWITCH, STEAM, OTHER
    val consoleName: String,
    val companionUrl: String,
    val dailyLimitMinutes: Int = 60,
    val isAuthorized: Boolean = true,
    val lastSyncedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "spotify_tracks")
data class SpotifyTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String,
    val spotifyUrl: String,
    val notes: String = "",
    val addedAt: Long = System.currentTimeMillis()
)
