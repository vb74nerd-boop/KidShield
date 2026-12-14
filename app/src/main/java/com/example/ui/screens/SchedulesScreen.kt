package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AppShortcut
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.AuthorizedLinkEntity
import com.example.model.AuthorizedLinkType
import com.example.model.ParentSettings
import com.example.ui.components.formatDurationMinutes
import kotlin.math.roundToInt

private enum class EditingClockTarget {
    NONE,
    BEDTIME_START,
    BEDTIME_END
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SchedulesScreen(
    settings: ParentSettings,
    authorizedLinks: List<AuthorizedLinkEntity>,
    authorizedConsolesCount: Int,
    onUpdateChildName: (String) -> Unit,
    onUpdateDailyCap: (Int) -> Unit,
    onSaveBedtime: (
        enabled: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        daysMask: Int
    ) -> Unit,
    onAddAuthorizedLink: (AuthorizedLinkType, label: String, url: String) -> Unit,
    onRemoveAuthorizedLink: (AuthorizedLinkEntity) -> Unit,
    onOpenConsolesSync: () -> Unit
) {
    val context = LocalContext.current
    var childNameInput by remember(settings.childName) { mutableStateOf(settings.childName) }
    var capMinutes by remember(settings.dailyScreenLimitMinutes) {
        mutableFloatStateOf(settings.dailyScreenLimitMinutes.toFloat())
    }
    var bedtimeEnabled by remember(settings.bedtimeEnabled) {
        mutableStateOf(settings.bedtimeEnabled)
    }
    var startHour by remember(settings.bedtimeStartHour) { mutableIntStateOf(settings.bedtimeStartHour) }
    var startMinute by remember(settings.bedtimeStartMinute) { mutableIntStateOf(settings.bedtimeStartMinute) }
    var endHour by remember(settings.bedtimeEndHour) { mutableIntStateOf(settings.bedtimeEndHour) }
    var endMinute by remember(settings.bedtimeEndMinute) { mutableIntStateOf(settings.bedtimeEndMinute) }
    var daysMask by remember(settings.bedtimeDaysMask) { mutableIntStateOf(settings.bedtimeDaysMask) }
    var clockTarget by remember { mutableStateOf(EditingClockTarget.NONE) }

    var selectedLinkType by remember { mutableStateOf(AuthorizedLinkType.YOUTUBE_CHANNEL) }
    var linkLabelInput by remember { mutableStateOf("") }
    var linkUrlInput by remember { mutableStateOf("") }
    var activeStreamLink by remember { mutableStateOf<AuthorizedLinkEntity?>(null) }

    fun isDirectMediaStream(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains(".m3u8") || lower.contains(".mp4") || lower.contains(".webm")
    }

    fun openAuthorizedLink(link: AuthorizedLinkEntity) {
        if (isDirectMediaStream(link.url)) {
            activeStreamLink = link
        } else {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
            }
        }
    }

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
            },
            dismissButton = {
                Button(onClick = { activeStreamLink = null }) {
                    Text("Close")
                }
            }
        )
    }

    if (clockTarget != EditingClockTarget.NONE) {
        val initialHour = if (clockTarget == EditingClockTarget.BEDTIME_START) startHour else endHour
        val initialMinute = if (clockTarget == EditingClockTarget.BEDTIME_START) startMinute else endMinute
        val pickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = { clockTarget = EditingClockTarget.NONE },
            title = {
                Text(
                    if (clockTarget == EditingClockTarget.BEDTIME_START) {
                        "Bedtime Start"
                    } else {
                        "Morning Wake Time"
                    }
                )
            },
            text = {
                TimePicker(state = pickerState)
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (clockTarget == EditingClockTarget.BEDTIME_START) {
                            startHour = pickerState.hour
                            startMinute = pickerState.minute
                        } else {
                            endHour = pickerState.hour
                            endMinute = pickerState.minute
                        }
                        clockTarget = EditingClockTarget.NONE
                        onSaveBedtime(
                            bedtimeEnabled,
                            startHour,
                            startMinute,
                            endHour,
                            endMinute,
                            daysMask
                        )
                    }
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { clockTarget = EditingClockTarget.NONE }) {
                    Text("Cancel")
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
            // Child Profile Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Child Profile Setup",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = childNameInput,
                                onValueChange = { childNameInput = it },
                                label = { Text("Device Label / Child Name") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("child_name_input")
                            )
                            Button(
                                onClick = { onUpdateChildName(childNameInput) },
                                enabled = childNameInput.isNotBlank() && childNameInput != settings.childName,
                                modifier = Modifier.testTag("save_child_name_button")
                            ) {
                                Text("Save")
                            }
                        }
                    }
                }
            }

            // Authorized YouTube Channels, Websites & App Links Setup Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Column {
                                Text(
                                    text = "Authorized Links & TV Channels",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Whitelist YouTube, TV streaming channels, websites & app links",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AuthorizedLinkType.entries.forEach { linkType ->
                                FilterChip(
                                    selected = selectedLinkType == linkType,
                                    onClick = { selectedLinkType = linkType },
                                    label = { Text(linkType.title) },
                                    modifier = Modifier.testTag("link_type_${linkType.name.lowercase()}")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = linkLabelInput,
                            onValueChange = { linkLabelInput = it },
                            label = {
                                Text(
                                    if (selectedLinkType == AuthorizedLinkType.TV_STREAMING) {
                                        "Channel Name (e.g. Rai Gulp, Boing, Pluto TV)"
                                    } else {
                                        "Name (e.g. SciShow Kids, Khan Academy)"
                                    }
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("authorized_link_label_input")
                        )

                        OutlinedTextField(
                            value = linkUrlInput,
                            onValueChange = { linkUrlInput = it },
                            label = { Text("${selectedLinkType.title} URL") },
                            placeholder = { Text(selectedLinkType.hint) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("authorized_link_url_input")
                        )

                        Button(
                            onClick = {
                                onAddAuthorizedLink(selectedLinkType, linkLabelInput, linkUrlInput)
                                linkLabelInput = ""
                                linkUrlInput = ""
                            },
                            enabled = linkUrlInput.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_authorized_link_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddLink,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Authorize ${selectedLinkType.title}")
                        }
                    }
                }
            }

            if (authorizedLinks.isNotEmpty()) {
                item {
                    Text(
                        text = "Approved Destinations (${authorizedLinks.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(authorizedLinks, key = { it.id }) { link ->
                    AuthorizedLinkRow(
                        link = link,
                        onOpen = { openAuthorizedLink(link) },
                        onDelete = { onRemoveAuthorizedLink(link) }
                    )
                }
            }

            // Authorized Game Consoles & Sync Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Authorized Game Consoles",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (authorizedConsolesCount == 0) {
                                        "Link PlayStation, Xbox, Nintendo Switch or Steam & sync play limits"
                                    } else {
                                        "$authorizedConsolesCount console(s) linked & ready to sync"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = onOpenConsolesSync,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_consoles_sync_setup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Consoles Link & Sync")
                        }
                    }
                }
            }

            // Daily Screen Time Cap Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "Daily Screen Allowance",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = formatDurationMinutes(capMinutes.roundToInt()),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        Slider(
                            value = capMinutes,
                            onValueChange = { capMinutes = it },
                            onValueChangeFinished = {
                                onUpdateDailyCap(capMinutes.roundToInt())
                            },
                            valueRange = 30f..480f,
                            steps = 14
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(60, 90, 120, 180, 240).forEach { preset ->
                                FilterChip(
                                    selected = capMinutes.roundToInt() == preset,
                                    onClick = {
                                        capMinutes = preset.toFloat()
                                        onUpdateDailyCap(preset)
                                    },
                                    label = { Text(formatDurationMinutes(preset)) }
                                )
                            }
                        }
                    }
                }
            }

            // Bedtime Downtime Card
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
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bedtime,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Column {
                                    Text(
                                        text = "Bedtime Downtime",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Automatically wind down screen access",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = bedtimeEnabled,
                                onCheckedChange = { enabled ->
                                    bedtimeEnabled = enabled
                                    onSaveBedtime(
                                        enabled,
                                        startHour,
                                        startMinute,
                                        endHour,
                                        endMinute,
                                        daysMask
                                    )
                                },
                                modifier = Modifier.testTag("bedtime_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { clockTarget = EditingClockTarget.BEDTIME_START },
                                enabled = bedtimeEnabled,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Starts", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = String.format("%02d:%02d", startHour, startMinute),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { clockTarget = EditingClockTarget.BEDTIME_END },
                                enabled = bedtimeEnabled,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Ends", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = String.format("%02d:%02d", endHour, endMinute),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }

                        val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            dayLabels.forEachIndexed { idx, label ->
                                val bit = 1 shl idx
                                val active = (daysMask and bit) != 0
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active && bedtimeEnabled) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        )
                                        .clickable(enabled = bedtimeEnabled) {
                                            daysMask = daysMask xor bit
                                            onSaveBedtime(
                                                bedtimeEnabled,
                                                startHour,
                                                startMinute,
                                                endHour,
                                                endMinute,
                                                daysMask
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active && bedtimeEnabled) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun AuthorizedLinkRow(
    link: AuthorizedLinkEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit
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
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = type.title,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = link.label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${type.title} · ${link.url}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onOpen) {
                Icon(
                    imageVector = Icons.Default.OpenInNew,
                    contentDescription = "Open ${link.label}",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_authorized_link_${link.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Remove ${link.label}",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
