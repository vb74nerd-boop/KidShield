package com.example

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.configureAppCheck
import com.example.ui.AiHubViewModel
import com.example.ui.AppTab
import com.example.ui.KidShieldViewModel
import com.example.ui.PinPromptPurpose
import com.example.ui.animations.AnimatedSkinBackdrop
import com.example.ui.components.KidShieldTopBar
import com.example.ui.screens.AiHubScreen
import com.example.ui.screens.AppRuleEditorSheet
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.ConsolesSyncScreen
import com.example.ui.screens.ContactCreditsScreen
import com.example.ui.screens.KidStudioScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.SafetyScreen
import com.example.ui.screens.SchedulesScreen
import com.example.ui.screens.SpotifyCollectionScreen
import com.example.ui.screens.WelcomeComplianceCarousel
import com.example.ui.theme.KidShieldTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        setContent {
            KidShieldAppRoot()
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun Activity.isInLockTaskMode(): Boolean {
    val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
    return am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
}

private fun Activity.applyFullScreenFrame(immersiveLocked: Boolean) {
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    if (immersiveLocked) {
        controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
    }
}

private data class NavDestination(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun KidShieldAppRoot(
    kidShieldViewModel: KidShieldViewModel = viewModel(),
    aiHubViewModel: AiHubViewModel = viewModel()
) {
    val uiState by kidShieldViewModel.uiState.collectAsStateWithLifecycle()
    val aiHubState by aiHubViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var attemptedAutoPinForCurrentLock by remember { mutableStateOf(false) }

    val kioskLockActive = uiState.isProtectedLocked && uiState.settings.hasAcceptedCompliance

    // Prevent hardware/gesture Back from minimizing or closing the app while locked
    BackHandler(enabled = kioskLockActive) {
        if (uiState.selectedTab != AppTab.OVERVIEW) {
            kidShieldViewModel.selectTab(AppTab.OVERVIEW)
        } else {
            kidShieldViewModel.notifyLockedNavigationBlocked()
        }
    }

    LaunchedEffect(kioskLockActive) {
        activity?.let { act ->
            act.applyFullScreenFrame(kioskLockActive)
            if (kioskLockActive) {
                if (!act.isInLockTaskMode() && !attemptedAutoPinForCurrentLock) {
                    attemptedAutoPinForCurrentLock = true
                    runCatching { act.startLockTask() }
                }
                kidShieldViewModel.updateScreenPinningState(act.isInLockTaskMode())
            } else {
                attemptedAutoPinForCurrentLock = false
                if (act.isInLockTaskMode()) {
                    runCatching { act.stopLockTask() }
                }
                kidShieldViewModel.updateScreenPinningState(false)
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        kidShieldViewModel.refreshUsageStats()
        activity?.let { act ->
            act.applyFullScreenFrame(kioskLockActive)
            kidShieldViewModel.updateScreenPinningState(act.isInLockTaskMode())
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            kidShieldViewModel.consumeSnackbar()
        }
    }

    val destinations = remember {
        listOf(
            NavDestination(
                tab = AppTab.OVERVIEW,
                label = "Overview",
                selectedIcon = Icons.Filled.Dashboard,
                unselectedIcon = Icons.Outlined.Dashboard
            ),
            NavDestination(
                tab = AppTab.APPS,
                label = "Apps",
                selectedIcon = Icons.Filled.Apps,
                unselectedIcon = Icons.Outlined.Apps
            ),
            NavDestination(
                tab = AppTab.SCHEDULES,
                label = "Setup",
                selectedIcon = Icons.Filled.Bedtime,
                unselectedIcon = Icons.Outlined.Bedtime
            ),
            NavDestination(
                tab = AppTab.AI_HUB,
                label = "AI Hub",
                selectedIcon = Icons.Filled.AutoAwesome,
                unselectedIcon = Icons.Outlined.AutoAwesome
            ),
            NavDestination(
                tab = AppTab.SAFETY,
                label = "Safety",
                selectedIcon = Icons.Filled.Security,
                unselectedIcon = Icons.Outlined.Security
            )
        )
    }

    KidShieldTheme(skin = uiState.settings.customization.skin) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedSkinBackdrop(
                        skin = uiState.settings.customization.skin,
                        animationStyle = uiState.settings.customization.animationStyle,
                        modifier = Modifier.fillMaxSize()
                    )

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = if (kioskLockActive) WindowInsets(0) else WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        destinations.forEach { dest ->
                            val selected = uiState.selectedTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { kidShieldViewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            val rootModifier = if (kioskLockActive) {
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.displayCutout)
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            }

            Row(modifier = rootModifier) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        destinations.forEach { dest ->
                            val selected = uiState.selectedTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { kidShieldViewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("rail_${dest.tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    KidShieldTopBar(
                        childName = uiState.settings.childName,
                        customization = uiState.settings.customization,
                        isPinConfigured = uiState.settings.isPinConfigured,
                        isPinLockEnabled = uiState.settings.isPinLockEnabled,
                        isParentUnlocked = uiState.isParentUnlocked,
                        onLockActionClick = {
                            when {
                                !uiState.settings.isPinConfigured -> kidShieldViewModel.startPinSetup()
                                uiState.isProtectedLocked -> kidShieldViewModel.requestUnlockForAction {}
                                else -> {
                                    attemptedAutoPinForCurrentLock = false
                                    kidShieldViewModel.lockParentSession()
                                }
                            }
                        },
                        onStudioClick = kidShieldViewModel::openKidStudio,
                        onCreditsClick = kidShieldViewModel::openContactCredits
                    )

                    if (kioskLockActive) {
                        ChildKioskLockBanner(
                            isScreenPinned = uiState.isScreenPinned,
                            onPinScreenClick = {
                                activity?.let { act ->
                                    runCatching { act.startLockTask() }
                                    kidShieldViewModel.updateScreenPinningState(act.isInLockTaskMode())
                                }
                            },
                            onUnlockClick = { kidShieldViewModel.requestUnlockForAction {} }
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (uiState.selectedTab) {
                            AppTab.OVERVIEW -> OverviewScreen(
                                uiState = uiState,
                                onRefreshUsage = kidShieldViewModel::refreshUsageStats,
                                onGrantUsageAccess = kidShieldViewModel::openUsageAccessSettings,
                                onToggleDevicePaused = kidShieldViewModel::toggleDevicePaused,
                                onToggleLiveMonitoring = kidShieldViewModel::setLiveMonitoring,
                                onOpenTab = kidShieldViewModel::selectTab,
                                onOpenAiMode = { mode ->
                                    aiHubViewModel.selectMode(mode)
                                    kidShieldViewModel.selectTab(AppTab.AI_HUB)
                                },
                                onOpenConsolesSync = kidShieldViewModel::openConsolesSyncPage,
                                onOpenKidStudio = kidShieldViewModel::openKidStudio,
                                onSelectEmoticon = kidShieldViewModel::selectActiveEmoticon,
                                onOpenSpotifyCollection = kidShieldViewModel::openSpotifyCollection,
                                onEditAppRule = kidShieldViewModel::openAppRuleEditor
                            )

                            AppTab.APPS -> AppsScreen(
                                uiState = uiState,
                                onSearchQueryChange = kidShieldViewModel::updateSearchQuery,
                                onFilterSelect = kidShieldViewModel::selectAppFilter,
                                onAppClick = kidShieldViewModel::openAppRuleEditor
                            )

                            AppTab.SCHEDULES -> SchedulesScreen(
                                settings = uiState.settings,
                                authorizedLinks = uiState.authorizedLinks,
                                authorizedConsolesCount = uiState.authorizedConsoles.size,
                                onUpdateChildName = kidShieldViewModel::updateChildName,
                                onUpdateDailyCap = kidShieldViewModel::updateDailyScreenLimit,
                                onSaveBedtime = kidShieldViewModel::updateBedtimeSchedule,
                                onAddAuthorizedLink = kidShieldViewModel::addAuthorizedLink,
                                onRemoveAuthorizedLink = kidShieldViewModel::removeAuthorizedLink,
                                onOpenConsolesSync = kidShieldViewModel::openConsolesSyncPage
                            )

                            AppTab.AI_HUB -> AiHubScreen(
                                uiState = aiHubState,
                                onSelectMode = aiHubViewModel::selectMode,
                                onSendSearchQuery = aiHubViewModel::sendSearchQuery,
                                onClearSearchChat = aiHubViewModel::clearSearchChat,
                                onPickMusicImage = aiHubViewModel::loadInspirationImage,
                                onClearMusicImage = aiHubViewModel::clearInspirationImage,
                                onGenerateTrack = aiHubViewModel::generateMusicTrack,
                                onToggleTrackPlayback = aiHubViewModel::toggleTrackPlayback
                            )

                            AppTab.SAFETY -> SafetyScreen(
                                uiState = uiState,
                                onSetupOrChangePin = kidShieldViewModel::startPinSetup,
                                onTogglePinLock = kidShieldViewModel::togglePinLockEnabled,
                                onLockNow = {
                                    attemptedAutoPinForCurrentLock = false
                                    kidShieldViewModel.lockParentSession()
                                },
                                onOpenUsageAccessSettings = kidShieldViewModel::openUsageAccessSettings,
                                onClearActivityLogs = kidShieldViewModel::clearActivityLogs,
                                onOpenComplianceCarousel = kidShieldViewModel::openComplianceCarousel,
                                onOpenContactCredits = kidShieldViewModel::openContactCredits,
                                onOpenConsolesSync = kidShieldViewModel::openConsolesSyncPage
                            )
                        }
                    }
                }
            }
        }

        val selectedApp = uiState.selectedAppForRule
        if (selectedApp != null) {
            AppRuleEditorSheet(
                app = selectedApp,
                onDismiss = kidShieldViewModel::dismissAppRuleEditor,
                onSave = { limitMinutes, isBlocked ->
                    kidShieldViewModel.saveAppRule(selectedApp, limitMinutes, isBlocked)
                }
            )
        }

        if (uiState.showConsolesSyncPage) {
            ConsolesSyncScreen(
                consoles = uiState.authorizedConsoles,
                isFullScreenLocked = kioskLockActive,
                onBack = kidShieldViewModel::closeConsolesSyncPage,
                onAddConsole = kidShieldViewModel::addAuthorizedConsole,
                onToggleAuthorization = kidShieldViewModel::toggleConsoleAuthorization,
                onSyncConsole = kidShieldViewModel::syncConsole,
                onSyncAll = kidShieldViewModel::syncAllConsoles,
                onRemoveConsole = kidShieldViewModel::removeConsole
            )
        }

        if (uiState.showKidStudio) {
            KidStudioScreen(
                childName = uiState.settings.childName,
                config = uiState.settings.customization,
                burstId = uiState.emoticonBurstId,
                isFullScreenLocked = kioskLockActive,
                onBack = kidShieldViewModel::closeKidStudio,
                onSelectSkin = kidShieldViewModel::selectSkin,
                onSelectAnimation = kidShieldViewModel::selectWidgetAnimation,
                onUpdateAvatarCreator = kidShieldViewModel::updateAvatarCreator,
                onToggleUseUploadedAvatar = kidShieldViewModel::setUseUploadedAvatar,
                onUploadCustomImage = kidShieldViewModel::saveCustomMediaUpload,
                onResetCustomImage = kidShieldViewModel::resetCustomMedia,
                onSelectEmoticon = kidShieldViewModel::selectActiveEmoticon
            )
        }

        if (uiState.showSpotifyCollection) {
            SpotifyCollectionScreen(
                tracks = uiState.spotifyTracks,
                animationStyle = uiState.settings.customization.animationStyle,
                isFullScreenLocked = kioskLockActive,
                onBack = kidShieldViewModel::closeSpotifyCollection,
                onAddTrack = kidShieldViewModel::addSpotifyTrack,
                onRemoveTrack = kidShieldViewModel::removeSpotifyTrack
            )
        }

        if (uiState.pinPromptPurpose != PinPromptPurpose.NONE) {
            PinLockScreen(
                purpose = uiState.pinPromptPurpose,
                errorMessage = uiState.pinErrorMessage,
                cooldownSeconds = uiState.pinCooldownSeconds,
                onDismiss = kidShieldViewModel::dismissPinPrompt,
                onSetupComplete = kidShieldViewModel::completeNewPinSetup,
                onVerifySubmit = kidShieldViewModel::submitPinForVerification
            )
        }

        if (uiState.shouldShowWelcomeCarousel) {
            WelcomeComplianceCarousel(
                alreadyAccepted = uiState.settings.hasAcceptedCompliance,
                onAcceptPolicy = kidShieldViewModel::acceptCompliancePolicy,
                onDismissReplay = kidShieldViewModel::closeComplianceReplayIfAccepted,
                onOpenCredits = kidShieldViewModel::openContactCredits
            )
        }

        if (uiState.showContactCredits) {
            ContactCreditsScreen(
                isFullScreenLocked = kioskLockActive,
                onBack = kidShieldViewModel::closeContactCredits,
                onOpenComplianceCarousel = {
                    kidShieldViewModel.closeContactCredits()
                    kidShieldViewModel.openComplianceCarousel()
                }
            )
        }
                }
            }
        }
    }
}

@Composable
private fun ChildKioskLockBanner(
    isScreenPinned: Boolean,
    onPinScreenClick: () -> Unit,
    onUnlockClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 8.dp)
            .testTag("child_kiosk_lock_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isScreenPinned) Icons.Default.Fullscreen else Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isScreenPinned) {
                        "Full-Screen Kiosk · Screen Pinned"
                    } else {
                        "Child Lock · Full-Screen Frame"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Only approved menus & content active",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isScreenPinned) {
                TextButton(
                    onClick = onPinScreenClick,
                    modifier = Modifier.testTag("kiosk_pin_screen_button")
                ) {
                    Text("Pin Screen")
                }
            } else {
                TextButton(
                    onClick = onUnlockClick,
                    modifier = Modifier.testTag("kiosk_unlock_button")
                ) {
                    Text("PIN")
                }
            }
        }
    }
}

