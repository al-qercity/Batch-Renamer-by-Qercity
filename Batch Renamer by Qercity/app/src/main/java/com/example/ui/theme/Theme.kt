package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SurfacePalette(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceInset: Color,
    val ink: Color,
    val inkMuted: Color,
    val yellow: Color,
    val yellowPressed: Color,
    val yellowSoft: Color,
    val onYellow: Color,
    val shadowDark: Color,
    val shadowLight: Color,
    val borderHighlight: Color,
    val borderSubtle: Color,
    val translucentTop: Color,
    val translucentBottom: Color,
    val errorInk: Color,
    val errorBg: Color,
    val successInk: Color,
    val successBg: Color,
    val heart: Color
)

private val LightSurfacePalette = SurfacePalette(
    isDark = false,
    canvas = LightCanvas,
    surface = LightSurface,
    surfaceElevated = LightSurfaceElevated,
    surfaceInset = LightSurfaceInset,
    ink = LightInk,
    inkMuted = LightInkMuted,
    yellow = AccentYellow,
    yellowPressed = AccentYellowPressed,
    yellowSoft = AccentYellowSoft,
    onYellow = LightInk,
    shadowDark = LightShadowDark,
    shadowLight = LightShadowLight,
    borderHighlight = LightBorderHighlight,
    borderSubtle = LightBorderSubtle,
    translucentTop = LightTranslucentTop,
    translucentBottom = LightTranslucentBottom,
    errorInk = ErrorRedLight,
    errorBg = ErrorBgLight,
    successInk = SuccessGreenLight,
    successBg = SuccessBgLight,
    heart = HeartAccent
)

private val DarkSurfacePalette = SurfacePalette(
    isDark = true,
    canvas = DarkCanvas,
    surface = DarkSurface,
    surfaceElevated = DarkSurfaceElevated,
    surfaceInset = DarkSurfaceInset,
    ink = DarkInk,
    inkMuted = DarkInkMuted,
    yellow = AccentYellow,
    yellowPressed = AccentYellowPressed,
    yellowSoft = AccentYellowTintDark,
    onYellow = LightInk,
    shadowDark = DarkShadowDark,
    shadowLight = DarkShadowLight,
    borderHighlight = DarkBorderHighlight,
    borderSubtle = DarkBorderSubtle,
    translucentTop = DarkTranslucentTop,
    translucentBottom = DarkTranslucentBottom,
    errorInk = ErrorRedDark,
    errorBg = ErrorBgDark,
    successInk = SuccessGreenDark,
    successBg = SuccessBgDark,
    heart = HeartAccent
)

private val AppLightColorScheme = lightColorScheme(
    primary = AccentYellow,
    onPrimary = LightInk,
    primaryContainer = AccentYellowSoft,
    onPrimaryContainer = LightInk,
    secondary = LightInk,
    onSecondary = LightSurface,
    secondaryContainer = LightSurfaceInset,
    onSecondaryContainer = LightInk,
    tertiary = AccentYellowPressed,
    onTertiary = LightInk,
    background = LightCanvas,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceInset,
    onSurfaceVariant = LightInkMuted,
    outline = LightBorderSubtle,
    error = ErrorRedLight,
    onError = LightSurface,
    errorContainer = ErrorBgLight,
    onErrorContainer = ErrorRedLight
)

private val AppDarkColorScheme = darkColorScheme(
    primary = AccentYellow,
    onPrimary = LightInk,
    primaryContainer = AccentYellowTintDark,
    onPrimaryContainer = DarkInk,
    secondary = DarkInk,
    onSecondary = DarkCanvas,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = DarkInk,
    tertiary = AccentYellowPressed,
    onTertiary = LightInk,
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkBorderSubtle,
    error = ErrorRedDark,
    onError = DarkCanvas,
    errorContainer = ErrorBgDark,
    onErrorContainer = ErrorRedDark
)

val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

val LocalSurfacePalette = staticCompositionLocalOf { LightSurfacePalette }

object AppTheme {
    val palette: SurfacePalette
        @Composable get() = LocalSurfacePalette.current
}

@Composable
fun BatchRenamerTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkSurfacePalette else LightSurfacePalette
    val colorScheme = if (darkTheme) AppDarkColorScheme else AppLightColorScheme

    CompositionLocalProvider(LocalSurfacePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
