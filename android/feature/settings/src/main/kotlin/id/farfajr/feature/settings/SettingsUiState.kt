package id.farfajr.feature.settings

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * State lokal untuk kontrol tampilan/placeholder di halaman Pengaturan selama
 * layar Pengaturan terbuka. Fitur yang belum punya backend nyata disimpan di sini
 * agar UI terasa hidup dan konsisten saat berpindah subhalaman.
 */
@Stable
internal class PlaceholderSettingsState {
    // Tampilan
    var heroStyle by mutableStateOf("Ringkas")
    var gaugeStyle by mutableStateOf("Setengah lingkaran")
    var swipeDays by mutableStateOf(true)
    var heroBackdrop by mutableStateOf("Gradien jade")
    var keepAwakeHome by mutableStateOf(false)
    var ambientMotion by mutableStateOf("Statis")
    var hapticPress by mutableStateOf(true)
    var markNextPrayer by mutableStateOf(true)
    var shortcutCardStyle by mutableStateOf("Kaca")
    var shortcutTheme by mutableStateOf("Jade")
    var tabNameMode by mutableStateOf("Semua")
    var foldOnScroll by mutableStateOf(true)
    var resumeLastTab by mutableStateOf(false)
    var swipeSchedule by mutableStateOf(false)
    var showImsakDhuha by mutableStateOf(true)
    var gridSize by mutableStateOf("Kecil")
    var iconStyle by mutableStateOf("Halus")
    var liquidMotion by mutableStateOf(true)
    var marqueeMotion by mutableStateOf(true)

    // Umum
    var language by mutableStateOf("Indonesia")
    var hijriFollowsPhone by mutableStateOf(true)
    var preAdhanReminder by mutableStateOf(false)
    var packageUpdateNotify by mutableStateOf(true)
    var insertPosition by mutableStateOf("Di akhir")

    // Performa
    var performanceMode by mutableStateOf("Otomatis")
    var renderQuality by mutableStateOf("Normal")
    val effects = mutableStateMapOf(
        "blur" to true,
        "lens" to true,
        "chromatic" to true,
        "highlight" to true,
        "tab" to true,
        "marquee" to true,
        "haptic" to true,
        "preload" to true,
    )

    // Data
    var downloadAdhanAudio by mutableStateOf(false)
    var saveScheduleCache by mutableStateOf(true)
    var cacheLimitMb by mutableStateOf(2f)
    var imageLimitMb by mutableStateOf(20f)
    var saveReadingHistory by mutableStateOf(true)
    var saveSearchHistory by mutableStateOf(false)
}

internal val PerformanceModes: List<Pair<String, String>> = listOf(
    "Otomatis" to "Sesuai kemampuan ponsel.",
    "Hemat" to "Paling ringan, untuk ponsel dengan RAM kecil.",
    "Seimbang" to "Efek lengkap dengan batas aman.",
    "Maksimal" to "Semua efek aktif.",
    "Kustom" to "Atur setiap pilihan.",
)
