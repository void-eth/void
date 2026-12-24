package io.github.void_eth.voidtoolkit.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import io.github.void_eth.voidtoolkit.R
import io.github.void_eth.voidtoolkit.data.ThemeMode

@Immutable
data class VoidPalette(
    val background: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val rowTint: Color,
    val chromeTint: Color,
    val panelTint: Color,
    val itemTint: Color,
    val selectedTint: Color,
    val divider: Color,
    val scopeOn: Color,
    val statusOn: Color,
    val statusOff: Color,
)

private val DarkPalette = VoidPalette(
    background = Color.Black,
    textPrimary = Color.White,
    textSecondary = Color(0x99EBEBF5),
    rowTint = Color(0x10FFFFFF),
    chromeTint = Color(0x66050A10),
    panelTint = Color(0x4D06101A),
    itemTint = Color(0x52070D14),
    selectedTint = Color(0x665E7EC9),
    divider = Color(0x24FFFFFF),
    scopeOn = Color(0xFF30D158),
    statusOn = Color(0xFF30D158),
    statusOff = Color(0xFFFF453A),
)

private val LightPalette = VoidPalette(
    background = Color(0xFFF2F2F7),
    textPrimary = Color.Black,
    textSecondary = Color(0x993C3C43),
    rowTint = Color(0x70FFFFFF),
    chromeTint = Color(0xB8FFFFFF),
    panelTint = Color(0xD6FFFFFF),
    itemTint = Color(0xA8FFFFFF),
    selectedTint = Color(0x667C9CFF),
    divider = Color(0x1F111318),
    scopeOn = Color(0xFF34C759),
    statusOn = Color(0xFF34C759),
    statusOff = Color(0xFFFF3B30),
)

private val LocalVoidPalette = staticCompositionLocalOf { DarkPalette }

object VoidThemePalette {
    val current: VoidPalette
        @Composable get() = LocalVoidPalette.current
}

@OptIn(ExperimentalTextApi::class)
val InterFontFamily = FontFamily(
    Font(
        resId = R.font.inter_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.inter_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.inter_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = R.font.inter_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
)

private fun TextStyle.withInter(): TextStyle = copy(
    fontFamily = InterFontFamily,
    letterSpacing = 0.sp,
)

private val baseTypography = Typography()
private val VoidTypography = Typography(
    displayLarge = baseTypography.displayLarge.withInter(),
    displayMedium = baseTypography.displayMedium.withInter(),
    displaySmall = baseTypography.displaySmall.withInter(),
    headlineLarge = baseTypography.headlineLarge.withInter(),
    headlineMedium = baseTypography.headlineMedium.withInter(),
    headlineSmall = baseTypography.headlineSmall.withInter(),
    titleLarge = baseTypography.titleLarge.withInter(),
    titleMedium = baseTypography.titleMedium.withInter(),
    titleSmall = baseTypography.titleSmall.withInter(),
    bodyLarge = baseTypography.bodyLarge.withInter(),
    bodyMedium = baseTypography.bodyMedium.withInter(),
    bodySmall = baseTypography.bodySmall.withInter(),
    labelLarge = baseTypography.labelLarge.withInter(),
    labelMedium = baseTypography.labelMedium.withInter(),
    labelSmall = baseTypography.labelSmall.withInter(),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color.Black,
    background = Color.Black,
    onBackground = DarkPalette.textPrimary,
    surface = Color.Black,
    onSurface = DarkPalette.textPrimary,
    onSurfaceVariant = DarkPalette.textSecondary,
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF007AFF),
    onPrimary = Color.White,
    background = LightPalette.background,
    onBackground = LightPalette.textPrimary,
    surface = Color.White,
    onSurface = LightPalette.textPrimary,
    onSurfaceVariant = LightPalette.textSecondary,
)

@Composable
fun VoidTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = if (isDark) DarkPalette else LightPalette

    // Status and navigation bar icons follow the app theme, not the system.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalVoidPalette provides palette) {
        MaterialTheme(
            colorScheme = if (isDark) DarkScheme else LightScheme,
            typography = VoidTypography,
            content = content,
        )
    }
}
