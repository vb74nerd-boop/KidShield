package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CustomMediaStorage
import com.example.data.KidShieldRepository
import com.example.data.UsageSnapshot
import com.example.data.local.ActivityEventEntity
import com.example.data.local.AuthorizedConsoleEntity
import com.example.data.local.AuthorizedLinkEntity
import com.example.data.local.SpotifyTrackEntity
import com.example.model.AppLimitStatus
import com.example.model.AppSkin
import com.example.model.AppUsageInfo
import com.example.model.AuthorizedLinkType
import com.example.model.AvatarAccessory
import com.example.model.AvatarCharacter
import com.example.model.AvatarFrameStyle
import com.example.model.ConsolePlatform
import com.example.model.CustomMediaSlot
import com.example.model.DailyUsageBar
import com.example.model.ParentSettings
import com.example.model.WidgetAnimationStyle
import com.example.service.UsageMonitorService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    OVERVIEW,
    APPS,
    SCHEDULES,
    AI_HUB,
    SAFETY
}

enum class AppFilter(val label: String) {
    ALL("All Apps"),
    USED_TODAY("Used Today"),
    RESTRICTED("With Limits"),
    BLOCKED("Blocked")
}

enum class PinPromptPurpose {
    NONE,
    SETUP_NEW,
    CHANGE_EXISTING,
    UNLOCK_SESSION,
    DISABLE_PIN
}

data class KidShieldUiState(
    val selectedTab: AppTab = AppTab.OVERVIEW,
    val settings: ParentSettings = ParentSettings(),
    val hasUsagePermission: Boolean = false,
    val isLoadingUsage: Boolean = true,
    val apps: List<AppUsageInfo> = emptyList(),
    val totalUsageMillisToday: Long = 0L,
    val weeklyBars: List<DailyUsageBar> = emptyList(),
    val recentEvents: List<ActivityEventEntity> = emptyList(),
    val authorizedLinks: List<AuthorizedLinkEntity> = emptyList(),
    val authorizedConsoles: List<AuthorizedConsoleEntity> = emptyList(),
    val spotifyTracks: List<SpotifyTrackEntity> = emptyList(),
    val searchQuery: String = "",
    val appFilter: AppFilter = AppFilter.ALL,
    val isParentUnlocked: Boolean = false,
    val isScreenPinned: Boolean = false,
    val pinPromptPurpose: PinPromptPurpose = PinPromptPurpose.NONE,
    val pinErrorMessage: String? = null,
    val failedPinAttempts: Int = 0,
    val pinCooldownSeconds: Int = 0,
    val pendingTabAfterUnlock: AppTab? = null,
    val selectedAppForRule: AppUsageInfo? = null,
    val snackbarMessage: String? = null,
    val isPreferencesLoaded: Boolean = false,
    val showComplianceReplay: Boolean = false,
    val showContactCredits: Boolean = false,
    val showConsolesSyncPage: Boolean = false,
    val showKidStudio: Boolean = false,
    val showSpotifyCollection: Boolean = false,
    val emoticonBurstId: Int = 0
) {
    val shouldShowWelcomeCarousel: Boolean
        get() = showComplianceReplay || (isPreferencesLoaded && !settings.hasAcceptedCompliance)

    val isProtectedLocked: Boolean
        get() = settings.isPinConfigured && settings.isPinLockEnabled && !isParentUnlocked

    val totalUsageMinutesToday: Int
        get() = (totalUsageMillisToday / 60_000L).toInt()

    val restrictedAppCount: Int
        get() = apps.count { it.isBlocked || it.dailyLimitMinutes > 0 }

    val blockedAppCount: Int
        get() = apps.count { it.isBlocked }

    val filteredApps: List<AppUsageInfo>
        get() {
            val query = searchQuery.trim().lowercase()
            return apps.filter { app ->
                val matchesQuery = query.isEmpty() ||
                    app.appName.lowercase().contains(query) ||
                    app.categoryLabel.lowercase().contains(query)
                val matchesFilter = when (appFilter) {
                    AppFilter.ALL -> true
                    AppFilter.USED_TODAY -> app.usageMillisToday > 0L
                    AppFilter.RESTRICTED -> app.dailyLimitMinutes > 0 || app.isBlocked
                    AppFilter.BLOCKED -> app.isBlocked || app.status == AppLimitStatus.LIMIT_REACHED
                }
                matchesQuery && matchesFilter
            }
        }
}

class KidShieldViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = KidShieldRepository(application)

    private val _uiState = MutableStateFlow(KidShieldUiState())
    val uiState: StateFlow<KidShieldUiState> = _uiState.asStateFlow()

    private val latestSnapshot = MutableStateFlow<UsageSnapshot?>(null)
    private var pendingActionAfterUnlock: (() -> Unit)? = null

    init {
        observeRepository()
        refreshUsageStats()
    }

    private fun observeRepository() {
        viewModelScope.launch {
            val coreFlow = combine(
                repository.settingsFlow,
                repository.rulesMapFlow,
                repository.recentEventsFlow
            ) { settings, rulesMap, events ->
                Triple(settings, rulesMap, events)
            }
            val linksAndConsolesFlow = combine(
                repository.authorizedLinksFlow,
                repository.authorizedConsolesFlow,
                repository.spotifyTracksFlow
            ) { links, consoles, spotifyTracks ->
                Triple(links, consoles, spotifyTracks)
            }
            val contentFlow = combine(
                linksAndConsolesFlow,
                latestSnapshot
            ) { (links, consoles, spotifyTracks), snapshot ->
                Pair(Triple(links, consoles, spotifyTracks), snapshot)
            }
            combine(coreFlow, contentFlow) { (settings, rulesMap, events), (mediaTriple, snapshot) ->
                val (links, consoles, spotifyTracks) = mediaTriple
                val mergedApps = snapshot?.apps?.map { app ->
                    val rule = rulesMap[app.packageName]
                    app.copy(
                        dailyLimitMinutes = rule?.dailyLimitMinutes ?: 0,
                        isBlocked = rule?.isBlocked ?: false
                    )
                } ?: emptyList()

                CombinedRepoData(
                    settings = settings,
                    events = events,
                    links = links,
                    consoles = consoles,
                    spotifyTracks = spotifyTracks,
                    snapshot = snapshot,
                    mergedApps = mergedApps
                )
            }.collect { data ->
                _uiState.update { current ->
                    current.copy(
                        settings = data.settings,
                        hasUsagePermission = data.snapshot?.hasUsagePermission
                            ?: repository.usageTracker.hasUsageStatsPermission(),
                        apps = data.mergedApps,
                        totalUsageMillisToday = data.snapshot?.totalUsageMillisToday ?: 0L,
                        weeklyBars = data.snapshot?.weeklyBars ?: emptyList(),
                        recentEvents = data.events,
                        authorizedLinks = data.links,
                        authorizedConsoles = data.consoles,
                        spotifyTracks = data.spotifyTracks,
                        isLoadingUsage = data.snapshot == null,
                        isPreferencesLoaded = true
                    )
                }
            }
        }
    }

    private data class CombinedRepoData(
        val settings: ParentSettings,
        val events: List<ActivityEventEntity>,
        val links: List<AuthorizedLinkEntity>,
        val consoles: List<AuthorizedConsoleEntity>,
        val spotifyTracks: List<SpotifyTrackEntity>,
        val snapshot: UsageSnapshot?,
        val mergedApps: List<AppUsageInfo>
    )

    fun refreshUsageStats() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingUsage = true) }
            val rules = repository.getRulesMapOnce()
            val snapshot = repository.loadUsageSnapshot(rules)
            latestSnapshot.value = snapshot
            _uiState.update {
                it.copy(
                    hasUsagePermission = snapshot.hasUsagePermission,
                    isLoadingUsage = false
                )
            }
        }
    }

    fun openUsageAccessSettings() {
        repository.usageTracker.openUsageAccessSettings()
    }

    fun selectTab(tab: AppTab) {
        val state = _uiState.value
        val requiresUnlock = (tab == AppTab.APPS || tab == AppTab.SCHEDULES || tab == AppTab.SAFETY) &&
            state.isProtectedLocked
        if (requiresUnlock) {
            _uiState.update {
                it.copy(
                    pinPromptPurpose = PinPromptPurpose.UNLOCK_SESSION,
                    pendingTabAfterUnlock = tab,
                    pinErrorMessage = null
                )
            }
        } else {
            _uiState.update { it.copy(selectedTab = tab) }
        }
    }

    fun requestUnlockForAction(onUnlocked: () -> Unit) {
        if (!_uiState.value.isProtectedLocked) {
            onUnlocked()
        } else {
            pendingActionAfterUnlock = onUnlocked
            _uiState.update {
                it.copy(
                    pinPromptPurpose = PinPromptPurpose.UNLOCK_SESSION,
                    pinErrorMessage = null
                )
            }
        }
    }

    fun lockParentSession() {
        _uiState.update {
            it.copy(
                isParentUnlocked = false,
                selectedTab = AppTab.OVERVIEW,
                selectedAppForRule = null,
                snackbarMessage = "Parent controls locked"
            )
        }
    }

    fun startPinSetup() {
        _uiState.update {
            it.copy(
                pinPromptPurpose = if (it.settings.isPinConfigured) {
                    PinPromptPurpose.CHANGE_EXISTING
                } else {
                    PinPromptPurpose.SETUP_NEW
                },
                pinErrorMessage = null
            )
        }
    }

    fun requestDisablePin() {
        val state = _uiState.value
        if (!state.settings.isPinConfigured) return
        _uiState.update {
            it.copy(
                pinPromptPurpose = PinPromptPurpose.DISABLE_PIN,
                pinErrorMessage = null
            )
        }
    }

    fun togglePinLockEnabled(enabled: Boolean) {
        val state = _uiState.value
        if (!state.settings.isPinConfigured) {
            startPinSetup()
            return
        }
        if (!enabled) {
            requestDisablePin()
        } else {
            viewModelScope.launch {
                repository.preferences.setPinLockEnabled(true)
                repository.logEvent(
                    title = "Parent PIN enabled",
                    detail = "Restriction controls now require PIN verification",
                    eventType = "PIN_SECURITY"
                )
                _uiState.update {
                    it.copy(
                        isParentUnlocked = false,
                        snackbarMessage = "Parent PIN lock enabled"
                    )
                }
            }
        }
    }

    fun dismissPinPrompt() {
        pendingActionAfterUnlock = null
        _uiState.update {
            it.copy(
                pinPromptPurpose = PinPromptPurpose.NONE,
                pendingTabAfterUnlock = null,
                pinErrorMessage = null
            )
        }
    }

    fun completeNewPinSetup(newPin: String) {
        viewModelScope.launch {
            repository.preferences.setupPin(newPin)
            repository.logEvent(
                title = "Parent PIN configured",
                detail = "4-digit PIN protection activated via DataStore",
                eventType = "PIN_SECURITY"
            )
            _uiState.update {
                it.copy(
                    pinPromptPurpose = PinPromptPurpose.NONE,
                    isParentUnlocked = true,
                    pinErrorMessage = null,
                    snackbarMessage = "Parent PIN saved and protection active"
                )
            }
        }
    }

    fun submitPinForVerification(
        pin: String,
        newPinForChange: String? = null
    ) {
        val state = _uiState.value
        if (state.pinCooldownSeconds > 0) return

        viewModelScope.launch {
            val valid = repository.preferences.verifyPin(pin)
            if (!valid) {
                val attempts = state.failedPinAttempts + 1
                val triggerCooldown = attempts >= 5
                _uiState.update {
                    it.copy(
                        failedPinAttempts = if (triggerCooldown) 0 else attempts,
                        pinErrorMessage = if (triggerCooldown) {
                            "Too many incorrect attempts. Wait 30s."
                        } else {
                            "Incorrect PIN (${5 - attempts} attempts left)"
                        }
                    )
                }
                if (triggerCooldown) {
                    startCooldownTimer()
                }
                return@launch
            }

            when (state.pinPromptPurpose) {
                PinPromptPurpose.UNLOCK_SESSION -> {
                    val targetTab = state.pendingTabAfterUnlock
                    val action = pendingActionAfterUnlock
                    pendingActionAfterUnlock = null
                    _uiState.update {
                        it.copy(
                            isParentUnlocked = true,
                            pinPromptPurpose = PinPromptPurpose.NONE,
                            pendingTabAfterUnlock = null,
                            selectedTab = targetTab ?: it.selectedTab,
                            failedPinAttempts = 0,
                            pinErrorMessage = null,
                            snackbarMessage = "Parent controls unlocked"
                        )
                    }
                    action?.invoke()
                }

                PinPromptPurpose.CHANGE_EXISTING -> {
                    if (newPinForChange != null) {
                        repository.preferences.setupPin(newPinForChange)
                        repository.logEvent(
                            title = "Parent PIN updated",
                            detail = "Security PIN was changed",
                            eventType = "PIN_SECURITY"
                        )
                        _uiState.update {
                            it.copy(
                                pinPromptPurpose = PinPromptPurpose.NONE,
                                failedPinAttempts = 0,
                                pinErrorMessage = null,
                                snackbarMessage = "Parent PIN updated"
                            )
                        }
                    }
                }

                PinPromptPurpose.DISABLE_PIN -> {
                    repository.preferences.setPinLockEnabled(false)
                    repository.logEvent(
                        title = "Parent PIN paused",
                        detail = "PIN lock protection temporarily turned off",
                        eventType = "PIN_SECURITY"
                    )
                    _uiState.update {
                        it.copy(
                            pinPromptPurpose = PinPromptPurpose.NONE,
                            failedPinAttempts = 0,
                            pinErrorMessage = null,
                            snackbarMessage = "Parent PIN lock turned off"
                        )
                    }
                }

                else -> dismissPinPrompt()
            }
        }
    }

    private fun startCooldownTimer() {
        viewModelScope.launch {
            for (sec in 30 downTo 1) {
                _uiState.update { it.copy(pinCooldownSeconds = sec) }
                delay(1_000L)
            }
            _uiState.update { it.copy(pinCooldownSeconds = 0, pinErrorMessage = null) }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectAppFilter(filter: AppFilter) {
        _uiState.update { it.copy(appFilter = filter) }
    }

    fun openAppRuleEditor(app: AppUsageInfo) {
        requestUnlockForAction {
            _uiState.update { it.copy(selectedAppForRule = app) }
        }
    }

    fun dismissAppRuleEditor() {
        _uiState.update { it.copy(selectedAppForRule = null) }
    }

    fun saveAppRule(
        app: AppUsageInfo,
        dailyLimitMinutes: Int,
        isBlocked: Boolean
    ) {
        viewModelScope.launch {
            repository.saveAppRule(
                packageName = app.packageName,
                appName = app.appName,
                dailyLimitMinutes = dailyLimitMinutes,
                isBlocked = isBlocked
            )
            _uiState.update {
                it.copy(
                    selectedAppForRule = null,
                    snackbarMessage = "Saved rule for ${app.appName}"
                )
            }
        }
    }

    fun toggleDevicePaused() {
        requestUnlockForAction {
            viewModelScope.launch {
                val newPaused = !_uiState.value.settings.isDevicePaused
                repository.preferences.setDevicePaused(newPaused)
                repository.logEvent(
                    title = if (newPaused) "Device apps paused" else "Device apps resumed",
                    detail = if (newPaused) {
                        "Parent activated instant app pause"
                    } else {
                        "Parent resumed normal app access"
                    },
                    eventType = "RULE_CHANGE"
                )
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (newPaused) {
                            "Instant Focus Lock active"
                        } else {
                            "Apps resumed"
                        }
                    )
                }
            }
        }
    }

    fun setLiveMonitoring(enabled: Boolean) {
        requestUnlockForAction {
            viewModelScope.launch {
                repository.preferences.setLiveMonitoringEnabled(enabled)
                val appContext = getApplication<Application>()
                if (enabled) {
                    UsageMonitorService.start(appContext)
                } else {
                    UsageMonitorService.stop(appContext)
                }
                repository.logEvent(
                    title = if (enabled) "Live monitoring started" else "Live monitoring stopped",
                    detail = if (enabled) {
                        "Foreground guardian service active"
                    } else {
                        "Background limit monitoring paused"
                    },
                    eventType = "MONITORING"
                )
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (enabled) {
                            "Live guardian monitoring active"
                        } else {
                            "Live monitoring paused"
                        }
                    )
                }
            }
        }
    }

    fun updateDailyScreenLimit(minutes: Int) {
        requestUnlockForAction {
            viewModelScope.launch {
                repository.preferences.updateDailyScreenLimit(minutes)
                repository.logEvent(
                    title = "Daily cap updated",
                    detail = "Device daily limit set to ${minutes}m",
                    eventType = "RULE_CHANGE"
                )
            }
        }
    }

    fun updateChildName(name: String) {
        requestUnlockForAction {
            viewModelScope.launch {
                repository.preferences.updateChildName(name)
            }
        }
    }

    fun updateBedtimeSchedule(
        enabled: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        daysMask: Int
    ) {
        requestUnlockForAction {
            viewModelScope.launch {
                repository.preferences.updateBedtimeSchedule(
                    enabled = enabled,
                    startHour = startHour,
                    startMinute = startMinute,
                    endHour = endHour,
                    endMinute = endMinute,
                    daysMask = daysMask
                )
                repository.logEvent(
                    title = if (enabled) "Bedtime schedule saved" else "Bedtime disabled",
                    detail = if (enabled) {
                        String.format("%02d:%02d – %02d:%02d", startHour, startMinute, endHour, endMinute)
                    } else {
                        "Scheduled bedtime downtime turned off"
                    },
                    eventType = "RULE_CHANGE"
                )
                _uiState.update { it.copy(snackbarMessage = "Schedule updated") }
            }
        }
    }

    fun clearActivityLogs() {
        requestUnlockForAction {
            viewModelScope.launch {
                repository.clearEvents()
                _uiState.update { it.copy(snackbarMessage = "Activity history cleared") }
            }
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun acceptCompliancePolicy() {
        viewModelScope.launch {
            repository.preferences.setComplianceAccepted(true)
            repository.logEvent(
                title = "GDPR & Privacy accepted",
                detail = "Consent recorded for GDPR, Privacy & Local Storage Policy",
                eventType = "PIN_SECURITY"
            )
            _uiState.update {
                it.copy(
                    showComplianceReplay = false,
                    snackbarMessage = "Privacy & GDPR consent saved"
                )
            }
        }
    }

    fun openComplianceCarousel() {
        _uiState.update { it.copy(showComplianceReplay = true) }
    }

    fun closeComplianceReplayIfAccepted() {
        if (_uiState.value.settings.hasAcceptedCompliance) {
            _uiState.update { it.copy(showComplianceReplay = false) }
        }
    }

    fun openContactCredits() {
        _uiState.update { it.copy(showContactCredits = true) }
    }

    fun closeContactCredits() {
        _uiState.update { it.copy(showContactCredits = false) }
    }

    fun addAuthorizedLink(
        type: AuthorizedLinkType,
        rawLabel: String,
        rawUrl: String
    ) {
        val trimmedUrl = rawUrl.trim()
        if (trimmedUrl.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = "Please enter a valid link or URL") }
            return
        }
        val normalizedUrl = if (trimmedUrl.contains("://")) {
            trimmedUrl
        } else {
            "https://$trimmedUrl"
        }
        val derivedLabel = rawLabel.trim().ifEmpty {
            normalizedUrl
                .removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("www.")
                .trimEnd('/')
                .take(36)
        }

        requestUnlockForAction {
            viewModelScope.launch {
                repository.addAuthorizedLink(
                    type = type,
                    label = derivedLabel,
                    url = normalizedUrl
                )
                _uiState.update {
                    it.copy(snackbarMessage = "Authorized ${type.title}: $derivedLabel")
                }
            }
        }
    }

    fun removeAuthorizedLink(link: AuthorizedLinkEntity) {
        requestUnlockForAction {
            viewModelScope.launch {
                repository.removeAuthorizedLink(link)
                _uiState.update {
                    it.copy(snackbarMessage = "Removed ${link.label}")
                }
            }
        }
    }

    fun openConsolesSyncPage() {
        requestUnlockForAction {
            _uiState.update { it.copy(showConsolesSyncPage = true) }
        }
    }

    fun closeConsolesSyncPage() {
        _uiState.update { it.copy(showConsolesSyncPage = false) }
    }

    fun addAuthorizedConsole(
        platform: ConsolePlatform,
        rawName: String,
        rawUrl: String,
        dailyLimitMinutes: Int
    ) {
        val trimmedUrl = rawUrl.trim().ifEmpty { platform.defaultCompanionUrl }
        val normalizedUrl = if (trimmedUrl.contains("://")) {
            trimmedUrl
        } else {
            "https://$trimmedUrl"
        }
        val derivedName = rawName.trim().ifEmpty { platform.displayName }

        requestUnlockForAction {
            viewModelScope.launch {
                repository.addOrUpdateConsole(
                    platform = platform,
                    consoleName = derivedName,
                    companionUrl = normalizedUrl,
                    dailyLimitMinutes = dailyLimitMinutes
                )
                _uiState.update {
                    it.copy(snackbarMessage = "Linked & synced $derivedName")
                }
            }
        }
    }

    fun toggleConsoleAuthorization(console: AuthorizedConsoleEntity) {
        requestUnlockForAction {
            viewModelScope.launch {
                repository.toggleConsoleAuthorization(console)
                val statusText = if (!console.isAuthorized) "authorized" else "paused"
                _uiState.update {
                    it.copy(snackbarMessage = "${console.consoleName} $statusText")
                }
            }
        }
    }

    fun syncConsole(console: AuthorizedConsoleEntity) {
        requestUnlockForAction {
            viewModelScope.launch {
                repository.syncConsole(console)
                _uiState.update {
                    it.copy(snackbarMessage = "${console.consoleName} synced")
                }
            }
        }
    }

    fun syncAllConsoles() {
        val consoles = _uiState.value.authorizedConsoles
        if (consoles.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = "No consoles linked yet") }
            return
        }
        requestUnlockForAction {
            viewModelScope.launch {
                repository.syncAllConsoles(consoles)
                _uiState.update {
                    it.copy(snackbarMessage = "Synced ${consoles.size} console(s)")
                }
            }
        }
    }

    fun removeConsole(console: AuthorizedConsoleEntity) {
        requestUnlockForAction {
            viewModelScope.launch {
                repository.removeConsole(console)
                _uiState.update {
                    it.copy(snackbarMessage = "Unlinked ${console.consoleName}")
                }
            }
        }
    }

    fun updateScreenPinningState(pinned: Boolean) {
        _uiState.update { it.copy(isScreenPinned = pinned) }
    }

    fun notifyLockedNavigationBlocked() {
        _uiState.update {
            it.copy(snackbarMessage = "Child Kiosk Lock active. Enter Parent PIN to exit.")
        }
    }

    fun openKidStudio() {
        _uiState.update { it.copy(showKidStudio = true) }
    }

    fun closeKidStudio() {
        _uiState.update { it.copy(showKidStudio = false) }
    }

    fun selectSkin(skin: AppSkin) {
        viewModelScope.launch {
            repository.preferences.setAppSkin(skin)
            _uiState.update { it.copy(snackbarMessage = "${skin.displayName} skin applied") }
        }
    }

    fun selectWidgetAnimation(style: WidgetAnimationStyle) {
        viewModelScope.launch {
            repository.preferences.setWidgetAnimationStyle(style)
            _uiState.update { it.copy(snackbarMessage = "${style.displayName} animation active") }
        }
    }

    fun updateAvatarCreator(
        character: AvatarCharacter,
        accessory: AvatarAccessory,
        frameStyle: AvatarFrameStyle,
        bgHex: Long
    ) {
        viewModelScope.launch {
            repository.preferences.updateAvatarCreator(
                character = character,
                accessory = accessory,
                frameStyle = frameStyle,
                bgHex = bgHex
            )
        }
    }

    fun setUseUploadedAvatar(useUploaded: Boolean) {
        viewModelScope.launch {
            repository.preferences.setUseUploadedAvatar(useUploaded)
        }
    }

    fun saveCustomMediaUpload(slot: CustomMediaSlot, uri: Uri) {
        viewModelScope.launch {
            val appContext = getApplication<Application>()
            val savedPath = CustomMediaStorage.savePickedImage(appContext, uri, slot)
            if (savedPath == null) {
                _uiState.update { it.copy(snackbarMessage = "Could not load selected image") }
                return@launch
            }
            when (slot) {
                CustomMediaSlot.LOGO -> repository.preferences.setUploadedLogoPath(savedPath)
                CustomMediaSlot.AVATAR -> repository.preferences.setUploadedAvatarPath(savedPath)
                CustomMediaSlot.BANNER -> repository.preferences.setUploadedBannerPath(savedPath)
            }
            val label = when (slot) {
                CustomMediaSlot.LOGO -> "Custom logo"
                CustomMediaSlot.AVATAR -> "Avatar photo"
                CustomMediaSlot.BANNER -> "Hero wallpaper"
            }
            _uiState.update { it.copy(snackbarMessage = "$label updated") }
        }
    }

    fun resetCustomMedia(slot: CustomMediaSlot) {
        viewModelScope.launch {
            val appContext = getApplication<Application>()
            CustomMediaStorage.deleteSlotFile(appContext, slot)
            when (slot) {
                CustomMediaSlot.LOGO -> repository.preferences.setUploadedLogoPath(null)
                CustomMediaSlot.AVATAR -> repository.preferences.setUploadedAvatarPath(null)
                CustomMediaSlot.BANNER -> repository.preferences.setUploadedBannerPath(null)
            }
            _uiState.update { it.copy(snackbarMessage = "Restored default artwork") }
        }
    }

    fun selectActiveEmoticon(emoticon: String) {
        viewModelScope.launch {
            repository.preferences.setActiveEmoticon(emoticon)
            _uiState.update { it.copy(emoticonBurstId = it.emoticonBurstId + 1) }
        }
    }

    fun openSpotifyCollection() {
        _uiState.update { it.copy(showSpotifyCollection = true) }
    }

    fun closeSpotifyCollection() {
        _uiState.update { it.copy(showSpotifyCollection = false) }
    }

    fun addSpotifyTrack(
        rawTitle: String,
        rawArtist: String,
        rawUrl: String,
        notes: String
    ) {
        val trimmedUrl = rawUrl.trim()
        if (trimmedUrl.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = "Paste a Spotify track or playlist link") }
            return
        }
        val normalizedUrl = normalizeSpotifyLink(trimmedUrl)
        val title = rawTitle.trim().ifEmpty { "Selected Spotify Mix" }
        val artist = rawArtist.trim().ifEmpty { "Spotify Collection" }

        requestUnlockForAction {
            viewModelScope.launch {
                repository.addSpotifyTrack(
                    title = title,
                    artist = artist,
                    spotifyUrl = normalizedUrl,
                    notes = notes.trim()
                )
                _uiState.update {
                    it.copy(snackbarMessage = "Added \"$title\" to Selected Tracks")
                }
            }
        }
    }

    fun removeSpotifyTrack(track: SpotifyTrackEntity) {
        requestUnlockForAction {
            viewModelScope.launch {
                repository.removeSpotifyTrack(track)
                _uiState.update { it.copy(snackbarMessage = "Removed ${track.title}") }
            }
        }
    }

    companion object {
        fun normalizeSpotifyLink(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.startsWith("spotify:")) {
                val parts = trimmed.removePrefix("spotify:").split(":")
                if (parts.size >= 2) {
                    return "https://open.spotify.com/${parts[0]}/${parts[1]}"
                }
            }
            return if (trimmed.contains("://")) trimmed else "https://$trimmed"
        }

        fun toSpotifyEmbedUrl(raw: String): String {
            val normalized = normalizeSpotifyLink(raw)
            return if (normalized.contains("open.spotify.com/") && !normalized.contains("/embed/")) {
                normalized.replaceFirst("open.spotify.com/", "open.spotify.com/embed/")
            } else {
                normalized
            }
        }
    }
}
