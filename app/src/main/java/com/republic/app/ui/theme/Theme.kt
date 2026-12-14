package com.republic.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkScheme = darkColorScheme(
    primary = Lime,
    onPrimary = Color(0xFF0A0C07),
    primaryContainer = LimeVeil,
    onPrimaryContainer = Lime,
    secondary = LimeDark,
    onSecondary = Color(0xFF0A0C07),
    tertiary = SleepBlue,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkRaised,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainer = DarkSurfaceLow,
    surfaceContainerHigh = DarkRaised,
    outline = DarkStroke,
    outlineVariant = DarkStroke,
    error = HeartRed,
    onError = Color(0xFF0A0C07),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF3E5C00),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDF4B8),
    onPrimaryContainer = Color(0xFF14170F),
    secondary = Color(0xFF4E6B14),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFF2F5BD6),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightCardStatic,
    onSurface = LightTextPrimary,
    surfaceVariant = LightRaised,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainer = Color(0xFFF0F3E8),
    surfaceContainerHigh = LightRaised,
    outline = LightStroke,
    outlineVariant = LightStroke,
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
)

@Composable
fun RepublicTheme(themeMode: String = "DARK", content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        "LIGHT" -> false
        "SYSTEM" -> systemDark
        else -> true
    }
    val scheme = if (dark) DarkScheme else LightScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }
        }
    }
    MaterialTheme(colorScheme = scheme, typography = RepublicTypography, content = content)
}
