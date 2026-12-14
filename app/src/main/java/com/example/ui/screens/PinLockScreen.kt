package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.PinPromptPurpose
import kotlin.math.roundToInt

private enum class PinStep {
    ENTER_CURRENT,
    CREATE_NEW,
    CONFIRM_NEW
}

@Composable
fun PinLockScreen(
    purpose: PinPromptPurpose,
    errorMessage: String?,
    cooldownSeconds: Int,
    onDismiss: () -> Unit,
    onSetupComplete: (String) -> Unit,
    onVerifySubmit: (pin: String, newPinForChange: String?) -> Unit
) {
    BackHandler { onDismiss() }

    val haptics = LocalHapticFeedback.current
    var currentStep by remember(purpose) {
        mutableStateOf(
            when (purpose) {
                PinPromptPurpose.SETUP_NEW -> PinStep.CREATE_NEW
                PinPromptPurpose.CHANGE_EXISTING,
                PinPromptPurpose.UNLOCK_SESSION,
                PinPromptPurpose.DISABLE_PIN,
                PinPromptPurpose.NONE -> PinStep.ENTER_CURRENT
            }
        )
    }

    var enteredPin by remember { mutableStateOf("") }
    var firstCreatedPin by remember { mutableStateOf("") }
    var verifiedCurrentPin by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val shakeOffset = remember { Animatable(0f) }

    val displayedError = errorMessage ?: localError
    LaunchedEffect(displayedError) {
        if (!displayedError.isNullOrBlank()) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            enteredPin = ""
            for (delta in listOf(-18f, 18f, -12f, 12f, -6f, 0f)) {
                shakeOffset.animateTo(delta, animationSpec = tween(45))
            }
        }
    }

    fun handleCompletedPin(pin: String) {
        when (purpose) {
            PinPromptPurpose.SETUP_NEW -> {
                if (currentStep == PinStep.CREATE_NEW) {
                    firstCreatedPin = pin
                    enteredPin = ""
                    localError = null
                    currentStep = PinStep.CONFIRM_NEW
                } else if (currentStep == PinStep.CONFIRM_NEW) {
                    if (pin == firstCreatedPin) {
                        onSetupComplete(pin)
                    } else {
                        localError = "PINs did not match. Try again."
                        firstCreatedPin = ""
                        currentStep = PinStep.CREATE_NEW
                    }
                }
            }

            PinPromptPurpose.CHANGE_EXISTING -> {
                when (currentStep) {
                    PinStep.ENTER_CURRENT -> {
                        verifiedCurrentPin = pin
                        enteredPin = ""
                        localError = null
                        currentStep = PinStep.CREATE_NEW
                    }
                    PinStep.CREATE_NEW -> {
                        firstCreatedPin = pin
                        enteredPin = ""
                        localError = null
                        currentStep = PinStep.CONFIRM_NEW
                    }
                    PinStep.CONFIRM_NEW -> {
                        if (pin == firstCreatedPin) {
                            onVerifySubmit(verifiedCurrentPin, pin)
                        } else {
                            localError = "New PINs did not match. Try again."
                            firstCreatedPin = ""
                            currentStep = PinStep.CREATE_NEW
                        }
                    }
                }
            }

            PinPromptPurpose.UNLOCK_SESSION,
            PinPromptPurpose.DISABLE_PIN -> {
                onVerifySubmit(pin, null)
            }

            PinPromptPurpose.NONE -> Unit
        }
    }

    fun onDigitPressed(digit: String) {
        if (cooldownSeconds > 0 || enteredPin.length >= 4) return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        localError = null
        val updated = enteredPin + digit
        enteredPin = updated
        if (updated.length == 4) {
            handleCompletedPin(updated)
        }
    }

    val title = when (purpose) {
        PinPromptPurpose.SETUP_NEW -> when (currentStep) {
            PinStep.CREATE_NEW -> "Create Parent PIN"
            PinStep.CONFIRM_NEW -> "Confirm Parent PIN"
            PinStep.ENTER_CURRENT -> "Create Parent PIN"
        }
        PinPromptPurpose.CHANGE_EXISTING -> when (currentStep) {
            PinStep.ENTER_CURRENT -> "Verify Current PIN"
            PinStep.CREATE_NEW -> "Enter New Parent PIN"
            PinStep.CONFIRM_NEW -> "Confirm New PIN"
        }
        PinPromptPurpose.DISABLE_PIN -> "Verify PIN to Disable Lock"
        PinPromptPurpose.UNLOCK_SESSION,
        PinPromptPurpose.NONE -> "Parent Verification"
    }

    val subtitle = when (purpose) {
        PinPromptPurpose.SETUP_NEW -> when (currentStep) {
            PinStep.CREATE_NEW -> "Choose a 4-digit PIN to protect restriction settings and app limits."
            PinStep.CONFIRM_NEW -> "Re-enter your 4-digit PIN to confirm."
            PinStep.ENTER_CURRENT -> ""
        }
        PinPromptPurpose.CHANGE_EXISTING -> when (currentStep) {
            PinStep.ENTER_CURRENT -> "Enter your existing 4-digit PIN first."
            PinStep.CREATE_NEW -> "Choose a new 4-digit Parent PIN."
            PinStep.CONFIRM_NEW -> "Re-enter your new PIN to confirm."
        }
        PinPromptPurpose.DISABLE_PIN -> "Enter your Parent PIN to pause PIN protection."
        PinPromptPurpose.UNLOCK_SESSION,
        PinPromptPurpose.NONE -> "Enter your 4-digit Parent PIN to unlock settings and restriction toggles."
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.06f)
                        )
                    )
                )
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .minimumInteractiveComponentSize()
                    .testTag("pin_cancel_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel PIN entry"
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 400.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(22.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_art),
                        contentDescription = "KidShield logo",
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (purpose == PinPromptPurpose.SETUP_NEW) {
                                Icons.Default.Shield
                            } else {
                                Icons.Default.Lock
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }

                // 4 PIN Dots
                Row(
                    modifier = Modifier
                        .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { index ->
                        val filled = index < enteredPin.length
                        val dotColor by animateColorAsState(
                            targetValue = when {
                                !displayedError.isNullOrBlank() -> MaterialTheme.colorScheme.error
                                filled -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            animationSpec = spring(),
                            label = "pinDotColor"
                        )
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .border(
                                    width = if (filled) 0.dp else 1.5.dp,
                                    color = if (filled) dotColor else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                        )
                    }
                }

                Box(
                    modifier = Modifier.height(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        cooldownSeconds > 0 -> Text(
                            text = "Locked for ${cooldownSeconds}s due to failed attempts",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        !displayedError.isNullOrBlank() -> Text(
                            text = displayedError,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // Tactile Numeric Keypad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("CLEAR", "0", "BACK")
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { key ->
                                when (key) {
                                    "CLEAR" -> {
                                        TextButton(
                                            onClick = {
                                                enteredPin = ""
                                                localError = null
                                            },
                                            enabled = enteredPin.isNotEmpty() && cooldownSeconds == 0,
                                            modifier = Modifier
                                                .size(72.dp)
                                                .testTag("pin_clear_button")
                                        ) {
                                            Text(
                                                text = "Clear",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                    "BACK" -> {
                                        Box(
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(CircleShape)
                                                .clickable(enabled = enteredPin.isNotEmpty() && cooldownSeconds == 0) {
                                                    enteredPin = enteredPin.dropLast(1)
                                                    localError = null
                                                }
                                                .testTag("pin_backspace_button"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                contentDescription = "Backspace",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    else -> {
                                        Surface(
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(CircleShape)
                                                .clickable(enabled = cooldownSeconds == 0) {
                                                    onDigitPressed(key)
                                                }
                                                .testTag("pin_key_$key"),
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 2.dp,
                                            shadowElevation = 1.dp
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = key,
                                                    fontSize = 24.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
