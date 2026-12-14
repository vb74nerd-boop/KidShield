package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AppShortcut
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.CustomMediaStorage
import com.example.data.local.AuthorizedLinkEntity
import com.example.model.AppUsageInfo
import com.example.model.AuthorizedLinkType
import com.example.model.KidEmoticonLibrary
import com.example.ui.AiHubMode
import com.example.ui.AppTab
import com.example.ui.KidShieldUiState
import com.example.ui.animations.EmoticonBurstOverlay
import com.example.ui.animations.KidAvatarBadge
import com.example.ui.animations.KidBrandLogo
import com.example.ui.animations.kidAnimatedWidget
import com.example.ui.animations.kidBounceTap
import com.example.ui.components.AppIconAvatar
import com.example.ui.components.AppLimitBadge
import com.example.ui.components.ScreenTimeRingCard
import com.example.ui.components.UsageAccessBanner
import com.example.ui.components.WeeklyTrendCard
import com.example.ui.components.formatDurationMinutes

@Composable
fun OverviewScreen(
    uiState: KidShieldUiState,
    onRefreshUsage: () -> Unit,
    onGrantUsageAccess: () -> Unit,
    onToggleDevicePaused: () -> Unit,
    onToggleLiveMonitoring: (Boolean) -> Unit,
    onOpenTab: (AppTab) -> Unit,
    onOpenAiMode: (AiHubMode) -> Unit,
    onOpenConsolesSync: () -> Unit,
    onOpenKidStudio: () -> Unit,
    onSelectEmoticon: (String) -> Unit,
    onOpenSpotifyCollection: () -> Unit,
    onEditAppRule: (AppUsageInfo) -> Unit
) {
    val context = LocalContext.current
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onToggleLiveMonitoring(true)
    }

    fun requestMonitoringToggle(desired: Boolean) {
        if (!desired) {
            onToggleLiveMonitoring(false)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        onToggleLiveMonitoring(true)
    }

    val topUsedApps = uiState.apps.take(5)
    var activeStreamLink by remember { mutableStateOf<AuthorizedLinkEntity?>(null) }
    var activeInAppWebLink by remember { mutableStateOf<AuthorizedLinkEntity?>(null) }

    val streamToPlay = activeStreamLink
    if (streamToPlay != null) {
        AlertDialog(
            onDismissRequest = { activeStreamLink = null },
            title = { Text(streamToPlay.label) },
            text = {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setVideoURI(Uri.parse(streamToPlay.url))
                            setOnPreparedListener { start() }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                )
            },
            confirmButton = {
                if (!uiState.isProtectedLocked) {
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(streamToPlay.url))
                                )
                            }
                            activeStreamLink = null
                        }
                    ) {
                        Text("Open External")
                    }
                }
            },
            dismissButton = {
                Button(onClick = { activeStreamLink = null }) {
                    Text("Close")
                }
            }
        )
    }

    val inAppWebLink = activeInAppWebLink
    if (inAppWebLink != null) {
        AlertDialog(
            onDismissRequest = { activeInAppWebLink = null },
            title = { Text(inAppWebLink.label) },
            text = {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val scheme = request?.url?.scheme?.lowercase()
                                    return scheme != "http" && scheme != "https"
                                }
                            }
                            loadUrl(inAppWebLink.url)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                )
            },
            confirmButton = {
                Button(onClick = { activeInAppWebLink = null }) {
                    Text("Done")
                }
            }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!uiState.hasUsagePermission) {
                item {
                    UsageAccessBanner(onGrantClick = onGrantUsageAccess)
                }
            }

            // Swipeable Interactive Kid Space Deck (Avatar + Emoticons | Spotify & Studio | Guardian Controls)
            item {
                val pagerState = rememberPagerState(pageCount = { 3 })
                val customization = uiState.settings.customization
                val customBanner = remember(customization.uploadedBannerPath) {
                    CustomMediaStorage.decodeFileBitmap(customization.uploadedBannerPath)
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalPager(
                        state = pagerState,
                        pageSpacing = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kid_interactive_swipe_pager")
                    ) { page ->
                        when (page) {
                            0 -> {
                                // Slide 1: Kid Avatar, Custom Banner, Logo & Animated Mood Emoticons
                                Card(
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .kidAnimatedWidget(customization.animationStyle, index = 0)
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(152.dp)
                                        ) {
                                            if (customBanner != null) {
                                                Image(
                                                    bitmap = customBanner.asImageBitmap(),
                                                    contentDescription = "Custom Kid Space banner",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Image(
                                                    painter = painterResource(id = R.drawable.img_kid_studio_banner),
                                                    contentDescription = "KidSpace banner",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            colors = listOf(
                                                                Color.Black.copy(alpha = 0.25f),
                                                                Color.Black.copy(alpha = 0.72f)
                                                            )
                                                        )
                                                    )
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    KidAvatarBadge(
                                                        config = customization,
                                                        size = 78.dp
                                                    )
                                                    EmoticonBurstOverlay(
                                                        emoticon = customization.activeEmoticon,
                                                        burstId = uiState.emoticonBurstId
                                                    )
                                                }

                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        KidBrandLogo(
                                                            uploadedLogoPath = customization.uploadedLogoPath,
                                                            size = 24.dp
                                                        )
                                                        Text(
                                                            text = "Hi, ${uiState.settings.childName}!",
                                                            style = MaterialTheme.typography.titleLarge,
                                                            color = Color.White,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Text(
                                                        text = "${customization.skin.displayName} · ${customization.animationStyle.displayName}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color.White.copy(alpha = 0.88f)
                                                    )
                                                    Surface(
                                                        onClick = onOpenKidStudio,
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                        modifier = Modifier.testTag("overview_open_studio_pill")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Palette,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = "Customize Skins & Avatar",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Interactive Emoticons Strip
                                        Column(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Tap Mood Emoticon",
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                                Text(
                                                    text = "Swipe card →",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                items(KidEmoticonLibrary.defaultMoods) { emoji ->
                                                    val selected = customization.activeEmoticon == emoji
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (selected) {
                                                            MaterialTheme.colorScheme.tertiaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                                        },
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .kidBounceTap { onSelectEmoticon(emoji) }
                                                            .testTag("overview_emoticon_$emoji")
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(text = emoji, fontSize = 22.sp)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            1 -> {
                                // Slide 2: Spotify Selected Tracks & Creative Hub
                                Card(
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(236.dp)
                                        .kidAnimatedWidget(customization.animationStyle, index = 1)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(18.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = Color(0xFF1DB954),
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Default.LibraryMusic,
                                                        contentDescription = "Spotify",
                                                        tint = Color.Black
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Spotify & Music Vibes",
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "${uiState.spotifyTracks.size} selected track(s) in family collection",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color(0xFFCBD5E1)
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Button(
                                                onClick = onOpenSpotifyCollection,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color(0xFF1DB954),
                                                    contentColor = Color.Black
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("pager_spotify_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.LibraryMusic,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Spotify Tracks", fontWeight = FontWeight.Bold)
                                            }
                                            FilledTonalButton(
                                                onClick = { onOpenAiMode(AiHubMode.MUSIC_STUDIO) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.MusicNote,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("AI Music")
                                            }
                                        }

                                        Text(
                                            text = "Swipe left for Avatar or right for Guardian Shield →",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF94A3B8)
                                        )
                                    }
                                }
                            }

                            else -> {
                                // Slide 3: Guardian Hero & Live Protection Controls
                                Card(
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .kidAnimatedWidget(customization.animationStyle, index = 2)
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(110.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_guardian_hero),
                                                contentDescription = "KidShield protection banner",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            colors = listOf(
                                                                Color.Black.copy(alpha = 0.15f),
                                                                Color.Black.copy(alpha = 0.65f)
                                                            )
                                                        )
                                                    )
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column {
                                                    Text(
                                                        text = if (uiState.settings.isDevicePaused) {
                                                            "Focus Lock Active"
                                                        } else if (uiState.settings.isLiveMonitoringEnabled) {
                                                            "Guardian Shield Active"
                                                        } else {
                                                            "Ready to Protect"
                                                        },
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = Color.White
                                                    )
                                                    Text(
                                                        text = if (uiState.settings.bedtimeEnabled) {
                                                            String.format(
                                                                "Bedtime %02d:%02d – %02d:%02d",
                                                                uiState.settings.bedtimeStartHour,
                                                                uiState.settings.bedtimeStartMinute,
                                                                uiState.settings.bedtimeEndHour,
                                                                uiState.settings.bedtimeEndMinute
                                                            )
                                                        } else {
                                                            "Bedtime schedule off"
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color.White.copy(alpha = 0.88f)
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Default.Shield,
                                                    contentDescription = null,
                                                    tint = Color.White
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Live Guardian Monitoring",
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Switch(
                                                    checked = uiState.settings.isLiveMonitoringEnabled,
                                                    onCheckedChange = ::requestMonitoringToggle,
                                                    modifier = Modifier.testTag("live_monitoring_switch")
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                FilledTonalButton(
                                                    onClick = onToggleDevicePaused,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("pause_apps_button")
                                                ) {
                                                    Icon(
                                                        imageVector = if (uiState.settings.isDevicePaused) {
                                                            Icons.Default.PlayCircle
                                                        } else {
                                                            Icons.Default.PauseCircle
                                                        },
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.size(6.dp))
                                                    Text(
                                                        text = if (uiState.settings.isDevicePaused) {
                                                            "Resume"
                                                        } else {
                                                            "Pause All"
                                                        }
                                                    )
                                                }
                                                FilledTonalButton(
                                                    onClick = { onOpenTab(AppTab.SCHEDULES) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("quick_bedtime_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Bedtime,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.size(6.dp))
                                                    Text("Setup")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Swipe Pager Dots
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(3) { idx ->
                            val active = pagerState.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .height(7.dp)
                                    .width(if (active) 22.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    )
                            )
                        }
                    }
                }
            }

            // Dedicated Spotify Access + Selected Tracks Collection Button Card
            item {
                val animStyle = uiState.settings.customization.animationStyle
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = Color(0xFF111827),
                    modifier = Modifier
                        .fillMaxWidth()
                        .kidAnimatedWidget(animStyle, index = 1)
                        .kidBounceTap { onOpenSpotifyCollection() }
                        .testTag("overview_spotify_access_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1DB954),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.LibraryMusic,
                                    contentDescription = "Spotify Access",
                                    tint = Color.Black
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Spotify · Selected Tracks",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (uiState.spotifyTracks.isEmpty()) {
                                    "Open Spotify or add your curated tracks & playlists"
                                } else {
                                    "${uiState.spotifyTracks.size} selected track(s) ready to play"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                        Button(
                            onClick = onOpenSpotifyCollection,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1DB954),
                                contentColor = Color.Black
                            ),
                            modifier = Modifier.testTag("overview_spotify_button")
                        ) {
                            Text("Spotify", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Kid-Safe Approved Links (YouTube Channels, Websites & App Links)
            if (uiState.authorizedLinks.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Approved Links & Channels",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            TextButton(onClick = { onOpenTab(AppTab.SCHEDULES) }) {
                                Text("Manage")
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(uiState.authorizedLinks, key = { it.id }) { link ->
                                ApprovedLinkChipCard(
                                    link = link,
                                    onClick = {
                                        val lower = link.url.lowercase()
                                        if (lower.contains(".m3u8") || lower.contains(".mp4") || lower.contains(".webm")) {
                                            activeStreamLink = link
                                        } else if (uiState.isProtectedLocked) {
                                            if (lower.startsWith("http://") || lower.startsWith("https://")) {
                                                activeInAppWebLink = link
                                            }
                                        } else {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(link.url))
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Authorized Game Consoles Sync Quick Card
            item {
                Surface(
                    onClick = onOpenConsolesSync,
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("overview_consoles_sync_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.SportsEsports,
                                    contentDescription = "Authorized Game Consoles",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Authorized Game Consoles",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (uiState.authorizedConsoles.isEmpty()) {
                                    "Link PlayStation, Xbox, Switch or Steam & sync limits"
                                } else {
                                    val activeCount = uiState.authorizedConsoles.count { it.isAuthorized }
                                    "$activeCount active of ${uiState.authorizedConsoles.size} linked console(s)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(onClick = onOpenConsolesSync) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Sync")
                        }
                    }
                }
            }

            // Screen Time Ring Gauge
            item {
                ScreenTimeRingCard(
                    usedMinutes = uiState.totalUsageMinutesToday,
                    dailyCapMinutes = uiState.settings.dailyScreenLimitMinutes,
                    hasUsagePermission = uiState.hasUsagePermission,
                    restrictedCount = uiState.restrictedAppCount,
                    blockedCount = uiState.blockedAppCount
                )
            }

            // 7-Day Activity Bar Chart
            item {
                WeeklyTrendCard(
                    bars = uiState.weeklyBars,
                    dailyCapMinutes = uiState.settings.dailyScreenLimitMinutes
                )
            }

            // Quick AI Hub Entry Cards (Search Agent & Music Studio)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickAiFeatureCard(
                        title = "Fact-Check Guide",
                        subtitle = "Live Google Search",
                        icon = Icons.Default.TravelExplore,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_search_agent_card"),
                        onClick = { onOpenAiMode(AiHubMode.SEARCH_AGENT) }
                    )
                    QuickAiFeatureCard(
                        title = "Music Studio",
                        subtitle = "Prompt or Photo",
                        icon = Icons.Default.MusicNote,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_music_studio_card"),
                        onClick = { onOpenAiMode(AiHubMode.MUSIC_STUDIO) }
                    )
                }
            }

            // Top Used Apps Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Most Used Today",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onRefreshUsage,
                            modifier = Modifier.testTag("refresh_usage_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh usage statistics"
                            )
                        }
                        TextButton(onClick = { onOpenTab(AppTab.APPS) }) {
                            Text("See all")
                        }
                    }
                }
            }

            if (uiState.isLoadingUsage) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (topUsedApps.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No launcher apps detected yet. Tap refresh after granting Usage Access.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(topUsedApps, key = { it.packageName }) { app ->
                    TopAppUsageRow(
                        app = app,
                        hasUsagePermission = uiState.hasUsagePermission,
                        onClick = { onEditAppRule(app) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun QuickAiFeatureCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TopAppUsageRow(
    app: AppUsageInfo,
    hasUsagePermission: Boolean,
    onClick: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppIconAvatar(bitmap = app.iconBitmap, appName = app.appName, size = 44.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.categoryLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (hasUsagePermission) {
                            formatDurationMinutes(app.usageMinutesToday)
                        } else {
                            "--"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    AppLimitBadge(status = app.status, limitMinutes = app.dailyLimitMinutes)
                }
            }

            if (app.dailyLimitMinutes > 0 && !app.isBlocked) {
                LinearProgressIndicator(
                    progress = { app.limitProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (app.limitProgress >= 1f) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.secondary
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ApprovedLinkChipCard(
    link: AuthorizedLinkEntity,
    onClick: () -> Unit
) {
    val type = runCatching { AuthorizedLinkType.valueOf(link.linkType) }
        .getOrDefault(AuthorizedLinkType.WEBSITE)
    val icon = when (type) {
        AuthorizedLinkType.YOUTUBE_CHANNEL -> Icons.Default.PlayCircle
        AuthorizedLinkType.TV_STREAMING -> Icons.Default.LiveTv
        AuthorizedLinkType.WEBSITE -> Icons.Default.Language
        AuthorizedLinkType.APP_LINK -> Icons.Default.AppShortcut
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = type.title,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = link.label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = type.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Default.OpenInNew,
                contentDescription = "Open link",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
