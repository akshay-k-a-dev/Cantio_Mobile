package com.appplayer.music.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Bottom inset padding supplied by MainActivity so scrollable screens glide
 * cleanly underneath the floating Liquid Glass MiniPlayer & Navigation Dock.
 */
val LocalBottomDockPadding = compositionLocalOf<Dp> { 16.dp }

private val DawnFmColorScheme = darkColorScheme(
    primary = SilverGray,
    onPrimary = AbyssOnSilver,
    primaryContainer = DeepAbyss,
    onPrimaryContainer = MistInkPrimary,

    secondary = PaleMist,
    onSecondary = AbyssOnSilver,
    secondaryContainer = AbyssSurfaceHigh,
    onSecondaryContainer = PaleMist,

    tertiary = MutedCyan,
    onTertiary = AbyssOnSilver,
    tertiaryContainer = AbyssSurfaceContainer,
    onTertiaryContainer = PaleMist,

    background = AbyssNight,
    onBackground = MistInkPrimary,

    surface = AbyssSurface,
    onSurface = MistInkPrimary,

    surfaceVariant = AbyssSurfaceContainer,
    onSurfaceVariant = PaleMist,

    surfaceContainerLowest = AbyssNight,
    surfaceContainerLow = AbyssSurface,
    surfaceContainer = AbyssSurfaceContainer,
    surfaceContainerHigh = AbyssSurfaceHigh,
    surfaceContainerHighest = AbyssSurfaceHighest,

    surfaceTint = SteelBlue,

    error = StatusMutedCoral,
    onError = AbyssOnSilver,
    errorContainer = StatusErrorSurface,
    onErrorContainer = MistInkPrimary,

    outline = MutedCyan.copy(alpha = 0.45f),
    outlineVariant = AbyssSurfaceHigh
)

val DawnFmShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AppPlayerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DawnFmColorScheme,
        typography = AppTypography,
        shapes = DawnFmShapes,
        content = content
    )
}
