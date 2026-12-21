package id.farfajr.core.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
