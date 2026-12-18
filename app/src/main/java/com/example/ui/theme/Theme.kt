package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TorStreamDarkColorScheme = darkColorScheme(
    primary = CyanPulse,
    onPrimary = CyanDeep,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanOnContainer,
    secondary = VioletStream,
    onSecondary = VioletDeep,
    secondaryContainer = VioletContainer,
    onSecondaryContainer = VioletOnContainer,
    tertiary = AmberSignal,
    onTertiary = Color(0xFF2B1900),
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberOnContainer,
    error = CoralAlert,
    onError = Color(0xFF3A000D),
    errorContainer = CoralContainer,
    onErrorContainer = CoralOnContainer,
    background = ObsidianBg,
    onBackground = InkLight,
    surface = ObsidianSurface,
    onSurface = InkLight,
    surfaceVariant = ObsidianSurfaceMid,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurfaceMid,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSoft
)

private val TorStreamLightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = TealOnContainerLight,
    secondary = VioletPrimaryLight,
    onSecondary = Color.White,
    secondaryContainer = VioletContainerLight,
    onSecondaryContainer = VioletOnContainerLight,
    tertiary = AmberPrimaryLight,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = AmberOnContainerLight,
    error = Color(0xFFC62843),
    onError = Color.White,
    errorContainer = Color(0xFFFFDADE),
    onErrorContainer = Color(0xFF410010),
    background = DaylightBg,
    onBackground = InkDark,
    surface = DaylightSurface,
    onSurface = InkDark,
    surfaceVariant = DaylightSurfaceMid,
    onSurfaceVariant = InkDarkMuted,
    surfaceContainerLowest = DaylightBg,
    surfaceContainerLow = DaylightSurfaceLow,
    surfaceContainer = DaylightSurfaceMid,
    surfaceContainerHigh = DaylightSurfaceHigh,
    surfaceContainerHighest = Color(0xFFD2DDF0),
    outline = DaylightOutline,
    outlineVariant = DaylightOutlineSoft
)

@Composable
fun TorStreamTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TorStreamDarkColorScheme else TorStreamLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TorStreamTypography,
        shapes = TorStreamShapes,
        content = content
    )
}
