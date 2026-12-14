package com.example.ui.animations

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CustomMediaStorage
import com.example.model.AppSkin
import com.example.model.AvatarAccessory
import com.example.model.AvatarFrameStyle
import com.example.model.KidCustomizationConfig
import com.example.model.WidgetAnimationStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun Modifier.kidAnimatedWidget(
    style: WidgetAnimationStyle,
    index: Int = 0
): Modifier = composed {
    if (style == WidgetAnimationStyle.CALM_MINIMAL) {
        return@composed this
    }
    val transition = rememberInfiniteTransition(label = "kidWidgetMotion")
    val phaseOffset = (index % 5) * 260

    when (style) {
        WidgetAnimationStyle.BOUNCY_SPRING -> {
            val scale by transition.animateFloat(
                initialValue = 0.992f,
                targetValue = 1.012f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1600, delayMillis = phaseOffset, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bouncyScale"
            )
            graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
        }

        WidgetAnimationStyle.FLOATING_CLOUD -> {
            val dy by transition.animateFloat(
                initialValue = -3.5f,
                targetValue = 3.5f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2200, delayMillis = phaseOffset, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "floatY"
            )
            graphicsLayer {
                translationY = dy.dp.toPx()
            }
        }

        WidgetAnimationStyle.JELLY_WOBBLE -> {
            val tilt by transition.animateFloat(
                initialValue = -0.9f,
                targetValue = 0.9f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1700, delayMillis = phaseOffset, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "jellyTilt"
            )
            graphicsLayer {
                rotationZ = tilt
            }
        }

        WidgetAnimationStyle.SPARKLE_PULSE -> {
            val sparklePhase by transition.animateFloat(
                initialValue = 0f,
                targetValue = (2f * PI).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(3200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "sparklePhase"
            )
            val sparkleColor = MaterialTheme.colorScheme.tertiary
            drawWithContent {
                drawContent()
                val r = 3.dp.toPx()
                val alpha1 = (0.35f + 0.45f * ((sin(sparklePhase) + 1f) / 2f)).coerceIn(0f, 1f)
                val alpha2 = (0.35f + 0.45f * ((cos(sparklePhase) + 1f) / 2f)).coerceIn(0f, 1f)
                drawCircle(
                    color = sparkleColor.copy(alpha = alpha1),
                    radius = r,
                    center = Offset(size.width - 18.dp.toPx(), 16.dp.toPx())
                )
                drawCircle(
                    color = sparkleColor.copy(alpha = alpha2),
                    radius = r * 0.75f,
                    center = Offset(size.width - 30.dp.toPx(), 26.dp.toPx())
                )
            }
        }

        WidgetAnimationStyle.CALM_MINIMAL -> this
    }
}

fun Modifier.kidBounceTap(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "tapBounce"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

@Composable
fun AnimatedSkinBackdrop(
    skin: AppSkin,
    animationStyle: WidgetAnimationStyle,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "backdropGlow")
    val drift by if (animationStyle == WidgetAnimationStyle.CALM_MINIMAL) {
        mutableStateOfStatic(0f)
    } else {
        transition.animateFloat(
            initialValue = -18f,
            targetValue = 18f,
            animationSpec = infiniteRepeatable(
                animation = tween(5500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "backdropDrift"
        )
    }

    val primary = Color(skin.primaryHex)
    val secondary = Color(skin.secondaryHex)
    val tertiary = Color(skin.tertiaryHex)

    Box(
        modifier = modifier.drawBehind {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.15f + drift, size.height * 0.08f),
                    radius = size.minDimension * 0.55f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = 0.13f), Color.Transparent),
                    center = Offset(size.width * 0.88f - drift, size.height * 0.25f),
                    radius = size.minDimension * 0.5f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tertiary.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.92f + drift),
                    radius = size.minDimension * 0.48f
                )
            )
        }
    )
}

@Composable
private fun mutableStateOfStatic(value: Float): androidx.compose.runtime.State<Float> {
    return remember { androidx.compose.runtime.mutableFloatStateOf(value) }
}

@Composable
fun KidBrandLogo(
    uploadedLogoPath: String?,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val logoBitmap = remember(uploadedLogoPath) {
        CustomMediaStorage.decodeFileBitmap(uploadedLogoPath)
    }
    if (logoBitmap != null) {
        Image(
            bitmap = logoBitmap.asImageBitmap(),
            contentDescription = "Custom family logo",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
                .border(
                    1.5.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    RoundedCornerShape(12.dp)
                )
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_art),
            contentDescription = "KidShield logo",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(12.dp)
                )
        )
    }
}

