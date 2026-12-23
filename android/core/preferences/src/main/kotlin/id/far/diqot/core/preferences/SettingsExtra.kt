package id.far.diqot.core.preferences

/** Mode tema aplikasi. */
enum class ThemeMode(val label: String, val description: String) {
    System("Ikuti sistem", "Terang atau gelap mengikuti pengaturan ponsel."),
    Light("Terang", "Selalu memakai tema terang."),
    Dark("Gelap", "Selalu memakai tema gelap."),
}

enum class HeroStyle(val label: String) {
    Compact("Ringkas"),
    Full("Penuh"),
}

enum class GaugeStyle(val label: String) {
    Half("Setengah lingkaran"),
    Full("Lingkaran penuh"),
}

enum class HeroBackdropStyle(val label: String) {
    Gradient("Gradien jade"),
    Solid("Warna polos"),
}

enum class ShortcutCardStyle(val label: String) {
    Glass("Kaca"),
    Plain("Polos"),
}

enum class ShortcutTheme(val label: String) {
    Jade("Jade"),
    Neutral("Netral"),
    Night("Malam"),
}

enum class TabLabelMode(val label: String) {
    All("Semua"),
    ActiveOnly("Tab aktif"),
    None("Tanpa nama"),
}

enum class CardSize(val label: String) {
    Small("Kecil"),
    Medium("Sedang"),
    Large("Besar"),
}

enum class InsertPosition(val label: String) {
    End("Di akhir"),
    Top("Di atas"),
}

enum class PerformanceMode(val label: String) {
    Auto("Otomatis"),
    Low("Hemat"),
    Balanced("Seimbang"),
    Max("Maksimal"),
    Custom("Kustom"),
}

enum class RenderQuality(val label: String) {
    Normal("Normal"),
    Low("Hemat"),
}

/** Efek visual/taktil yang bisa dimatikan lewat mode Hemat/Seimbang atau Kustom. */
enum class EffectKey(val label: String) {
    Blur("Kaca buram"),
    Lens("Lensa kaca"),
    Chromatic("Distorsi kromatik"),
    Highlight("Kilau interaktif"),
    Tab("Animasi tab aktif"),
    Marquee("Marquee lokasi"),
    Haptic("Getaran halus"),
    Preload("Muat Beranda lebih awal"),
}

data class EffectFlags(
    val blur: Boolean = true,
    val lens: Boolean = true,
    val chromatic: Boolean = true,
    val highlight: Boolean = true,
    val tab: Boolean = true,
    val marquee: Boolean = true,
    val haptic: Boolean = true,
    val preload: Boolean = true,
) {
    fun isEnabled(key: EffectKey): Boolean = when (key) {
        EffectKey.Blur -> blur
        EffectKey.Lens -> lens
        EffectKey.Chromatic -> chromatic
        EffectKey.Highlight -> highlight
        EffectKey.Tab -> tab
        EffectKey.Marquee -> marquee
        EffectKey.Haptic -> haptic
        EffectKey.Preload -> preload
    }

    fun with(key: EffectKey, enabled: Boolean): EffectFlags = when (key) {
        EffectKey.Blur -> copy(blur = enabled)
        EffectKey.Lens -> copy(lens = enabled)
        EffectKey.Chromatic -> copy(chromatic = enabled)
        EffectKey.Highlight -> copy(highlight = enabled)
        EffectKey.Tab -> copy(tab = enabled)
        EffectKey.Marquee -> copy(marquee = enabled)
        EffectKey.Haptic -> copy(haptic = enabled)
        EffectKey.Preload -> copy(preload = enabled)
    }

    fun activeCount(): Int = EffectKey.entries.count { isEnabled(it) }
}

data class PerformanceSettings(
    val mode: PerformanceMode = PerformanceMode.Auto,
    val renderQuality: RenderQuality = RenderQuality.Normal,
    val customEffects: EffectFlags = EffectFlags(),
    val lastBenchmarkFps: Int = 0,
    val lastBenchmarkSummary: String = "",
    val lastBenchmarkAtMs: Long = 0L,
)

/** Kemampuan perangkat kira-kira untuk mode performa Otomatis. */
enum class DeviceTier { Low, Mid, High }

fun detectDeviceTier(memoryClassMb: Int, isLowRamDevice: Boolean): DeviceTier = when {
    isLowRamDevice || memoryClassMb <= 128 -> DeviceTier.Low
    memoryClassMb >= 256 -> DeviceTier.High
    else -> DeviceTier.Mid
}

