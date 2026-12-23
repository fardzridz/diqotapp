package id.far.diqot.feature.settings

import id.far.diqot.core.preferences.PerformanceMode

internal fun performanceModeDescription(mode: PerformanceMode): String = when (mode) {
    PerformanceMode.Auto -> "Sesuai kemampuan ponsel."
    PerformanceMode.Low -> "Paling ringan."
    PerformanceMode.Balanced -> "Efek seimbang."
    PerformanceMode.Max -> "Semua efek aktif."
    PerformanceMode.Custom -> "Atur efek satu per satu."
}
