package id.far.diqot.app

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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.TransformOrigin
import kotlin.math.roundToInt

/** Lama transisi overlay; selama ini lapisan tab di bawah overlay diblokir dari sentuhan & aksesibilitas. */
internal const val OVERLAY_TRANSITION_BLOCK_MS = 360L

internal enum class OverlayMotion { Push, Tool, Expand }

/** Overlay detail (termasuk Reader) memakai slide push; alat memakai fade-through scale; Now Playing mekar dari bawah. */
internal fun overlayMotion(overlay: AppOverlay?): OverlayMotion = when (overlay) {
    AppOverlay.Calendar, AppOverlay.Qibla, AppOverlay.Tasbih -> OverlayMotion.Tool
    AppOverlay.NowPlaying -> OverlayMotion.Expand
    else -> OverlayMotion.Push
}

/** Kedalaman overlay detail untuk menentukan arah maju/mundur transisi antar overlay. */
private fun overlayDepth(overlay: AppOverlay): Int = when (overlay) {
    AppOverlay.Settings,
    AppOverlay.Calendar,
    AppOverlay.Qibla,
    AppOverlay.Tasbih,
    AppOverlay.Favorites,
    is AppOverlay.SholawatKindList,
    is AppOverlay.SholawatLengkap -> 1
    is AppOverlay.KumpulanDetail,
    is AppOverlay.KumpulanEditor,
    is AppOverlay.NoteEditor,
    is AppOverlay.SholawatCustomForm,
    AppOverlay.NowPlaying,
    is AppOverlay.Reader -> 2
}

/** true bila perpindahan overlay awal → target dianggap maju (masuk ke halaman lebih dalam). */
private fun isForwardOverlay(initial: AppOverlay, target: AppOverlay): Boolean {
    if (target is AppOverlay.Reader) return true
    if (initial is AppOverlay.Reader) return false
    val from = overlayDepth(initial)
    val to = overlayDepth(target)
    if (to != from) return to > from
    return when {
        // Kembali dari editor/note/form ke halaman asal.
        target is AppOverlay.SholawatLengkap && initial is AppOverlay.SholawatKindList -> true
        target is AppOverlay.SholawatLengkap -> false
        // Detail → editor/note (kedalaman sama) tetap maju.
        target is AppOverlay.KumpulanEditor || target is AppOverlay.NoteEditor -> true
        // Editor → detail adalah langkah mundur.
        target is AppOverlay.KumpulanDetail && initial is AppOverlay.KumpulanEditor -> false
        else -> true
    }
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
    AppOverlay.NowPlaying -> "now-playing"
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

/** Transisi lapisan root: tab biasa ↔ mode Modul Alhan (fade + geser tipis). */
internal fun AnimatedContentTransitionScope<RootMode>.rootModeTransition(enabled: Boolean): ContentTransform {
    if (!enabled) {
        return (EnterTransition.None togetherWith ExitTransition.None) using SizeTransform(clip = false)
    }
    val enteringMusic = targetState is RootMode.Music
    val enter = if (enteringMusic) {
        fadeIn(animationSpec = tween(durationMillis = 230, delayMillis = 30)) + slideInHorizontally(
            animationSpec = tween(durationMillis = 300, easing = EmphasizedDecelerate),
            initialOffsetX = { full -> (full * 0.08f).roundToInt() },
        )
    } else {
        fadeIn(animationSpec = tween(durationMillis = 220, delayMillis = 20)) + slideInHorizontally(
            animationSpec = tween(durationMillis = 280, easing = EmphasizedDecelerate),
            initialOffsetX = { full -> (-full * 0.08f).roundToInt() },
        )
    }
    val exit = fadeOut(animationSpec = tween(durationMillis = 150))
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
    // Sedang Diputar: mekar dari posisi Mini Player (bawah layar) ke layar penuh.
    if (initial == null && target == AppOverlay.NowPlaying) {
        enter = slideInVertically(
            animationSpec = tween(420, easing = EmphasizedDecelerate),
            initialOffsetY = { full -> (full * 0.16f).roundToInt() },
        ) + scaleIn(
            animationSpec = tween(420, easing = EmphasizedDecelerate),
            initialScale = 0.88f,
            transformOrigin = TransformOrigin(0.5f, 1f),
        ) + fadeIn(animationSpec = tween(180, delayMillis = 30))
        exit = fadeOut(animationSpec = tween(120))
        return (enter togetherWith exit).using(SizeTransform(clip = false)).apply {
            targetContentZIndex = 1f
        }
    }
    if (initial == AppOverlay.NowPlaying && target == null) {
        enter = fadeIn(animationSpec = tween(160))
        exit = slideOutVertically(
            animationSpec = tween(300, easing = EmphasizedAccelerate),
            targetOffsetY = { full -> (full * 0.16f).roundToInt() },
        ) + scaleOut(
            animationSpec = tween(300, easing = EmphasizedAccelerate),
            targetScale = 0.88f,
            transformOrigin = TransformOrigin(0.5f, 1f),
        ) + fadeOut(animationSpec = tween(240))
        return (enter togetherWith exit).using(SizeTransform(clip = false)).apply {
            targetContentZIndex = 1f
        }
    }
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
            if (targetMotion == OverlayMotion.Push && initialMotion == OverlayMotion.Push &&
                initial != null && target != null
            ) {
                // Push penuh antar halaman detail: halaman lama TETAP opak di belakang dan
                // halaman baru menutup penuh dari kanan, sehingga lapisan tab di bawah overlay
                // tidak pernah sempat terlihat (tidak ada fade-through yang membocorkan latar).
                val forward = isForwardOverlay(initial, target)
                if (forward) {
                    enter = slideInHorizontally(
                        animationSpec = tween(300, easing = EmphasizedDecelerate),
                        initialOffsetX = { full -> full },
                    )
                    // Jangan pakai ExitTransition.None/slide 0 (dianggap selesai seketika sehingga
                    // konten lama langsung dilepas dan tab di bawah overlay terlihat). Geser 1 px
                    // memaksa animasi tetap berjalan: halaman lama opak & praktis diam sampai
                    // halaman baru selesai menutup layar.
                    exit = slideOutHorizontally(
                        animationSpec = tween(300),
                        targetOffsetX = { -1 },
                    )
                    return (enter togetherWith exit)
                        .using(SizeTransform(clip = false))
                        .apply { targetContentZIndex = 1f }
                } else {
                    enter = slideInHorizontally(
                        animationSpec = tween(260),
                        initialOffsetX = { 1 },
                    )
                    exit = slideOutHorizontally(
                        animationSpec = tween(260, easing = EmphasizedAccelerate),
                        targetOffsetX = { full -> full },
                    )
                    return (enter togetherWith exit)
                        .using(SizeTransform(clip = false))
                        .apply { targetContentZIndex = -1f }
                }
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
