package id.farfajr.core.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrMotion

/**
 * Getaran halus (setara CLOCK_TICK) saat kontrol ditekan/dipilih.
 * Auvalys memakai umpan balik taktil pada kontrol interaktif; di sini dipusatkan.
 */
@Composable
fun rememberHapticTick(): () -> Unit {
    val haptics = LocalHapticFeedback.current
    val enabled = LocalFarFajrEffects.current.haptic
    return remember(haptics, enabled) {
        { if (enabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    }
}

/** Getaran lebih tegas saat item diangkat (long-press drag) atau aksi penting. */
@Composable
fun rememberHapticLongPress(): () -> Unit {
    val haptics = LocalHapticFeedback.current
    val enabled = LocalFarFajrEffects.current.haptic
    return remember(haptics, enabled) {
        { if (enabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
    }
}

/**
 * Efek tekan Auvalys: kontainer mengecil halus (spring cepat) saat ditekan.
 * Dipakai bersama `clickable(interactionSource = ...)` agar gerak dan ripple sinkron.
 */
@Composable
fun Modifier.farFajrPressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = FarFajrMotion.PressScale,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 700f),
        label = "farFajrPressScale",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Navigasi geser halaman/kanan-kiri ala WhatsApp.
 * - Geser ke kiri (jari ke kiri) → [onSwipeLeft] (halaman berikutnya).
 * - Geser ke kanan → [onSwipeRight] (halaman sebelumnya).
 * Hanya aktif setelah melewati touch slop horizontal & ambang [threshold]; gestur milik anak
 * (mis. LazyRow chip, geser jadwal Beranda) yang lebih dulu mengonsumsi drag akan membatalkan
 * gestur ini sehingga tidak bentrok. Memberi getar halus saat berpindah.
 */
@Composable
fun Modifier.farFajrHorizontalSwipe(
    enabled: Boolean = true,
    threshold: Dp = 64.dp,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
): Modifier {
    if (!enabled) return this
    val currentLeft by rememberUpdatedState(onSwipeLeft)
    val currentRight by rememberUpdatedState(onSwipeRight)
    val haptic = rememberHapticTick()
    val currentHaptic by rememberUpdatedState(haptic)
    return pointerInput(threshold) {
        val thresholdPx = threshold.toPx()
        var totalX = 0f
        detectHorizontalDragGestures(
            onDragStart = { totalX = 0f },
            onHorizontalDrag = { _, dragAmount -> totalX += dragAmount },
            onDragEnd = {
                if (totalX <= -thresholdPx) {
                    currentHaptic()
                    currentLeft()
                } else if (totalX >= thresholdPx) {
                    currentHaptic()
                    currentRight()
                }
                totalX = 0f
            },
            onDragCancel = { totalX = 0f },
        )
    }
}
