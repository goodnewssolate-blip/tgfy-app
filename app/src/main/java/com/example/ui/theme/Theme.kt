package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val TgfyLightColorScheme = lightColorScheme(
    primary = TgfyRed,
    onPrimary = Color.White,
    primaryContainer = TgfyGoldSoft,
    onPrimaryContainer = TgfyRedDeep,
    secondary = TgfyGoldRich,
    onSecondary = Color.White,
    secondaryContainer = TgfyRoseSoft,
    onSecondaryContainer = TgfyRedDeep,
    tertiary = TgfyAmberBlend,
    onTertiary = Color.White,
    tertiaryContainer = SagePineContainer,
    onTertiaryContainer = Color(0xFF3B1A00),
    background = CrispBackground,
    onBackground = InkCharcoal,
    surface = PureWhiteSurface,
    onSurface = InkCharcoal,
    surfaceVariant = SoftMintSurface,
    onSurfaceVariant = InkMuted,
    outline = CrispGreenOutline,
    error = CrimsonError,
    onError = Color.White
)

private val TgfyDarkColorScheme = darkColorScheme(
    primary = TgfyGoldBright,
    onPrimary = Color(0xFF2B1300),
    primaryContainer = Color(0xFF5A1616),
    onPrimaryContainer = Color(0xFFFFF5DF),
    secondary = TgfyRedBright,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3D1919),
    onSecondaryContainer = TgfyGoldBright,
    tertiary = TgfyAmberBlend,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF42220B),
    onTertiaryContainer = Color(0xFFFFE6C2),
    background = DeepForestBackground,
    onBackground = CrispIvoryText,
    surface = DeepForestSurface,
    onSurface = CrispIvoryText,
    surfaceVariant = DeepForestSurfaceVariant,
    onSurfaceVariant = CrispIvoryMuted,
    outline = DeepForestOutline,
    error = CrimsonErrorDark,
    onError = Color(0xFF601410)
)

private val TgfyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TgfyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> TgfyDarkColorScheme
        else -> TgfyLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TgfyTypography,
        shapes = TgfyShapes,
        content = content
    )
}
