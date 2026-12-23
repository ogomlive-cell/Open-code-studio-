package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private val OpenCodeDarkColorScheme = darkColorScheme(
    primary = CyberEmerald,
    onPrimary = OnCyberEmerald,
    primaryContainer = CyberEmeraldContainer,
    onPrimaryContainer = CyberEmerald,
    secondary = StudioGold,
    onSecondary = OnStudioGold,
    secondaryContainer = StudioGoldContainer,
    onSecondaryContainer = StudioGold,
    tertiary = CyanStream,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianDeep,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianCard,
    surfaceContainerHighest = ObsidianElevated,
    outline = ObsidianBorderBright,
    outlineVariant = ObsidianBorder,
    error = CoralError,
    onError = ObsidianVoid,
    errorContainer = CoralErrorContainer,
    onErrorContainer = CoralError
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun OpenCodeStudioTheme(
    highMotionEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalHighMotion provides highMotionEnabled) {
        MaterialTheme(
            colorScheme = OpenCodeDarkColorScheme,
            typography = StudioTypography,
            shapes = StudioShapes,
            content = content
        )
    }
}
