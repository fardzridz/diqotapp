package id.farfajr.app

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import kotlin.math.roundToInt

/** Lama transisi overlay; selama ini lapisan tab di bawah overlay diblokir dari sentuhan & aksesibilitas. */
internal const val OVERLAY_TRANSITION_BLOCK_MS = 360L

internal enum class OverlayMotion { Push, Tool }

/** Overlay detail memakai slide push; overlay alat/immersive memakai fade-through scale. */
internal fun overlayMotion(overlay: AppOverlay?): OverlayMotion = when (overlay) {
    AppOverlay.Calendar, AppOverlay.Qibla, AppOverlay.Tasbih, is AppOverlay.Reader -> OverlayMotion.Tool
    else -> OverlayMotion.Push
}

/**
 * Kunci konten overlay untuk AnimatedContent. Sengaja tidak memasukkan ID bacaan/daftar agar
 * perpindahan bacaan di Reader atau perubahan tab internal tidak memicu transisi halaman penuh.
 */
internal fun overlayContentKey(overlay: AppOverlay?): String = when (overlay) {
    null -> "none"
    AppOverlay.Settings -> "settings"
    AppOverlay.Calendar -> "calendar"
    AppOverlay.Qibla -> "qibla"
    AppOverlay.Tasbih -> "tasbih"
    is AppOverlay.KumpulanDetail -> "kumpulan-detail"
    is AppOverlay.KumpulanEditor -> "kumpulan-editor"
    is AppOverlay.SholawatLengkap -> "sholawat-lengkap"
    is AppOverlay.SholawatKindList -> "sholawat-kind"
    AppOverlay.Favorites -> "favorites"
    is AppOverlay.SholawatCustomForm -> "sholawat-custom-form"
    is AppOverlay.NoteEditor -> "note-editor"
    is AppOverlay.Reader -> "reader"
}

private val EmphasizedDecelerate = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

/** Transisi antar tab bawah: cross-slide horizontal tipis + fade mengikuti urutan tab. */
internal fun AnimatedContentTransitionScope<AppTab>.tabScreenTransition(enabled: Boolean): ContentTransform {
    if (!enabled) {
        return (EnterTransition.None togetherWith ExitTransition.None) using SizeTransform(clip = false)
    }
    val forward = targetState.ordinal > initialState.ordinal
    val direction = if (forward) 1 else -1
    val enter = slideInHorizontally(
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        initialOffsetX = { full -> (direction * full * 0.07f).roundToInt() },
    ) + fadeIn(animationSpec = tween(durationMillis = 220, delayMillis = 30))
    val exit = slideOutHorizontally(
        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
        targetOffsetX = { full -> (-direction * full * 0.05f).roundToInt() },
    ) + fadeOut(animationSpec = tween(durationMillis = 150))
    return (enter togetherWith exit).using(SizeTransform(clip = false)).apply {
        targetContentZIndex = 1f
    }
}

/** Transisi lapisan overlay: buka/tutup push memakai slide, alat memakai fade-through scale. */
internal fun AnimatedContentTransitionScope<AppOverlay?>.overlayScreenTransition(
    enabled: Boolean,
): ContentTransform {
    if (!enabled) {
        return (EnterTransition.None togetherWith ExitTransition.None) using SizeTransform(clip = false)
    }
    val initial = initialState
    val target = targetState
    val initialMotion = overlayMotion(initial)
    val targetMotion = overlayMotion(target)
    val enter: EnterTransition
    val exit: ExitTransition
    when {
        initial == null && target != null -> {
            if (targetMotion == OverlayMotion.Push) {
                enter = slideInHorizontally(
                    animationSpec = tween(280, easing = EmphasizedDecelerate),
                    initialOffsetX = { full -> (full * 0.24f).roundToInt() },
                ) + fadeIn(animationSpec = tween(220, delayMillis = 24))
                exit = fadeOut(animationSpec = tween(120))
            } else {
                enter = fadeIn(animationSpec = tween(260)) + scaleIn(
                    animationSpec = tween(300, easing = EmphasizedDecelerate),
                    initialScale = 0.96f,
                )
                exit = fadeOut(animationSpec = tween(160)) + scaleOut(
                    animationSpec = tween(200),
                    targetScale = 1.02f,
                )
            }
        }

        initial != null && target == null -> {
            if (initialMotion == OverlayMotion.Push) {
                enter = fadeIn(animationSpec = tween(160))
                exit = slideOutHorizontally(
                    animationSpec = tween(220, easing = EmphasizedAccelerate),
                    targetOffsetX = { full -> (full * 0.24f).roundToInt() },
                ) + fadeOut(animationSpec = tween(180))
            } else {
                enter = fadeIn(animationSpec = tween(180))
                exit = fadeOut(animationSpec = tween(200)) + scaleOut(
                    animationSpec = tween(220),
                    targetScale = 1.02f,
                )
            }
        }

        else -> {
            // overlay -> overlay
            if (targetMotion == OverlayMotion.Push && initialMotion == OverlayMotion.Push) {
                enter = slideInHorizontally(
                    animationSpec = tween(280, easing = EmphasizedDecelerate),
                    initialOffsetX = { full -> (full * 0.24f).roundToInt() },
                ) + fadeIn(animationSpec = tween(220, delayMillis = 24))
                exit = slideOutHorizontally(
                    animationSpec = tween(180, easing = FastOutSlowInEasing),
                    targetOffsetX = { full -> (-full * 0.06f).roundToInt() },
                ) + fadeOut(animationSpec = tween(160))
            } else {
                enter = fadeIn(animationSpec = tween(260)) + scaleIn(
                    animationSpec = tween(280, easing = EmphasizedDecelerate),
                    initialScale = 0.96f,
                )
                exit = fadeOut(animationSpec = tween(180)) + scaleOut(
                    animationSpec = tween(200),
                    targetScale = 1.02f,
                )
            }
        }
    }
    return (enter togetherWith exit).using(SizeTransform(clip = false)).apply {
        targetContentZIndex = 1f
    }
}
