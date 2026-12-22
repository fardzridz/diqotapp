package id.farfajr.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Token warna hasil sampling & ekstraksi Auvalys 5.0.5 (`rea-avalys/`):
 * kanvas #F2F3F8, kartu #FFFFFF, muted #E7E8EC, track #DADBDB, tile ikon #6F757C,
 * switch ON #34C759 / OFF #E4E4E4, teks #15181B / #464C52 / #6F757C.
 * Aksen lime far-fajr dipertahankan hanya untuk momen kunci (hero & progress).
 */
object FarFajrPalette {
    val Accent = Color(0xFFB9D849)
    val AccentPressed = Color(0xFFA6C43A)
    val AccentSoftLight = Color(0xFFEAF4C7)
    val AccentSoftDark = Color(0xFF232B16)
    val OnAccent = Color(0xFF15181B)
    val AccentTextLight = Color(0xFF4F6400)
    /** Dasar bayangan/scrim; alpha diatur pemakai sesuai konteks terang/gelap. */
    val Shadow = Color(0xFF000000)
    val Ink = Color(0xFF15181B)
    val OnInk = Color(0xFFFFFFFF)
    val LightCanvas = Color(0xFFF2F3F8)
    val DarkCanvas = Color(0xFF0B0D0C)
    val LightCard = Color(0xFFFFFFFF)
    val LightMuted = Color(0xFFE7E8EC)
    val LightTrack = Color(0xFFDADBDB)
    val LightTextSecondary = Color(0xFF464C52)
    val LightTextTertiary = Color(0xFF666C74)
    val IconTileLight = Color(0xFF6F757C)
    val IconTileDark = Color(0xFF3A4047)
    val SwitchOn = Color(0xFF34C759)
    val SwitchOffLight = Color(0xFFE4E4E4)
    val SwitchOffDark = Color(0xFF3A3F45)
    /** Track LiquidToggle/LiquidSlider: #787878 20% (terang) / #787880 36% (gelap), dari AndroidLiquidGlass. */
    val LiquidTrackLight = Color(0x33787878)
    val LiquidTrackDark = Color(0x5C787880)
    /** Dasar kaca pane/kontrol (BottomNav, SearchCircleButton, LensGlass) sebelum diberi alpha. */
    val GlassTintLight = Color(0xFFFAFAFA)
    val GlassTintDark = Color(0xFF121212)
    /** Sheen/rim putih kaca. */
    val GlassHighlight = Color(0xFFFFFFFF)

    // --- Hero Beranda (redesign referensi hijau): gradien jade, aksen lime-kuning, siluet masjid ---
    val HeroTopLight = Color(0xFF2F846D)
    val HeroMidLight = Color(0xFF378C75)
    val HeroBottomLight = Color(0xFF246B57)
    val HeroTopDark = Color(0xFF1B382E)
    val HeroMidDark = Color(0xFF214438)
    val HeroBottomDark = Color(0xFF163027)
    val HeroAccent = Color(0xFFC4D945)
    val HeroAccentEnd = Color(0xFFD9EB63)
    val HeroGaugeTrack = Color(0xFF264A32)
    val HeroBadgeSurface = Color(0xFFE5E7EB)
    val HeroBadgeText = Color(0xFF6B7280)
    val HeroSilhouetteLight = Color(0x4D1B4A39)
    val HeroSilhouetteDark = Color(0x66000000)

    // --- Halaman Performa (kartu hero pastel + grafik batang efek) ---
    val PerfHeroStartLight = Color(0xFFFDF3E3)
    val PerfHeroEndLight = Color(0xFFF7DCE5)
    val PerfHeroStartDark = Color(0xFF33271F)
    val PerfHeroEndDark = Color(0xFF3C2330)
    val PerfBarStart = Color(0xFFF5A623)
    val PerfBarEnd = Color(0xFFF26A8D)
}

