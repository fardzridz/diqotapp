@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package id.far.diqot.core.designsystem

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Font diqot: Plus Jakarta Sans variable (dibundel dari Google Fonts, SIL OFL 1.1,
 * proyek tokotype) untuk UI Latin, Amiri (OFL 1.1) untuk bacaan Arab.
 */
data class DiqotFonts(
    val latin: FontFamily,
    val arabicReading: FontFamily,
    val arabicUi: FontFamily,
    val arabicScheherazade: FontFamily,
)

private fun latinFont(weight: FontWeight, axis: Int): Font = Font(
    resId = R.font.plus_jakarta_sans_variable,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(axis)),
)

private val PlusJakartaSansFamily = FontFamily(
    latinFont(FontWeight.W400, 400),
    latinFont(FontWeight.W500, 500),
    latinFont(FontWeight.W600, 600),
    latinFont(FontWeight.W700, 700),
    latinFont(FontWeight.W800, 800),
)

private val AmiriReadingFamily = FontFamily(
    Font(R.font.amiri_regular, weight = FontWeight.Normal),
    Font(R.font.amiri_bold, weight = FontWeight.Bold),
)

private val ScheherazadeNewFamily = FontFamily(
    Font(R.font.scheherazade_regular, weight = FontWeight.Normal),
    Font(R.font.scheherazade_bold, weight = FontWeight.Bold),
)

private val DefaultDiqotFonts = DiqotFonts(
    latin = PlusJakartaSansFamily,
    arabicReading = AmiriReadingFamily,
    arabicUi = AmiriReadingFamily,
    arabicScheherazade = ScheherazadeNewFamily,
)

val LocalDiqotColors = staticCompositionLocalOf { LightDiqotColors }
val LocalDiqotFonts = staticCompositionLocalOf { DefaultDiqotFonts }

/**
 * Indikasi tekan kosong: mematikan ripple default Material/Compose di seluruh aplikasi.
 * Umpan balik tekan memakai press-scale, getar, dan InteractiveHighlight Kyant0 pada kaca.
 */
private object DiqotNoIndication : IndicationNodeFactory {
    // Setiap clickable wajib mendapat node baru; node yang sama tidak boleh di-attach dua kali.
    override fun create(interactionSource: InteractionSource): DelegatableNode = DiqotNoIndicationNode()
    override fun hashCode(): Int = 0
    override fun equals(other: Any?): Boolean = other === this
}

private class DiqotNoIndicationNode : Modifier.Node()

object DiqotTheme {
    val colors: DiqotColors
        @Composable
        @ReadOnlyComposable
        get() = LocalDiqotColors.current

    val fonts: DiqotFonts
        @Composable
        @ReadOnlyComposable
        get() = LocalDiqotFonts.current
}

/**
 * Skala tipografi diqot (basis HIG Auvalys, diselaraskan dengan Plus Jakarta Sans):
 * display 34/41, headline 28/34, title 20/25, item 17/22, body 17/22, small 15/20,
 * caption 13/18, button 15/20, chip 13/18, label 11/13.
 */
private fun style(
    size: Int,
    line: Int,
    weight: FontWeight,
    trackingSp: Double,
) = TextStyle(
    fontFamily = PlusJakartaSansFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = trackingSp.sp,
)

private val DiqotTypography = Typography(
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
    bodySmall = style(13, 18, FontWeight.W500, -0.12),
    labelLarge = style(15, 20, FontWeight.W600, -0.23),
    labelMedium = style(13, 18, FontWeight.W600, -0.08),
    labelSmall = style(11, 13, FontWeight.W600, 0.06),
)

@Composable
fun DiqotTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkDiqotColors else LightDiqotColors
    val transparentOutline = Color.Transparent

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            tertiary = palette.primary,
            onTertiary = palette.onPrimary,
            background = palette.canvas,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceMuted,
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
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            tertiary = palette.primary,
            onTertiary = palette.onPrimary,
            background = palette.canvas,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceMuted,
            onSurfaceVariant = palette.textSecondary,
            outline = transparentOutline,
            outlineVariant = transparentOutline,
            error = palette.error,
            onError = palette.onError,
        )
    }

    CompositionLocalProvider(
        LocalDiqotColors provides palette,
        LocalDiqotFonts provides DefaultDiqotFonts,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DiqotTypography,
        ) {
            // MaterialTheme menyediakan LocalIndication = ripple(); timpa DI DALAM MaterialTheme
            // agar semua tombol bebas ripple/bayangan klik Material/Compose.
            CompositionLocalProvider(LocalIndication provides DiqotNoIndication) {
                content()
            }
        }
    }
}
