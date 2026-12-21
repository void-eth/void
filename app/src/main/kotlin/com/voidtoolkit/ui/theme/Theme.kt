package com.voidtoolkit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.voidtoolkit.R

// AMOLED black with cool accents
object VoidColors {
    val Background = Color(0xFF000000)
    val BackgroundTop = Color(0xFF060608)
    val BackgroundBottom = Color(0xFF000000)
    val Accent = Color(0xFF7C8CFF)
    val AccentSoft = Color(0xFFB7C0FF)
    val OnSurface = Color(0xFFECEEF7)
    val OnSurfaceMuted = Color(0xFF9AA0B5)
    val GlassTint = Color(0x14FFFFFF)
    val ScopeOn = Color(0xFF5CE2A6)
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
    primary = VoidColors.Accent,
    onPrimary = Color(0xFF0B0B0F),
    background = VoidColors.Background,
    onBackground = VoidColors.OnSurface,
    surface = VoidColors.Background,
    onSurface = VoidColors.OnSurface,
)

@Composable
fun VoidTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        typography = VoidTypography,
        content = content,
    )
}
