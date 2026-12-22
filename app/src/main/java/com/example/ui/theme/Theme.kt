package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

val LocalReducedMotion = compositionLocalOf { false }

private val DeathAnimeColorScheme = darkColorScheme(
    primary = EmberOrange,
    onPrimary = TextOnAccent,
    primaryContainer = EmberOrangeDeep,
    onPrimaryContainer = TextPrimary,
    secondary = EmberOrangeBright,
    onSecondary = TextOnAccent,
    secondaryContainer = CharcoalHighest,
    onSecondaryContainer = TextPrimary,
    tertiary = CoinGold,
    onTertiary = TextOnAccent,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianBase,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianBase,
    surfaceContainer = CharcoalElevated,
    surfaceContainerHigh = CharcoalCard,
    surfaceContainerHighest = CharcoalHighest,
    outline = GlassBorderLight,
    outlineVariant = GlassBorderSubtle,
    error = StatusError,
    onError = TextOnAccent,
)

val DeathAnimeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun DeathAnimeTheme(
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        MaterialTheme(
            colorScheme = DeathAnimeColorScheme,
            typography = DeathAnimeTypography,
            shapes = DeathAnimeShapes,
            content = content,
        )
    }
}
