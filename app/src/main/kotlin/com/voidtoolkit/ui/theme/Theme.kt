package com.voidtoolkit.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Void palette — deep space background with cool neon accents. */
object VoidColors {
    val Background = Color(0xFF0B0B0F)
    val BackgroundTop = Color(0xFF161327)
    val BackgroundBottom = Color(0xFF070A14)
    val Accent = Color(0xFF7C8CFF)
    val AccentSoft = Color(0xFFB7C0FF)
    val OnSurface = Color(0xFFECEEF7)
    val OnSurfaceMuted = Color(0xFF9AA0B5)
    val GlassTint = Color(0x14FFFFFF)
    val ScopeOn = Color(0xFF5CE2A6)
}

private val DarkScheme = darkColorScheme(
    primary = VoidColors.Accent,
    onPrimary = Color(0xFF0B0B0F),
    background = VoidColors.Background,
    onBackground = VoidColors.OnSurface,
    surface = VoidColors.Background,
    onSurface = VoidColors.OnSurface,
)

private val LightScheme = lightColorScheme(
    primary = VoidColors.Accent,
)

@Composable
fun VoidTheme(
    useDark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (useDark) DarkScheme else DarkScheme, // Void is always dark for now.
        typography = Typography(),
        content = content,
    )
}
