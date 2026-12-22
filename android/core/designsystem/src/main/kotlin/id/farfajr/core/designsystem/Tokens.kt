package id.farfajr.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Token warna far-fajr:
 * - **Jade** sebagai warna utama/brand (tombol utama, state terpilih, aksen ikon).
 * - **Lime** hanya untuk progress & penanda aktif kecil (busur, ring, slider, bar progress).
 * - **Netral** dua tangga terpisah: kotakan (canvas → surface → surfaceMuted → surfaceInset)
 *   dan teks (textPrimary → textSecondary → textTertiary).
 * - **Hero** memakai gradien jade sendiri; **Performi** memakai gradien jade → lime.
 */
object FarFajrPalette {
    // --- Jade (brand / primary) ---
    val JadeLight = Color(0xFF246B57)
    val JadePressedLight = Color(0xFF1F5C4A)
    val JadeContainerLight = Color(0xFFDCEFE8)
    val OnJadeContainerLight = Color(0xFF174B3D)
    val JadeDark = Color(0xFF5DBFA5)
    val JadePressedDark = Color(0xFF4BAE93)
    val JadeContainerDark = Color(0xFF1B3A32)
    val OnJadeContainerDark = Color(0xFFCFEFE5)

    // --- Lime (progress / penanda aktif) ---
    val Accent = Color(0xFFC4D945)
    val OnAccent = Color(0xFF15181B)

    // --- Netral ---
    /** Dasar bayangan/scrim; alpha diatur pemakai sesuai konteks. */
    val Shadow = Color(0xFF000000)
    val Ink = Color(0xFF15181B)
    val OnInk = Color(0xFFFFFFFF)
    val LightCanvas = Color(0xFFF2F3F8)
    val LightCard = Color(0xFFFFFFFF)
    val LightMuted = Color(0xFFE7E8EC)
    val LightInset = Color(0xFFDADBDB)
    val LightDivider = Color(0xFFE7E8EC)
    val LightTextSecondary = Color(0xFF464C52)
    val LightTextTertiary = Color(0xFF5A6169)

    val DarkCanvas = Color(0xFF0B0D0C)
    val DarkSurface = Color(0xFF15181A)
    val DarkElevated = Color(0xFF1B1F22)
    val DarkMuted = Color(0xFF23272D)
    val DarkInset = Color(0xFF2E3238)
    val DarkDivider = Color(0xFF2A2F35)
    val DarkTextPrimary = Color(0xFFF4F6EE)
    val DarkTextSecondary = Color(0xFFB4BAC4)
    val DarkTextTertiary = Color(0xFF99A1AB)

    /** Track LiquidToggle/LiquidSlider: #787878 20% (terang) / #787880 36% (gelap), dari AndroidLiquidGlass. */
    val LiquidTrackLight = Color(0x33787878)
    val LiquidTrackDark = Color(0x5C787880)

    /** Dasar kaca pane/kontrol (BottomNav, SearchCircleButton, LensGlass) sebelum diberi alpha. */
    val GlassTintLight = Color(0xFFFAFAFA)
    val GlassTintDark = Color(0xFF121212)

    /** Sheen/rim putih kaca. */
    val GlassHighlight = Color(0xFFFFFFFF)

    // --- Hero Beranda (gradien jade; semua stop lolos kontras teks putih) ---
    val HeroTopLight = Color(0xFF2B7B66)
    val HeroMidLight = Color(0xFF2A7A64)
    val HeroBottomLight = Color(0xFF236653)
    val HeroTopDark = Color(0xFF1B382E)
    val HeroMidDark = Color(0xFF214438)
    val HeroBottomDark = Color(0xFF163027)
    val HeroGaugeTrack = Color(0xFF264A32)
    val HeroBadgeSurface = Color(0xFFE5E7EB)
    val HeroBadgeText = Color(0xFF4B5563)
    val HeroSilhouetteLight = Color(0x4D1B4A39)
    val HeroSilhouetteDark = Color(0x66000000)

    // --- Halaman Performa (gradien jade lembut + batang jade → lime) ---
    val PerfHeroStartLight = Color(0xFFDDEFE8)
    val PerfHeroEndLight = Color(0xFFF4F9F7)
    val PerfHeroStartDark = Color(0xFF142A25)
    val PerfHeroEndDark = Color(0xFF1B3A32)
    val PerfBarStart = JadeLight
    val PerfBarEnd = Accent

