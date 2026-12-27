package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorFromGoldDark = androidx.compose.ui.graphics.Color(0xFF1F1604)
private val ColorElevatedHighest = androidx.compose.ui.graphics.Color(0xFF223348)

private val GapmanDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmerald,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldBright,
    secondary = ChampagneGold,
    onSecondary = ColorFromGoldDark,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = ChampagneGold,
    tertiary = SkyInfo,
    onTertiary = ObsidianBg,
    tertiaryContainer = SkyContainer,
    onTertiaryContainer = SkyInfo,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = ColorElevatedHighest,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorderSubtle,
    error = CoralNegative,
    onError = ObsidianBg,
    errorContainer = CoralContainer,
    onErrorContainer = CoralNegative
)

val GapmanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GapmanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GapmanDarkColorScheme,
        typography = GapmanTypography,
        shapes = GapmanShapes,
        content = content
    )
}
