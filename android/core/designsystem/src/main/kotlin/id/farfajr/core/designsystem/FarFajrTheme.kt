@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package id.farfajr.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Font far-fajr: Inter variable (dibundel dari aset Inter berlisensi SIL OFL 1.1,
 * sama seperti Auvalys) untuk UI Latin, Amiri (OFL 1.1) untuk bacaan Arab.
 */
data class FarFajrFonts(
    val latin: FontFamily,
    val arabicReading: FontFamily,
    val arabicUi: FontFamily,
    val arabicScheherazade: FontFamily,
)

private fun interFont(weight: FontWeight, axis: Int): Font = Font(
    resId = R.font.inter_variable,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(axis)),
)

private val InterFamily = FontFamily(
    interFont(FontWeight.W400, 400),
    interFont(FontWeight.W500, 500),
    interFont(FontWeight.W600, 600),
    interFont(FontWeight.W700, 700),
    interFont(FontWeight.W800, 800),
)

private val AmiriReadingFamily = FontFamily(
    Font(R.font.amiri_regular, weight = FontWeight.Normal),
    Font(R.font.amiri_bold, weight = FontWeight.Bold),
)

private val ScheherazadeNewFamily = FontFamily(
    Font(R.font.scheherazade_regular, weight = FontWeight.Normal),
    Font(R.font.scheherazade_bold, weight = FontWeight.Bold),
)

private val DefaultFarFajrFonts = FarFajrFonts(
    latin = InterFamily,
    arabicReading = AmiriReadingFamily,
    arabicUi = AmiriReadingFamily,
    arabicScheherazade = ScheherazadeNewFamily,
)

val LocalFarFajrColors = staticCompositionLocalOf { LightFarFajrColors }
val LocalFarFajrFonts = staticCompositionLocalOf { DefaultFarFajrFonts }

object FarFajrTheme {
    val colors: FarFajrColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFarFajrColors.current

    val fonts: FarFajrFonts
        @Composable
        @ReadOnlyComposable
        get() = LocalFarFajrFonts.current
}

/**
 * Skala tipografi HIG Auvalys (`y0b.java`, `rra.h()`):
 * display 34/41, headline 28/34, title 20/25, item 17/22, body 17/22, small 15/20,
 * caption 12/16, button 15/20, chip 13/18, label 11/13.
 */
private fun style(
    size: Int,
    line: Int,
    weight: FontWeight,
    trackingSp: Double,
) = TextStyle(
    fontFamily = InterFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = trackingSp.sp,
)

private val FarFajrTypography = Typography(
    displayLarge = style(34, 41, FontWeight.W800, -0.34),
    displayMedium = style(34, 41, FontWeight.W700, -0.34),
    displaySmall = style(28, 34, FontWeight.W400, -0.28),
    headlineLarge = style(28, 34, FontWeight.W400, -0.28),
    headlineMedium = style(22, 28, FontWeight.W400, -0.26),
    headlineSmall = style(20, 25, FontWeight.W700, -0.45),
    titleLarge = style(20, 25, FontWeight.W700, -0.45),
    titleMedium = style(17, 22, FontWeight.W600, -0.43),
    titleSmall = style(15, 20, FontWeight.W600, -0.23),
    bodyLarge = style(17, 22, FontWeight.W400, -0.43),
    bodyMedium = style(15, 20, FontWeight.W500, -0.23),
    bodySmall = style(12, 16, FontWeight.W500, -0.12),
    labelLarge = style(15, 20, FontWeight.W600, -0.23),
    labelMedium = style(13, 18, FontWeight.W600, -0.08),
    labelSmall = style(11, 13, FontWeight.W600, 0.06),
)

@Composable
fun FarFajrTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkFarFajrColors else LightFarFajrColors
    val transparentOutline = Color.Transparent

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            tertiary = palette.accentText,
            onTertiary = palette.onAccent,
            background = palette.canvas,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceInset,
            onSurfaceVariant = palette.textSecondary,
            outline = transparentOutline,
            outlineVariant = transparentOutline,
            error = palette.error,
            onError = palette.onError,
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            tertiary = palette.accentText,
            onTertiary = palette.onAccent,
            background = palette.canvas,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceInset,
            onSurfaceVariant = palette.textSecondary,
            outline = transparentOutline,
            outlineVariant = transparentOutline,
            error = palette.error,
            onError = palette.onError,
        )
    }

    CompositionLocalProvider(
        LocalFarFajrColors provides palette,
        LocalFarFajrFonts provides DefaultFarFajrFonts,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FarFajrTypography,
            content = content,
        )
    }
}
