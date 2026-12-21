package id.farfajr.core.designsystem.components

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Saklar efek global yang dibaca komponen design system (kaca, animasi tab, getar, marquee).
 * Nilainya dihitung aplikasi dari pengaturan Performa (Otomatis/Hemat/Seimbang/Maksimal/Kustom).
 */
data class FarFajrEffects(
    val blur: Boolean = true,
    val lens: Boolean = true,
    val chromatic: Boolean = true,
    val highlight: Boolean = true,
    val tab: Boolean = true,
    val marquee: Boolean = true,
    val haptic: Boolean = true,
    /** false = kualitas render Hemat: tanpa vibrancy & bayangan kaca tambahan. */
    val rich: Boolean = true,
)

val LocalFarFajrEffects = staticCompositionLocalOf { FarFajrEffects() }

/** Mode label tab bawah: semua, hanya tab aktif, atau tanpa nama. */
enum class FarFajrTabLabelMode { All, ActiveOnly, None }
