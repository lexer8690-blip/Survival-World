package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SurvivalColorScheme = darkColorScheme(
    primary = CrimsonBeacon,
    onPrimary = ParchmentText,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = CrimsonGlow,
    secondary = LanternAmber,
    onSecondary = ObsidianBg,
    secondaryContainer = LanternContainer,
    onSecondaryContainer = LanternAmber,
    tertiary = SurvivorMoss,
    onTertiary = ObsidianBg,
    tertiaryContainer = MossContainer,
    onTertiaryContainer = SurvivorMoss,
    background = ObsidianBg,
    onBackground = ParchmentText,
    surface = SlateSurface,
    onSurface = ParchmentText,
    surfaceVariant = SteelVariant,
    onSurfaceVariant = MutedText,
    surfaceContainerHigh = AshSurfaceHigh,
    outline = SteelBorder,
    outlineVariant = SteelVariant,
    error = CrimsonGlow,
    onError = ObsidianBg
)

val SurvivalShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun SurvivalWorldTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SurvivalColorScheme,
        typography = AppTypography,
        shapes = SurvivalShapes,
        content = content
    )
}
