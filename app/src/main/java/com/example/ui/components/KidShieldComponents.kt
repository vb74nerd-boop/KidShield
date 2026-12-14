package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLimitStatus
import com.example.model.DailyUsageBar
import com.example.model.KidCustomizationConfig
import com.example.ui.animations.KidBrandLogo
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.GuardianTeal
import com.example.ui.theme.PadlockAmber

fun formatDurationMinutes(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}

@Composable
fun KidShieldTopBar(
    childName: String,
    customization: KidCustomizationConfig,
    isPinConfigured: Boolean,
    isPinLockEnabled: Boolean,
    isParentUnlocked: Boolean,
    onLockActionClick: () -> Unit,
    onStudioClick: () -> Unit,
    onCreditsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KidBrandLogo(
                uploadedLogoPath = customization.uploadedLogoPath,
                size = 42.dp
            )
            Column {
                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "$childName's Space ${customization.activeEmoticon}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val locked = isPinConfigured && isPinLockEnabled && !isParentUnlocked
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onStudioClick,
                modifier = Modifier.testTag("top_bar_studio_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = "Kid Customization Studio",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(
                onClick = onCreditsClick,
                modifier = Modifier.testTag("top_bar_credits_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "Contact and Credits",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                onClick = onLockActionClick,
                shape = CircleShape,
                color = when {
                    !isPinConfigured -> MaterialTheme.colorScheme.tertiaryContainer
                    locked -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.secondaryContainer
                },
                modifier = Modifier.testTag("parent_lock_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = when {
                            !isPinConfigured -> Icons.Default.Shield
                            locked -> Icons.Default.Lock
                            else -> Icons.Default.LockOpen
                        },
                        contentDescription = "Parent lock status",
                        modifier = Modifier.size(16.dp),
                        tint = when {
                            !isPinConfigured -> MaterialTheme.colorScheme.onTertiaryContainer
                            locked -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                    Text(
                        text = when {
                            !isPinConfigured -> "Set PIN"
                            locked -> "Unlock"
                            else -> "Lock"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            !isPinConfigured -> MaterialTheme.colorScheme.onTertiaryContainer
                            locked -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun UsageAccessBanner(
    onGrantClick: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(id = R.string.usage_access_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Text(
                text = stringResource(id = R.string.usage_access_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.88f)
            )
            Button(
                onClick = onGrantClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("grant_usage_access_button")
            ) {
                Text(stringResource(id = R.string.grant_usage_access))
            }
        }
    }
}

@Composable
fun ScreenTimeRingCard(
    usedMinutes: Int,
    dailyCapMinutes: Int,
    hasUsagePermission: Boolean,
    restrictedCount: Int,
    blockedCount: Int
) {
    val targetFraction = if (dailyCapMinutes > 0) {
        (usedMinutes.toFloat() / dailyCapMinutes.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedSweep by animateFloatAsState(
        targetValue = targetFraction * 270f,
        animationSpec = tween(durationMillis = 650),
        label = "screenTimeSweep"
    )

    val ringColor = when {
        targetFraction >= 1f -> AlertCoral
        targetFraction >= 0.8f -> PadlockAmber
        else -> GuardianTeal
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val remaining = (dailyCapMinutes - usedMinutes).coerceAtLeast(0)

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier.size(124.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 12.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = trackColor,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                ringColor.copy(alpha = 0.7f),
                                ringColor
                            )
                        ),
                        startAngle = 135f,
                        sweepAngle = animatedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (hasUsagePermission) formatDurationMinutes(usedMinutes) else "--",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "of ${formatDurationMinutes(dailyCapMinutes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Today's Screen Time",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (!hasUsagePermission) {
                        "Grant Usage Access to measure live app activity."
                    } else if (remaining == 0) {
                        "Daily screen cap reached."
                    } else {
                        "${formatDurationMinutes(remaining)} remaining in today's allowance."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniMetricBadge(
                        label = "$restrictedCount rules",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    MiniMetricBadge(
                        label = "$blockedCount blocked",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@Composable
fun MiniMetricBadge(
    label: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun WeeklyTrendCard(
    bars: List<DailyUsageBar>,
    dailyCapMinutes: Int
) {
    val maxMinutes = maxOf(
        dailyCapMinutes,
        bars.maxOfOrNull { it.minutes } ?: 60,
        60
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val mutedColor = MaterialTheme.colorScheme.surfaceVariant
    val capLineColor = PadlockAmber.copy(alpha = 0.7f)

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "7-Day Screen Activity",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Cap: ${formatDurationMinutes(dailyCapMinutes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = PadlockAmber
                )
            }

            if (bars.isEmpty()) {
                Text(
                    text = "No daily usage bars recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                ) {
                    val count = bars.size.coerceAtLeast(1)
                    val slotWidth = size.width / count
                    val barWidth = (slotWidth * 0.44f).coerceAtMost(28.dp.toPx())
                    val capY = size.height * (1f - (dailyCapMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f))

                    drawLine(
                        color = capLineColor,
                        start = Offset(0f, capY),
                        end = Offset(size.width, capY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )

                    bars.forEachIndexed { idx, bar ->
                        val ratio = (bar.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.05f, 1f)
                        val barHeight = size.height * ratio
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        val top = size.height - barHeight
                        val color = when {
                            bar.isToday -> secondaryColor
                            bar.minutes > dailyCapMinutes -> PadlockAmber
                            bar.minutes > 0 -> primaryColor.copy(alpha = 0.65f)
                            else -> mutedColor
                        }
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(left, top),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    bars.forEach { bar ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = bar.dayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (bar.isToday) FontWeight.Bold else FontWeight.Normal,
                                color = if (bar.isToday) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = formatDurationMinutes(bar.minutes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppIconAvatar(
    bitmap: Bitmap?,
    appName: String,
    size: Dp = 44.dp
) {
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "$appName icon",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = appName.firstOrNull()?.uppercase() ?: "A",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun AppLimitBadge(status: AppLimitStatus, limitMinutes: Int) {
    val (label, bg, fg) = when (status) {
        AppLimitStatus.BLOCKED -> Triple(
            "Blocked",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        AppLimitStatus.LIMIT_REACHED -> Triple(
            "Limit Reached",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        AppLimitStatus.NEAR_LIMIT -> Triple(
            "${limitMinutes}m cap",
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        AppLimitStatus.WITHIN_LIMIT -> Triple(
            "${limitMinutes}m cap",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        AppLimitStatus.UNRESTRICTED -> Triple(
            "No limit",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
