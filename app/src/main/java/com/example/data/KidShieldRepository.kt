package com.example.data

import android.content.Context
import com.example.data.local.ActivityEventEntity
import com.example.data.local.AppRuleEntity
import com.example.data.local.AuthorizedConsoleEntity
import com.example.data.local.AuthorizedLinkEntity
import com.example.data.local.KidShieldDatabase
import com.example.data.local.SpotifyTrackEntity
import com.example.model.AuthorizedLinkType
import com.example.model.ConsolePlatform
import com.example.model.ParentSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class KidShieldRepository(context: Context) {
    private val database = KidShieldDatabase.getInstance(context)
    private val appRuleDao = database.appRuleDao()
    private val eventDao = database.activityEventDao()
    private val authorizedLinkDao = database.authorizedLinkDao()
    private val authorizedConsoleDao = database.authorizedConsoleDao()
    private val spotifyTrackDao = database.spotifyTrackDao()

    val preferences = ParentPreferencesRepository(context)
    val usageTracker = UsageStatsTracker(context)

    val settingsFlow: Flow<ParentSettings> = preferences.settingsFlow

    val rulesMapFlow: Flow<Map<String, AppRuleEntity>> = appRuleDao.observeAllRules()
        .map { list -> list.associateBy { it.packageName } }

    val recentEventsFlow: Flow<List<ActivityEventEntity>> = eventDao.observeRecentEvents()

    val authorizedLinksFlow: Flow<List<AuthorizedLinkEntity>> = authorizedLinkDao.observeAllLinks()

    val authorizedConsolesFlow: Flow<List<AuthorizedConsoleEntity>> =
        authorizedConsoleDao.observeAllConsoles()

    val spotifyTracksFlow: Flow<List<SpotifyTrackEntity>> = spotifyTrackDao.observeAllTracks()

    suspend fun getRulesMapOnce(): Map<String, AppRuleEntity> {
        return appRuleDao.getAllRulesOnce().associateBy { it.packageName }
    }

    suspend fun loadUsageSnapshot(rules: Map<String, AppRuleEntity>): UsageSnapshot {
        return usageTracker.loadUsageSnapshot(rules)
    }

    suspend fun saveAppRule(
        packageName: String,
        appName: String,
        dailyLimitMinutes: Int,
        isBlocked: Boolean
    ) {
        if (dailyLimitMinutes <= 0 && !isBlocked) {
            appRuleDao.deleteRule(packageName)
            logEvent(
                title = "Restrictions cleared",
                detail = "$appName is now unrestricted",
                eventType = "RULE_CHANGE"
            )
        } else {
            appRuleDao.upsertRule(
                AppRuleEntity(
                    packageName = packageName,
                    appName = appName,
                    dailyLimitMinutes = dailyLimitMinutes.coerceAtLeast(0),
                    isBlocked = isBlocked
                )
            )
            val statusSummary = when {
                isBlocked -> "Blocked all day"
                else -> "Daily limit set to ${dailyLimitMinutes}m"
            }
            logEvent(
                title = "App rule updated",
                detail = "$appName: $statusSummary",
                eventType = "RULE_CHANGE"
            )
        }
    }

    suspend fun logEvent(title: String, detail: String, eventType: String) {
        eventDao.insertEvent(
            ActivityEventEntity(
                title = title,
                detail = detail,
                eventType = eventType
            )
        )
    }

    suspend fun clearEvents() {
        eventDao.clearAllEvents()
    }

    suspend fun addAuthorizedLink(
        type: AuthorizedLinkType,
        label: String,
        url: String
    ) {
        authorizedLinkDao.insertLink(
            AuthorizedLinkEntity(
                linkType = type.name,
                label = label,
                url = url
            )
        )
        logEvent(
            title = "Authorized ${type.title} added",
            detail = "$label ($url)",
            eventType = "RULE_CHANGE"
        )
    }

    suspend fun removeAuthorizedLink(link: AuthorizedLinkEntity) {
        authorizedLinkDao.deleteLinkById(link.id)
        logEvent(
            title = "Authorized link removed",
            detail = "${link.label} (${link.url})",
            eventType = "RULE_CHANGE"
        )
    }

    suspend fun addOrUpdateConsole(
        platform: ConsolePlatform,
        consoleName: String,
        companionUrl: String,
        dailyLimitMinutes: Int
    ) {
        val now = System.currentTimeMillis()
        authorizedConsoleDao.upsertConsole(
            AuthorizedConsoleEntity(
                platform = platform.name,
                consoleName = consoleName,
                companionUrl = companionUrl,
                dailyLimitMinutes = dailyLimitMinutes.coerceIn(15, 480),
                isAuthorized = true,
                lastSyncedAt = now
            )
        )
        logEvent(
            title = "Game console linked & synced",
            detail = "$consoleName (${platform.displayName}) · ${dailyLimitMinutes}m/day",
            eventType = "RULE_CHANGE"
        )
    }

    suspend fun toggleConsoleAuthorization(console: AuthorizedConsoleEntity) {
        val updatedState = !console.isAuthorized
        authorizedConsoleDao.upsertConsole(
            console.copy(
                isAuthorized = updatedState,
                lastSyncedAt = System.currentTimeMillis()
            )
        )
        logEvent(
            title = if (updatedState) "Console authorized" else "Console paused",
            detail = "${console.consoleName} access ${if (updatedState) "enabled" else "paused"}",
            eventType = "RULE_CHANGE"
        )
    }

    suspend fun syncConsole(console: AuthorizedConsoleEntity) {
        authorizedConsoleDao.upsertConsole(
            console.copy(lastSyncedAt = System.currentTimeMillis())
        )
        logEvent(
            title = "Console synced",
            detail = "${console.consoleName} rules & ${console.dailyLimitMinutes}m allowance synced",
            eventType = "MONITORING"
        )
    }

    suspend fun syncAllConsoles(consoles: List<AuthorizedConsoleEntity>) {
        if (consoles.isEmpty()) return
        val now = System.currentTimeMillis()
        consoles.forEach { console ->
            authorizedConsoleDao.upsertConsole(console.copy(lastSyncedAt = now))
        }
        logEvent(
            title = "All consoles synced",
            detail = "Synchronized ${consoles.size} authorized console profile(s)",
            eventType = "MONITORING"
        )
    }

    suspend fun removeConsole(console: AuthorizedConsoleEntity) {
        authorizedConsoleDao.deleteConsoleById(console.id)
        logEvent(
            title = "Console unlinked",
            detail = "${console.consoleName} removed from authorized consoles",
            eventType = "RULE_CHANGE"
        )
    }

    suspend fun addSpotifyTrack(
        title: String,
        artist: String,
        spotifyUrl: String,
        notes: String
    ) {
        spotifyTrackDao.upsertTrack(
            SpotifyTrackEntity(
                title = title,
                artist = artist,
                spotifyUrl = spotifyUrl,
                notes = notes
            )
        )
        logEvent(
            title = "Spotify selection added",
            detail = "$title · $artist",
            eventType = "RULE_CHANGE"
        )
    }

    suspend fun removeSpotifyTrack(track: SpotifyTrackEntity) {
        spotifyTrackDao.deleteTrackById(track.id)
        logEvent(
            title = "Spotify selection removed",
            detail = track.title,
            eventType = "RULE_CHANGE"
        )
    }
}
