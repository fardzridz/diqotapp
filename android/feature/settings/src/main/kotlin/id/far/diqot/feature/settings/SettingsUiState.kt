package id.far.diqot.feature.settings

import id.far.diqot.core.preferences.PerformanceMode

internal fun performanceModeDescription(mode: PerformanceMode): String = when (mode) {
    PerformanceMode.Auto -> "Disetel otomatis sesuai kemampuan ponsel."
    PerformanceMode.Low -> "Paling ringan: tanpa kaca buram, lensa, dan distorsi."
    PerformanceMode.Balanced -> "Kaca buram dan kilau aktif tanpa lensa kromatik."
    PerformanceMode.Max -> "Semua efek aktif."
    PerformanceMode.Custom -> "Atur setiap efek satu per satu."
}
