// Starter token Compose untuk far-fajr — "Monochrome Dawn".
// File referensi; belum terhubung ke project Gradle sampai Fase 0 scaffold.
// Sumber nilai: design-system/tokens/far-fajr.tokens.json

package id.farfajr.core.designsystem.tokens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Palet brand & accent. */
object FarFajrBrandColors {
    val Accent = Color(0xFFB9D849)
    val AccentPressed = Color(0xFFA6C43A)
    val AccentSoftLight = Color(0xFFEDF6C9)
    val AccentSoftDark = Color(0xFF202817)
    val OnAccent = Color(0xFF111111)
    val AccentTextLight = Color(0xFF4F6400)
}

/** Warna semantik untuk tema terang. */
data class FarFajrLightColors(
    val surfaceCanvas: Color = Color(0xFFF7F8F4),
    val surfaceDefault: Color = Color(0xFFFFFFFF),
    val surfaceElevated: Color = Color(0xFFFFFFFF),
    val surfaceInset: Color = Color(0xFFEEF0E8),
    val textPrimary: Color = Color(0xFF111310),
    val textSecondary: Color = Color(0xFF5E6258),
    val textTertiary: Color = Color(0xFF6B7163),
    val borderSubtle: Color = Color(0xFFE3E6DB),
    val borderStrong: Color = Color(0xFFCFD4C4),
    val error: Color = Color(0xFFB83A32),
    val warning: Color = Color(0xFF8A5600),
    val success: Color = Color(0xFF4F6400),
)

/** Warna semantik untuk tema gelap. */
data class FarFajrDarkColors(
    val surfaceCanvas: Color = Color(0xFF0B0D0A),
    val surfaceDefault: Color = Color(0xFF12140F),
    val surfaceElevated: Color = Color(0xFF191C15),
    val surfaceInset: Color = Color(0xFF0F120D),
    val textPrimary: Color = Color(0xFFF4F6EE),
    val textSecondary: Color = Color(0xFFA7ADA0),
    val textTertiary: Color = Color(0xFF8B9284),
    val borderSubtle: Color = Color(0xFF282C24),
    val borderStrong: Color = Color(0xFF3A4034),
    val error: Color = Color(0xFFFF8A80),
    val warning: Color = Color(0xFFFFC46B),
    val success: Color = Color(0xFFB9D849),
)

object FarFajrSpacing {
    val None: Dp = 0.dp
    val Xs: Dp = 4.dp
    val Sm: Dp = 8.dp
    val Md: Dp = 12.dp
    val Lg: Dp = 16.dp
    val Xl: Dp = 20.dp
    val Xxl: Dp = 24.dp
    val Huge: Dp = 32.dp
    val Giant: Dp = 48.dp
    val ScreenMargin: Dp = 20.dp
    val TouchTargetMin: Dp = 48.dp
}

object FarFajrRadius {
    val Xs: Dp = 8.dp
    val Sm: Dp = 12.dp
    val Md: Dp = 16.dp
    val Lg: Dp = 20.dp
    val Xl: Dp = 28.dp
    val Pill: Dp = 999.dp
}

object FarFajrSizes {
    val ButtonHeight: Dp = 52.dp
    val ButtonPaddingHorizontal: Dp = 20.dp
    val IconSize: Dp = 24.dp
    val CardPadding: Dp = 20.dp
    val ChipHeight: Dp = 36.dp
    val InputHeight: Dp = 56.dp
    val BottomNavHeight: Dp = 76.dp
    val SheetHandleWidth: Dp = 36.dp
    val SheetHandleHeight: Dp = 4.dp
    val BorderSubtle: Dp = 1.dp
    val BorderFocus: Dp = 2.dp
}

object FarFajrMotion {
    const val InstantMs: Int = 80
    const val FastMs: Int = 160
    const val BaseMs: Int = 220
    const val MediumMs: Int = 300
    const val SlowMs: Int = 420
    const val HeroMs: Int = 520
    const val StaggerMs: Int = 40

    const val PressScale: Float = 0.97f
    const val SpringInteractiveDamping: Float = 0.85f
    const val SpringInteractiveStiffness: Float = 500f
    const val SpringLargeDamping: Float = 0.90f
    const val SpringLargeStiffness: Float = 380f

    // cubic-bezier(0.2, 0.0, 0.0, 1.0)
    val EasingStandard: List<Float> = listOf(0.2f, 0.0f, 0.0f, 1.0f)

    // cubic-bezier(0.05, 0.7, 0.1, 1.0)
    val EasingEmphasized: List<Float> = listOf(0.05f, 0.7f, 0.1f, 1.0f)
}

object FarFajrFonts {
    const val Latin = "Plus Jakarta Sans"
    const val ArabicReading = "Amiri"
    const val ArabicUi = "Noto Naskh Arabic"
}
