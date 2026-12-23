package id.far.diqot.feature.music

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

/** Transisi halus antar tab internal mode Alhan (Alhan · Download · Pengaturan). */
internal fun AnimatedContentTransitionScope<MusicTab>.musicTabTransition(enabled: Boolean): ContentTransform {
    if (!enabled) {
        return (EnterTransition.None togetherWith ExitTransition.None) using SizeTransform(clip = false)
    }
    val forward = targetState.ordinal > initialState.ordinal
    val direction = if (forward) 1 else -1
    val enter = slideInHorizontally(
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        initialOffsetX = { full -> (direction * full * 0.06f).roundToInt() },
    ) + fadeIn(animationSpec = tween(durationMillis = 220, delayMillis = 24))
    val exit = slideOutHorizontally(
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        targetOffsetX = { full -> (-direction * full * 0.04f).roundToInt() },
    ) + fadeOut(animationSpec = tween(durationMillis = 140))
    return (enter togetherWith exit).using(SizeTransform(clip = false))
}