@Composable
fun KidAvatarBadge(
    config: KidCustomizationConfig,
    size: Dp = 76.dp,
    showAccessory: Boolean = true,
    showEmoticonBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val uploadedBitmap = remember(config.uploadedAvatarPath) {
        CustomMediaStorage.decodeFileBitmap(config.uploadedAvatarPath)
    }
    val transition = rememberInfiniteTransition(label = "avatarOrbit")
    val rotation by if (config.animationStyle == WidgetAnimationStyle.CALM_MINIMAL) {
        mutableStateOfStatic(0f)
    } else {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(6000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "avatarRingRotation"
        )
    }

    val baseBg = Color(config.avatarBgHex)
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Outer animated frame ring
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (config.avatarFrameStyle == AvatarFrameStyle.RAINBOW_PRISM ||
                        config.avatarFrameStyle == AvatarFrameStyle.GALAXY_DOTS
                    ) {
                        rotationZ = rotation
                    }
                }
        ) {
            val stroke = 4.dp.toPx()
            val colors = when (config.avatarFrameStyle) {
                AvatarFrameStyle.RAINBOW_PRISM -> listOf(
                    Color(0xFFEC4899),
                    Color(0xFFF59E0B),
                    Color(0xFF10B981),
                    Color(0xFF3B82F6),
                    Color(0xFFEC4899)
                )
                AvatarFrameStyle.GALAXY_DOTS -> listOf(
                    primaryColor,
                    secondaryColor,
                    tertiaryColor,
                    primaryColor
                )
                AvatarFrameStyle.SHIELD_CREST -> listOf(primaryColor, secondaryColor, primaryColor)
                AvatarFrameStyle.GLOW_RING -> listOf(baseBg, secondaryColor, baseBg)
            }
            drawCircle(
                brush = Brush.sweepGradient(colors),
                radius = (this.size.minDimension - stroke) / 2f,
                style = Stroke(width = stroke)
            )
            if (config.avatarFrameStyle == AvatarFrameStyle.GALAXY_DOTS) {
                drawCircle(
                    color = tertiaryColor,
                    radius = 4.dp.toPx(),
                    center = Offset(this.size.width / 2f, stroke / 2f)
                )
            }
        }

        // Inner Avatar content
        val innerSize = size - 12.dp
        if (config.useUploadedAvatar && uploadedBitmap != null) {
            Image(
                bitmap = uploadedBitmap.asImageBitmap(),
                contentDescription = "Uploaded child avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(innerSize)
                    .clip(CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(innerSize)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                baseBg.copy(alpha = 0.25f),
                                baseBg.copy(alpha = 0.85f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = config.avatarCharacter.emoji,
                    fontSize = (size.value * 0.42f).sp
                )
            }
        }

        // Accessory badge at top-right
        if (showAccessory && config.avatarAccessory != AvatarAccessory.NONE) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size((size.value * 0.34f).coerceAtLeast(22f).dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = config.avatarAccessory.badgeEmoji,
                        fontSize = (size.value * 0.19f).coerceAtLeast(12f).sp
                    )
                }
            }
        }

        // Active Emoticon badge at bottom-right
        if (showEmoticonBadge && config.activeEmoticon.isNotBlank()) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size.value * 0.34f).coerceAtLeast(22f).dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = config.activeEmoticon,
                        fontSize = (size.value * 0.19f).coerceAtLeast(12f).sp
                    )
                }
            }
        }
    }
}

@Composable
fun EmoticonBurstOverlay(
    emoticon: String,
    burstId: Int,
    modifier: Modifier = Modifier
) {
    if (burstId <= 0) return

    val progress = remember(burstId) { Animatable(0f) }
    LaunchedEffect(burstId) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
        )
    }

    if (progress.value < 0.99f) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            val particleCount = 8
            for (i in 0 until particleCount) {
                val angle = (i.toFloat() / particleCount) * 2f * PI.toFloat()
                val dist = 95f * progress.value
                val x = cos(angle) * dist
                val y = sin(angle) * dist - (60f * progress.value)
                val alpha = (1f - progress.value).coerceIn(0f, 1f)
                val scale = 0.7f + 0.6f * (1f - progress.value)
                Text(
                    text = emoticon,
                    fontSize = 22.sp,
                    modifier = Modifier
                        .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                        .graphicsLayer {
                            this.alpha = alpha
                            scaleX = scale
                            scaleY = scale
                        }
                )
            }
        }
    }
}
