package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val TahsinDarkColorScheme = darkColorScheme(
    primary = TacticalGold,
    onPrimary = TacticalObsidian,
    primaryContainer = TacticalAmberDeep,
    onPrimaryContainer = TextPrimary,
    secondary = ZoneCyan,
    onSecondary = TacticalObsidian,
    secondaryContainer = TacticalSteel,
    onSecondaryContainer = TextPrimary,
    tertiary = TacticalOrangeHot,
    onTertiary = TextPrimary,
    background = TacticalObsidian,
    onBackground = TextPrimary,
    surface = TacticalSlateDark,
    onSurface = TextPrimary,
    surfaceVariant = TacticalSlateMid,
    onSurfaceVariant = TextSecondary,
    outline = TacticalSteelBorder,
    error = StormRed,
    onError = TextPrimary
)

@Composable
fun TahsinBattleRoyaleTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TahsinDarkColorScheme,
        typography = TahsinTypography,
        content = content
    )
}