data class FarFajrColors(
    val accent: Color,
    val accentPressed: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val accentText: Color,
    /** Warna tombol utama (pill): gelap di tema terang, terang di tema gelap. */
    val primary: Color,
    val onPrimary: Color,
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    /** Latar kontrol tonal: search pill, tombol tonal, field, kartu grup, tag netral. */
    val surfaceMuted: Color,
    /** Latar track segmented, radio belum terpilih, divider halus. */
    val surfaceInset: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val error: Color,
    val onError: Color,
    val warning: Color,
    val success: Color,
    val switchTrackOff: Color,
    val switchOn: Color,
    val switchThumb: Color,
    /** Dasar bayangan kartu/backdrop & scrim (pakai `.copy(alpha = ...)`). */
    val shadow: Color,
    /** Track kaca LiquidToggle & LiquidSlider (Kyant0/AndroidLiquidGlass). */
    val liquidTrack: Color,
    /** Permukaan kaca pane (LensGlass), alpha 0.42. */
    val glassPane: Color,
    /** Permukaan tombol kaca bottom nav & Cari, alpha 0.40. */
    val glassControl: Color,
    /** Sorotan tab aktif di bottom bar (ink 8% terang / putih 12% gelap). */
    val glassControlSelected: Color,
    /** Sheen & rim putih kaca. */
    val glassHighlight: Color,
    /** Hero Beranda: gradien hijau jade, teks putih, aksen lime-kuning, track ring & siluet masjid. */
    val heroTop: Color,
    val heroMid: Color,
    val heroBottom: Color,
    val onHero: Color,
    val heroMuted: Color,
    val heroAccent: Color,
    val heroAccentEnd: Color,
    val heroRingTrack: Color,
    val heroPill: Color,
    val heroBadgeSurface: Color,
    val heroBadgeText: Color,
    val heroSilhouette: Color,
    val perfHeroStart: Color,
    val perfHeroEnd: Color,
    val perfBarStart: Color,
    val perfBarEnd: Color,
    val iconTileContainer: Color,
    val iconTileTint: Color,
    val isDark: Boolean,
)

val LightFarFajrColors = FarFajrColors(
    accent = FarFajrPalette.Accent,
    accentPressed = FarFajrPalette.AccentPressed,
    accentSoft = FarFajrPalette.AccentSoftLight,
    onAccent = FarFajrPalette.OnAccent,
    accentText = FarFajrPalette.AccentTextLight,
    primary = FarFajrPalette.Ink,
    onPrimary = FarFajrPalette.OnInk,
    canvas = FarFajrPalette.LightCanvas,
    surface = FarFajrPalette.LightCard,
    surfaceElevated = FarFajrPalette.LightCard,
    surfaceMuted = FarFajrPalette.LightMuted,
    surfaceInset = FarFajrPalette.LightTrack,
    textPrimary = FarFajrPalette.Ink,
    textSecondary = FarFajrPalette.LightTextSecondary,
    textTertiary = FarFajrPalette.LightTextTertiary,
    error = Color(0xFFB83A32),
    onError = Color(0xFFFFFFFF),
    warning = Color(0xFF8A5600),
    success = Color(0xFF4F6400),
    switchTrackOff = FarFajrPalette.SwitchOffLight,
    switchOn = FarFajrPalette.SwitchOn,
    switchThumb = Color(0xFFFFFFFF),
    shadow = FarFajrPalette.Shadow,
    liquidTrack = FarFajrPalette.LiquidTrackLight,
    glassPane = FarFajrPalette.GlassTintLight.copy(alpha = 0.42f),
    glassControl = FarFajrPalette.GlassTintLight.copy(alpha = 0.40f),
    glassControlSelected = FarFajrPalette.Ink.copy(alpha = 0.08f),
    glassHighlight = FarFajrPalette.GlassHighlight,
    heroTop = FarFajrPalette.HeroTopLight,
    heroMid = FarFajrPalette.HeroMidLight,
    heroBottom = FarFajrPalette.HeroBottomLight,
    onHero = Color(0xFFFFFFFF),
    heroMuted = Color(0xCCFFFFFF),
    heroAccent = FarFajrPalette.HeroAccent,
    heroAccentEnd = FarFajrPalette.HeroAccentEnd,
    heroRingTrack = FarFajrPalette.HeroGaugeTrack,
    heroPill = Color(0x2EFFFFFF),
    heroBadgeSurface = FarFajrPalette.HeroBadgeSurface,
    heroBadgeText = FarFajrPalette.HeroBadgeText,
    heroSilhouette = FarFajrPalette.HeroSilhouetteLight,
    perfHeroStart = FarFajrPalette.PerfHeroStartLight,
    perfHeroEnd = FarFajrPalette.PerfHeroEndLight,
    perfBarStart = FarFajrPalette.PerfBarStart,
    perfBarEnd = FarFajrPalette.PerfBarEnd,
    iconTileContainer = FarFajrPalette.IconTileLight,
    iconTileTint = Color(0xFFFFFFFF),
    isDark = false,
)

