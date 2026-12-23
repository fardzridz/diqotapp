package id.far.diqot.feature.sholawat

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import kotlin.math.roundToInt

/** Transisi tab internal Sholawat Lengkap: Semua Sholawat <-> Kumpulan Kustom. */
internal fun AnimatedContentTransitionScope<SholawatLengkapTab>.lengkapTabTransition(
    enabled: Boolean,
): ContentTransform {
    if (!enabled) {
        return (EnterTransition.None togetherWith ExitTransition.None) using SizeTransform(clip = false)
    }
    val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
    val enter = slideInHorizontally(
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        initialOffsetX = { full -> (direction * full * 0.10f).roundToInt() },
    ) + fadeIn(animationSpec = tween(220, delayMillis = 20))
    val exit = slideOutHorizontally(
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        targetOffsetX = { full -> (-direction * full * 0.06f).roundToInt() },
    ) + fadeOut(animationSpec = tween(140))
    return (enter togetherWith exit).using(SizeTransform(clip = false)).apply {
        targetContentZIndex = 1f
    }
}
