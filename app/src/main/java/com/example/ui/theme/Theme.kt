package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val RelicColorScheme = darkColorScheme(
    primary = TempleGold,
    onPrimary = ObsidianBg,
    primaryContainer = JadeDark,
    onPrimaryContainer = TempleGoldBright,
    secondary = JadeEmerald,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianCard,
    onSecondaryContainer = SandstoneText,
    tertiary = TorchAmber,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = SandstoneText,
    surface = ObsidianSurface,
    onSurface = SandstoneText,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = MutedStoneText,
    outline = StoneBorder,
    error = CrimsonDanger,
    onError = SandstoneText
)

@Composable
fun RelicSprintTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RelicColorScheme,
        typography = RelicTypography,
        content = content
    )
}
