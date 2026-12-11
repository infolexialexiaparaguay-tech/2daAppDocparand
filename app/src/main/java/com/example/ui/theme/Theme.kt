package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = Navy900,
    onPrimary = WarmPaper,
    primaryContainer = GoldTintBg,
    onPrimaryContainer = InkCharcoal,
    secondary = GoldDeep,
    onSecondary = WarmPaper,
    secondaryContainer = GoldTintBg,
    onSecondaryContainer = Color(0xFF1A1408),
    tertiary = GoldPrimary,
    onTertiary = Color(0xFF1A1408),
    tertiaryContainer = GoldLight,
    onTertiaryContainer = Color(0xFF1A1408),
    background = CreamBg,
    onBackground = InkCharcoal,
    surface = WarmPaper,
    onSurface = InkCharcoal,
    surfaceVariant = CreamSoft,
    onSurfaceVariant = MutedSlate,
    outline = ParchmentLine,
    outlineVariant = Color(0xFFECE6D8),
    error = ErrorCrimson,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = Color(0xFF1A1408),
    primaryContainer = Navy800,
    onPrimaryContainer = GoldLight,
    secondary = GoldLight,
    onSecondary = Color(0xFF1A1408),
    secondaryContainer = Navy700,
    onSecondaryContainer = DarkOnSurface,
    tertiary = GoldPrimary,
    onTertiary = Color(0xFF1A1408),
    tertiaryContainer = Color(0xFF282012),
    onTertiaryContainer = GoldLight,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1A2D4A),
    error = Color(0xFFE06B5E),
    onError = DarkBackground
)

val LexIaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun LexIaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LexIaTypography,
        shapes = LexIaShapes,
        content = content
    )
}
