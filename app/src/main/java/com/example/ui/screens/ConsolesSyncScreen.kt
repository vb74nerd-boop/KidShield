package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AuthorizedConsoleEntity
import com.example.model.ConsolePlatform
import com.example.ui.components.formatDurationMinutes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConsolesSyncScreen(
    consoles: List<AuthorizedConsoleEntity>,
    isFullScreenLocked: Boolean,
    onBack: () -> Unit,
    onAddConsole: (ConsolePlatform, String, String, Int) -> Unit,
    onToggleAuthorization: (AuthorizedConsoleEntity) -> Unit,
    onSyncConsole: (AuthorizedConsoleEntity) -> Unit,
    onSyncAll: () -> Unit,
    onRemoveConsole: (AuthorizedConsoleEntity) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var selectedPlatform by remember { mutableStateOf(ConsolePlatform.PLAYSTATION) }
    var consoleNameInput by remember { mutableStateOf("") }
    var companionUrlInput by remember { mutableStateOf(ConsolePlatform.PLAYSTATION.defaultCompanionUrl) }
    var dailyLimitMinutes by remember { mutableFloatStateOf(60f) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = if (isFullScreenLocked) WindowInsets(0) else WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("consoles_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Authorized Game Consoles",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${consoles.count { it.isAuthorized }} active · ${consoles.size} linked",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = onSyncAll,
                        enabled = consoles.isNotEmpty(),
                        modifier = Modifier.testTag("sync_all_consoles_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sync All")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.SportsEsports,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Link & Authorize Console",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Connect family console portals, set daily limits & sync rules",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ConsolePlatform.entries.forEach { platform ->
                                    FilterChip(
                                        selected = selectedPlatform == platform,
                                        onClick = {
                                            val previousDefault = selectedPlatform.defaultCompanionUrl
                                            selectedPlatform = platform
                                            if (companionUrlInput.isBlank() || companionUrlInput == previousDefault) {
                                                companionUrlInput = platform.defaultCompanionUrl
                                            }
                                        },
                                        label = { Text(platform.displayName) },
                                        modifier = Modifier.testTag("console_platform_${platform.name.lowercase()}")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = consoleNameInput,
                                onValueChange = { consoleNameInput = it },
                                label = { Text("Console Name (e.g. Living Room PS5, Alex's Switch)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("console_name_input")
                            )

                            OutlinedTextField(
                                value = companionUrlInput,
                                onValueChange = { companionUrlInput = it },
                                label = { Text("Family Companion Portal / App Link") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("console_url_input")
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Daily Console Play Limit",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = formatDurationMinutes(dailyLimitMinutes.roundToInt()),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Slider(
                                    value = dailyLimitMinutes,
                                    onValueChange = { dailyLimitMinutes = it },
                                    valueRange = 30f..240f,
                                    steps = 6
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(30, 60, 90, 120).forEach { preset ->
                                        FilterChip(
                                            selected = dailyLimitMinutes.roundToInt() == preset,
                                            onClick = { dailyLimitMinutes = preset.toFloat() },
                                            label = { Text(formatDurationMinutes(preset)) }
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    onAddConsole(
                                        selectedPlatform,
                                        consoleNameInput,
                                        companionUrlInput,
                                        dailyLimitMinutes.roundToInt()
                                    )
                                    consoleNameInput = ""
                                    companionUrlInput = selectedPlatform.defaultCompanionUrl
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_authorized_console_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddLink,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Link & Authorize Console")
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Linked Consoles (${consoles.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (consoles.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "No game consoles linked yet",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Select PlayStation, Xbox, Nintendo Switch, or Steam above to authorize a console and sync daily play allowances.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(consoles, key = { it.id }) { console ->
                        AuthorizedConsoleCard(
                            console = console,
                            onToggleAuthorization = { onToggleAuthorization(console) },
                            onSync = { onSyncConsole(console) },
                            onOpenPortal = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(console.companionUrl))
                                    )
                                }
                            },
                            onRemove = { onRemoveConsole(console) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun AuthorizedConsoleCard(
    console: AuthorizedConsoleEntity,
    onToggleAuthorization: () -> Unit,
    onSync: () -> Unit,
    onOpenPortal: () -> Unit,
    onRemove: () -> Unit
) {
    val platform = runCatching { ConsolePlatform.valueOf(console.platform) }
        .getOrDefault(ConsolePlatform.OTHER)
    val syncedText = remember(console.lastSyncedAt) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(console.lastSyncedAt))
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("console_card_${console.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (console.isAuthorized) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = platform.displayName,
                            tint = if (console.isAuthorized) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = console.consoleName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${platform.displayName} · ${formatDurationMinutes(console.dailyLimitMinutes)}/day",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Last synced: $syncedText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = console.isAuthorized,
                    onCheckedChange = { onToggleAuthorization() },
                    modifier = Modifier.testTag("toggle_console_${console.id}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onSync,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sync_console_${console.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync")
                }

                OutlinedButton(
                    onClick = onOpenPortal,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_console_portal_${console.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Portal")
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("delete_console_${console.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove ${console.consoleName}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
