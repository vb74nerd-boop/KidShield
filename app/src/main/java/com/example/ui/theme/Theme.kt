package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.model.AppSkin

private fun buildLightScheme(skin: AppSkin): ColorScheme {
    val primary = Color(skin.primaryHex)
    val secondary = Color(skin.secondaryHex)
    val tertiary = Color(skin.tertiaryHex)
    val bg = Color(skin.lightBgHex)
    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = lerp(primary, Color.White, 0.82f),
        onPrimaryContainer = lerp(primary, Color.Black, 0.25f),
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = lerp(secondary, Color.White, 0.82f),
        onSecondaryContainer = lerp(secondary, Color.Black, 0.25f),
        tertiary = tertiary,
        onTertiary = Color.White,
        tertiaryContainer = lerp(tertiary, Color.White, 0.82f),
        onTertiaryContainer = lerp(tertiary, Color.Black, 0.35f),
        error = AlertCoral,
        onError = Color.White,
        errorContainer = AlertCoralLight,
        onErrorContainer = Color(0xFF7F1D1D),
        background = bg,
        onBackground = TextDark,
        surface = SurfaceWhite,
        onSurface = TextDark,
        surfaceVariant = lerp(bg, primary, 0.08f),
        onSurfaceVariant = TextMutedLight,
        outline = lerp(bg, primary, 0.22f),
        outlineVariant = lerp(bg, primary, 0.12f)
    )
}

private fun buildDarkScheme(skin: AppSkin): ColorScheme {
    val primaryBase = Color(skin.primaryHex)
    val secondaryBase = Color(skin.secondaryHex)
    val tertiaryBase = Color(skin.tertiaryHex)
    val bg = Color(skin.darkBgHex)
    val primaryBright = lerp(primaryBase, Color.White, 0.45f)
    val secondaryBright = lerp(secondaryBase, Color.White, 0.42f)
    val tertiaryBright = lerp(tertiaryBase, Color.White, 0.42f)
    return darkColorScheme(
        primary = primaryBright,
        onPrimary = lerp(primaryBase, Color.Black, 0.65f),
        primaryContainer = lerp(primaryBase, bg, 0.55f),
        onPrimaryContainer = lerp(primaryBase, Color.White, 0.84f),
        secondary = secondaryBright,
        onSecondary = lerp(secondaryBase, Color.Black, 0.65f),
        secondaryContainer = lerp(secondaryBase, bg, 0.55f),
        onSecondaryContainer = lerp(secondaryBase, Color.White, 0.84f),
        tertiary = tertiaryBright,
        onTertiary = lerp(tertiaryBase, Color.Black, 0.65f),
        tertiaryContainer = lerp(tertiaryBase, bg, 0.55f),
        onTertiaryContainer = lerp(tertiaryBase, Color.White, 0.84f),
        error = AlertCoralBright,
        onError = Color(0xFF450A0A),
        errorContainer = AlertCoralDarkContainer,
        onErrorContainer = AlertCoralLight,
        background = bg,
        onBackground = TextLight,
        surface = lerp(bg, Color.White, 0.06f),
        onSurface = TextLight,
        surfaceVariant = lerp(bg, Color.White, 0.12f),
        onSurfaceVariant = TextMutedDark,
        outline = lerp(bg, Color.White, 0.24f),
        outlineVariant = lerp(bg, Color.White, 0.14f)
    )
}

val KidShieldShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KidShieldTheme(
    skin: AppSkin = AppSkin.CLASSIC_SHIELD,
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> buildDarkScheme(skin)
        else -> buildLightScheme(skin)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KidShieldTypography,
        shapes = KidShieldShapes,
        content = content
    )
}
