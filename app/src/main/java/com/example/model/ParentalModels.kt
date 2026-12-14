package com.example.model

import android.graphics.Bitmap

enum class AppLimitStatus {
    UNRESTRICTED,
    WITHIN_LIMIT,
    NEAR_LIMIT,
    LIMIT_REACHED,
    BLOCKED
}

enum class AuthorizedLinkType(
    val title: String,
    val hint: String
) {
    YOUTUBE_CHANNEL("YouTube Channel", "https://youtube.com/@channel"),
    TV_STREAMING("TV Streaming", "https://... or .m3u8 stream URL"),
    WEBSITE("Website", "https://example.org"),
    APP_LINK("App Link", "https://app.link/... or app://...")
}

enum class ConsolePlatform(
    val displayName: String,
    val defaultCompanionUrl: String
) {
    PLAYSTATION("PlayStation", "https://www.playstation.com/acct/family"),
    XBOX("Xbox", "https://www.xbox.com/en-US/family-settings"),
    NINTENDO_SWITCH("Nintendo Switch", "https://accounts.nintendo.com/family"),
    STEAM("Steam / PC", "https://store.steampowered.com/parental"),
    OTHER("Other Console", "https://")
}

data class DailyUsageBar(
    val dayLabel: String,
    val minutes: Int,
    val isToday: Boolean
)

data class AppUsageInfo(
    val packageName: String,
    val appName: String,
    val categoryLabel: String,
    val usageMillisToday: Long,
    val lastUsedTimestamp: Long,
    val iconBitmap: Bitmap?,
    val dailyLimitMinutes: Int = 0,
    val isBlocked: Boolean = false
) {
    val usageMinutesToday: Int
        get() = (usageMillisToday / 60_000L).toInt()

    val status: AppLimitStatus
        get() = when {
            isBlocked -> AppLimitStatus.BLOCKED
            dailyLimitMinutes <= 0 -> AppLimitStatus.UNRESTRICTED
            usageMinutesToday >= dailyLimitMinutes -> AppLimitStatus.LIMIT_REACHED
            usageMinutesToday >= (dailyLimitMinutes * 0.8f).toInt().coerceAtLeast(1) -> AppLimitStatus.NEAR_LIMIT
            else -> AppLimitStatus.WITHIN_LIMIT
        }

    val limitProgress: Float
        get() = if (dailyLimitMinutes <= 0) 0f
        else (usageMinutesToday.toFloat() / dailyLimitMinutes.toFloat()).coerceIn(0f, 1f)
}

data class ParentSettings(
    val childName: String = "Alex",
    val isPinConfigured: Boolean = false,
    val isPinLockEnabled: Boolean = false,
    val dailyScreenLimitMinutes: Int = 120,
    val bedtimeEnabled: Boolean = true,
    val bedtimeStartHour: Int = 21,
    val bedtimeStartMinute: Int = 0,
    val bedtimeEndHour: Int = 7,
    val bedtimeEndMinute: Int = 0,
    val bedtimeDaysMask: Int = 0b1111111, // Mon..Sun
    val isDevicePaused: Boolean = false,
    val isLiveMonitoringEnabled: Boolean = false,
    val hasAcceptedCompliance: Boolean = false,
    val customization: KidCustomizationConfig = KidCustomizationConfig()
)