    // --- Kartu pintasan tema Malam (selalu gelap di kedua tema) ---
    val NightStartLight = Color(0xFF15181B)
    val NightStartDark = Color(0xFF1B1F22)
    val NightEndLight = Color(0xFF246B57)
    val NightEndDark = Color(0xFF2A7A64)
    val NightOn = Color(0xFFFFFFFF)
}

data class FarFajrColors(
    /** Warna utama/brand: jade. */
    val primary: Color,
    val onPrimary: Color,
    val primaryPressed: Color,
    /** Latar lembut jade untuk state terpilih/highlight. */
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    /** Lime: hanya progress & penanda aktif kecil. */
    val accent: Color,
    val onAccent: Color,
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    /** Kotak isi: search, field, tombol tonal, chip belum terpilih, tag netral, tile ikon. */
    val surfaceMuted: Color,
    /** Track: segmented, radio off, progress track, kotak disabled. */
    val surfaceInset: Color,
    /** Garis pemisah halus di dalam kartu. */
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val error: Color,
    val onError: Color,
    val warning: Color,
    val success: Color,
    /** Dasar bayangan kartu/backdrop & scrim (pakai `.copy(alpha = ...)`). */
    val shadow: Color,
    /** Track kaca LiquidToggle & LiquidSlider (Kyant0/AndroidLiquidGlass). */
    val liquidTrack: Color,
    /** Permukaan kaca pane (LensGlass), alpha 0.42. */
    val glassPane: Color,
    /** Permukaan tombol kaca (Cari & kontrol), alpha 0.40. */
    val glassControl: Color,
    /** Permukaan pill panjang bottom nav (jade kaca lembut) di belakang 3 tab. */
    val glassNav: Color,
    /** Pill tab aktif di bottom bar (jade lebih pekat dari glassNav). */
    val glassControlSelected: Color,
    /** Sheen & rim putih kaca. */
    val glassHighlight: Color,
    /** Hero Beranda: gradien jade, teks putih, track ring & siluet masjid. */
    val heroTop: Color,
    val heroMid: Color,
    val heroBottom: Color,
    val onHero: Color,
    val heroMuted: Color,
    val heroRingTrack: Color,
    val heroBadgeSurface: Color,
    val heroBadgeText: Color,
    val heroSilhouette: Color,
    val perfHeroStart: Color,
    val perfHeroEnd: Color,
    val perfBarStart: Color,
    val perfBarEnd: Color,
    /** Kartu pintasan tema Malam: selalu gelap di kedua tema. */
    val nightStart: Color,
    val nightEnd: Color,
    val onNight: Color,
    /** Tile ikon jade + ikon putih/onPrimary (semua kotak ikon kecil). */
    val iconTileContainer: Color,
    val iconTileTint: Color,
    val isDark: Boolean,
)

val LightFarFajrColors = FarFajrColors(
    primary = FarFajrPalette.JadeLight,
    onPrimary = FarFajrPalette.OnInk,
    primaryPressed = FarFajrPalette.JadePressedLight,
    primaryContainer = FarFajrPalette.JadeContainerLight,
    onPrimaryContainer = FarFajrPalette.OnJadeContainerLight,
    accent = FarFajrPalette.Accent,
    onAccent = FarFajrPalette.OnAccent,
    canvas = FarFajrPalette.LightCanvas,
    surface = FarFajrPalette.LightCard,
    surfaceElevated = FarFajrPalette.LightCard,
    surfaceMuted = FarFajrPalette.LightMuted,
    surfaceInset = FarFajrPalette.LightInset,
    divider = FarFajrPalette.LightDivider,
    textPrimary = FarFajrPalette.Ink,
    textSecondary = FarFajrPalette.LightTextSecondary,
    textTertiary = FarFajrPalette.LightTextTertiary,
    error = Color(0xFFB83A32),
    onError = Color(0xFFFFFFFF),
    warning = Color(0xFF8A5600),
    success = FarFajrPalette.JadeLight,
    shadow = FarFajrPalette.Shadow,
    liquidTrack = FarFajrPalette.LiquidTrackLight,
    glassPane = FarFajrPalette.GlassTintLight.copy(alpha = 0.42f),
    glassControl = FarFajrPalette.GlassTintLight.copy(alpha = 0.40f),
    glassNav = FarFajrPalette.JadeContainerLight.copy(alpha = 0.64f),
    glassControlSelected = FarFajrPalette.JadeLight.copy(alpha = 0.32f),
    glassHighlight = FarFajrPalette.GlassHighlight,
    heroTop = FarFajrPalette.HeroTopLight,
    heroMid = FarFajrPalette.HeroMidLight,
    heroBottom = FarFajrPalette.HeroBottomLight,
    onHero = Color(0xFFFFFFFF),
    heroMuted = Color(0xEBFFFFFF),
    heroRingTrack = FarFajrPalette.HeroGaugeTrack,
    heroBadgeSurface = FarFajrPalette.HeroBadgeSurface,
    heroBadgeText = FarFajrPalette.HeroBadgeText,
    heroSilhouette = FarFajrPalette.HeroSilhouetteLight,
    perfHeroStart = FarFajrPalette.PerfHeroStartLight,
    perfHeroEnd = FarFajrPalette.PerfHeroEndLight,
    perfBarStart = FarFajrPalette.PerfBarStart,
    perfBarEnd = FarFajrPalette.PerfBarEnd,
    nightStart = FarFajrPalette.NightStartLight,
    nightEnd = FarFajrPalette.NightEndLight,
    onNight = FarFajrPalette.NightOn,
    iconTileContainer = FarFajrPalette.JadeLight,
    iconTileTint = FarFajrPalette.OnInk,
    isDark = false,
)

