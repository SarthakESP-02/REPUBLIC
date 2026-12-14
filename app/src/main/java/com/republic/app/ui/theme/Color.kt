package com.republic.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

// Brand accents are fixed for both themes.
val Lime = Color(0xFFC3F53C)
val LimeDark = Color(0xFF9BCB22)
val LimeDim = Color(0xFF4C6A12)
val LimeVeil = Color(0x1FC3F53C)

val HeartRed = Color(0xFFFF5A5F)
val HeartRedVeil = Color(0x1FFF5A5F)
val SleepBlue = Color(0xFF5B8CFF)
val SleepDeep = Color(0xFF3C57E0)
val SleepRem = Color(0xFF9B8CFF)
val OxygenBlue = Color(0xFF4FA8FF)
val Amber = Color(0xFFFFB84D)
val Warning = Color(0xFFFFA53D)

// Static neutrals used by the color schemes themselves.
internal val DarkBackground = Color(0xFF070807)
internal val DarkSurfaceLow = Color(0xFF0E100D)
internal val DarkCard = Color(0xFF14170F)
internal val DarkRaised = Color(0xFF1A1E17)
internal val DarkStroke = Color(0xFF2A2F25)
internal val DarkTextPrimary = Color(0xFFF3F5EC)
internal val DarkTextSecondary = Color(0xFF9CA396)

internal val LightBackground = Color(0xFFF5F7EF)
internal val LightCardStatic = Color(0xFFFFFFFF)
internal val LightRaised = Color(0xFFE9EDE0)
internal val LightStroke = Color(0xFFD7DCCC)
internal val LightTextPrimary = Color(0xFF14170F)
internal val LightTextSecondary = Color(0xFF5C6357)

// Theme-aware neutrals. These read the active Material color scheme, so a theme
// switch (dark / light / system) stays readable everywhere.
val TextPrimary: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onBackground

val TextSecondary: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurfaceVariant

val TextTertiary: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)

val SurfaceCard: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surface

val SurfaceRaised: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surfaceVariant

val SurfaceLow: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surfaceContainer

val SurfaceHigh: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surfaceContainerHigh

val Stroke: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.outline

val OnAccent: Color
    @Composable
    @ReadOnlyComposable
    get() = Color(0xFF0A0C07)