val DarkFarFajrColors = FarFajrColors(
    accent = FarFajrPalette.Accent,
    accentPressed = FarFajrPalette.AccentPressed,
    accentSoft = FarFajrPalette.AccentSoftDark,
    onAccent = FarFajrPalette.OnAccent,
    accentText = FarFajrPalette.Accent,
    primary = Color(0xFFF4F6EE),
    onPrimary = Color(0xFF15181B),
    canvas = FarFajrPalette.DarkCanvas,
    surface = Color(0xFF15181A),
    surfaceElevated = Color(0xFF1B1F22),
    surfaceMuted = Color(0xFF23272D),
    surfaceInset = Color(0xFF2E3238),
    textPrimary = Color(0xFFF4F6EE),
    textSecondary = Color(0xFFB4BAC4),
    textTertiary = Color(0xFF8E959F),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF15181B),
    warning = Color(0xFFFFC46B),
    success = FarFajrPalette.Accent,
    switchTrackOff = FarFajrPalette.SwitchOffDark,
    switchOn = FarFajrPalette.SwitchOn,
    switchThumb = Color(0xFFFFFFFF),
    shadow = FarFajrPalette.Shadow,
    liquidTrack = FarFajrPalette.LiquidTrackDark,
    glassPane = FarFajrPalette.GlassTintDark.copy(alpha = 0.42f),
    glassControl = FarFajrPalette.GlassTintDark.copy(alpha = 0.40f),
    glassControlSelected = FarFajrPalette.GlassHighlight.copy(alpha = 0.12f),
    glassHighlight = FarFajrPalette.GlassHighlight,
    heroTop = FarFajrPalette.HeroTopDark,
    heroMid = FarFajrPalette.HeroMidDark,
    heroBottom = FarFajrPalette.HeroBottomDark,
    onHero = Color(0xFFF3F8F5),
    heroMuted = Color(0xCCF3F8F5),
    heroAccent = FarFajrPalette.HeroAccent,
    heroAccentEnd = FarFajrPalette.HeroAccentEnd,
    heroRingTrack = FarFajrPalette.HeroGaugeTrack,
    heroPill = Color(0x24FFFFFF),
    heroBadgeSurface = FarFajrPalette.HeroBadgeSurface,
    heroBadgeText = FarFajrPalette.HeroBadgeText,
    heroSilhouette = FarFajrPalette.HeroSilhouetteDark,
    perfHeroStart = FarFajrPalette.PerfHeroStartDark,
    perfHeroEnd = FarFajrPalette.PerfHeroEndDark,
    perfBarStart = FarFajrPalette.PerfBarStart,
    perfBarEnd = FarFajrPalette.PerfBarEnd,
    iconTileContainer = FarFajrPalette.IconTileDark,
    iconTileTint = Color(0xFFFFFFFF),
    isDark = true,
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
    /** Margin layar Auvalys: 16 dp (42 px pada 1080p / 2.625x). */
    val ScreenMargin: Dp = 16.dp
    /** Padding dalam kartu Auvalys: 16 dp. */
    val CardPadding: Dp = 16.dp
    val TouchTargetMin: Dp = 48.dp
    /** Ruang bawah konten tab agar tidak tertutup bottom nav glass 64 dp + margin. */
    val BottomNavSpace: Dp = 116.dp
}

object FarFajrRadius {
    val Xs: Dp = 8.dp
    val Sm: Dp = 10.dp
    val Md: Dp = 12.dp
    val Lg: Dp = 16.dp
    val Xl: Dp = 20.dp
    /** Radius kartu Auvalys terukur ~11 dp (28 px) -> 12 dp. */
    val Card: Dp = 12.dp
    val Sheet: Dp = 28.dp
    val Dialog: Dp = 28.dp
    val Pill: Dp = 999.dp
}

/** Skala resmi ukuran icon tile & icon circle (dipakai bersama `FarFajrIconTile`/`FarFajrIconCircle`). */
object FarFajrIconTileSize {
    val Small: Dp = 32.dp
    val Medium: Dp = 40.dp
    val Large: Dp = 48.dp
    val Hero: Dp = 60.dp

    fun iconSize(tile: Dp): Dp = when {
        tile >= Hero -> 28.dp
        tile >= Large -> 24.dp
        tile >= Medium -> 20.dp
        else -> 18.dp
    }

    fun corner(tile: Dp): Dp = when {
        tile >= Hero -> FarFajrRadius.Lg
        tile >= Large -> FarFajrRadius.Card
        else -> FarFajrRadius.Xs
    }
}

object FarFajrElevation {
    val Small: Dp = 1.dp
    val Card: Dp = 2.dp
    val Glass: Dp = 10.dp
    val Dialog: Dp = 20.dp
}

object FarFajrMotion {
    const val InstantMs = 80
    const val FastMs = 160
    const val BaseMs = 220
    const val MediumMs = 300
    const val SlowMs = 420
    const val HeroMs = 520
    const val PressScale = 0.97f
    const val SpringInteractiveDamping = 0.85f
    const val SpringInteractiveStiffness = 500f
    const val SpringLargeDamping = 0.82f
    const val SpringLargeStiffness = 380f
}