data class EffectivePerformance(
    val mode: PerformanceMode,
    val resolved: PerformanceMode,
    val effects: EffectFlags,
    val renderQuality: RenderQuality,
) {
    val activeCount: Int = effects.activeCount() + if (renderQuality != RenderQuality.Low) 1 else 0
    val maxCount: Int = EffectKey.entries.size + 1
}

private val LowEffects = EffectFlags(
    blur = false,
    lens = false,
    chromatic = false,
    highlight = false,
    tab = true,
    marquee = false,
    haptic = true,
    preload = false,
)

private val BalancedEffects = EffectFlags(
    blur = true,
    lens = false,
    chromatic = false,
    highlight = true,
    tab = true,
    marquee = true,
    haptic = true,
    preload = false,
)

private val MaxEffects = EffectFlags()

fun PerformanceSettings.effective(tier: DeviceTier): EffectivePerformance {
    val resolved = when (mode) {
        PerformanceMode.Auto -> when (tier) {
            DeviceTier.Low -> PerformanceMode.Low
            DeviceTier.Mid -> PerformanceMode.Balanced
            DeviceTier.High -> PerformanceMode.Max
        }
        else -> mode
    }
    return when (resolved) {
        PerformanceMode.Low -> EffectivePerformance(mode, resolved, LowEffects, RenderQuality.Low)
        PerformanceMode.Balanced -> EffectivePerformance(mode, resolved, BalancedEffects, RenderQuality.Normal)
        PerformanceMode.Max -> EffectivePerformance(mode, resolved, MaxEffects, RenderQuality.Normal)
        PerformanceMode.Custom -> EffectivePerformance(mode, resolved, customEffects, renderQuality)
        PerformanceMode.Auto -> EffectivePerformance(mode, PerformanceMode.Max, MaxEffects, RenderQuality.Normal)
    }
}

/** Pilih mode preset; saat berpindah ke Kustom, salin dulu efek efektif saat ini sebagai titik awal. */
fun PerformanceSettings.selectMode(tier: DeviceTier, selected: PerformanceMode): PerformanceSettings = when {
    selected != PerformanceMode.Custom -> copy(mode = selected)
    mode != PerformanceMode.Custom -> {
        val current = effective(tier)
        copy(mode = PerformanceMode.Custom, customEffects = current.effects, renderQuality = current.renderQuality)
    }
    else -> this
}

/** Ubah satu efek; otomatis masuk mode Kustom dengan efek efektif saat ini sebagai dasar. */
fun PerformanceSettings.withEffect(tier: DeviceTier, key: EffectKey, enabled: Boolean): PerformanceSettings {
    val current = effective(tier)
    val base = if (mode == PerformanceMode.Custom) customEffects else current.effects
    return copy(
        mode = PerformanceMode.Custom,
        customEffects = base.with(key, enabled),
        renderQuality = if (mode == PerformanceMode.Custom) renderQuality else current.renderQuality,
    )
}

fun PerformanceSettings.withRenderQuality(value: RenderQuality): PerformanceSettings =
    copy(mode = PerformanceMode.Custom, renderQuality = value)

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val heroStyle: HeroStyle = HeroStyle.Full,
    val gaugeStyle: GaugeStyle = GaugeStyle.Half,
    val swipeDays: Boolean = true,
    val heroBackdrop: HeroBackdropStyle = HeroBackdropStyle.Gradient,
    val keepScreenOn: Boolean = false,
    val markNextPrayer: Boolean = true,
    val shortcutCardStyle: ShortcutCardStyle = ShortcutCardStyle.Glass,
    val shortcutTheme: ShortcutTheme = ShortcutTheme.Jade,
    val tabLabelMode: TabLabelMode = TabLabelMode.All,
    val resumeLastTab: Boolean = false,
    val showImsakDhuha: Boolean = true,
    val cardSize: CardSize = CardSize.Medium,
    val lastTabOrdinal: Int = 0,
)

data class GeneralSettings(
    val dateFollowsPhoneZone: Boolean = true,
    val preAdhanReminder: Boolean = false,
    val preAdhanMinutes: Int = 10,
    val insertPosition: InsertPosition = InsertPosition.End,
) {
    companion object {
        val PRE_ADHAN_MINUTE_OPTIONS = listOf(5, 10, 15, 20)
    }
}

data class DataSettings(
    val saveReadingHistory: Boolean = true,
)