val DarkFarFajrColors = FarFajrColors(
    primary = FarFajrPalette.JadeDark,
    onPrimary = FarFajrPalette.Ink,
    primaryPressed = FarFajrPalette.JadePressedDark,
    primaryContainer = FarFajrPalette.JadeContainerDark,
    onPrimaryContainer = FarFajrPalette.OnJadeContainerDark,
    accent = FarFajrPalette.Accent,
    onAccent = FarFajrPalette.OnAccent,
    canvas = FarFajrPalette.DarkCanvas,
    surface = FarFajrPalette.DarkSurface,
    surfaceElevated = FarFajrPalette.DarkElevated,
    surfaceMuted = FarFajrPalette.DarkMuted,
    surfaceInset = FarFajrPalette.DarkInset,
    divider = FarFajrPalette.DarkDivider,
    textPrimary = FarFajrPalette.DarkTextPrimary,
    textSecondary = FarFajrPalette.DarkTextSecondary,
    textTertiary = FarFajrPalette.DarkTextTertiary,
    error = Color(0xFFFF8A80),
    onError = FarFajrPalette.Ink,
    warning = Color(0xFFFFC46B),
    success = FarFajrPalette.JadeDark,
    shadow = FarFajrPalette.Shadow,
    liquidTrack = FarFajrPalette.LiquidTrackDark,
    glassPane = FarFajrPalette.GlassTintDark.copy(alpha = 0.42f),
    glassControl = FarFajrPalette.GlassTintDark.copy(alpha = 0.40f),
    glassNav = FarFajrPalette.JadeContainerDark.copy(alpha = 0.72f),
    glassControlSelected = FarFajrPalette.JadeDark.copy(alpha = 0.42f),
    glassHighlight = FarFajrPalette.GlassHighlight,
    heroTop = FarFajrPalette.HeroTopDark,
    heroMid = FarFajrPalette.HeroMidDark,
    heroBottom = FarFajrPalette.HeroBottomDark,
    onHero = Color(0xFFF3F8F5),
    heroMuted = Color(0xEBF3F8F5),
    heroRingTrack = FarFajrPalette.HeroGaugeTrack,
    heroBadgeSurface = FarFajrPalette.HeroBadgeSurface,
    heroBadgeText = FarFajrPalette.HeroBadgeText,
    heroSilhouette = FarFajrPalette.HeroSilhouetteDark,
    perfHeroStart = FarFajrPalette.PerfHeroStartDark,
    perfHeroEnd = FarFajrPalette.PerfHeroEndDark,
    perfBarStart = FarFajrPalette.PerfBarStart,
    perfBarEnd = FarFajrPalette.PerfBarEnd,
    nightStart = FarFajrPalette.NightStartDark,
    nightEnd = FarFajrPalette.NightEndDark,
    onNight = FarFajrPalette.NightOn,
    iconTileContainer = FarFajrPalette.JadeDark,
    iconTileTint = FarFajrPalette.Ink,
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
