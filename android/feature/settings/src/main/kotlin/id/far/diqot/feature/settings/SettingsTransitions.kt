package id.far.diqot.feature.settings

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

/**
 * Transisi subhalaman Pengaturan: root -> subhalaman masuk dari kanan (push),
 * subhalaman -> root keluar ke kanan (pop). Subhalaman ke subhalaman memakai push ringan.
 */
internal fun AnimatedContentTransitionScope<SettingsPage>.settingsPageTransition(
    enabled: Boolean,
): ContentTransform {
    if (!enabled) {
        return (EnterTransition.None togetherWith ExitTransition.None) using SizeTransform(clip = false)
    }
    val goingBack = targetState == SettingsPage.Root
    val enter = if (goingBack) {
        slideInHorizontally(
            animationSpec = tween(240, easing = FastOutSlowInEasing),
            initialOffsetX = { full -> (-full * 0.08f).roundToInt() },
        ) + fadeIn(animationSpec = tween(200, delayMillis = 20))
    } else {
        slideInHorizontally(
            animationSpec = tween(260, easing = FastOutSlowInEasing),
            initialOffsetX = { full -> (full * 0.12f).roundToInt() },
        ) + fadeIn(animationSpec = tween(220, delayMillis = 20))
    }
    val exit = if (goingBack) {
        slideOutHorizontally(
            animationSpec = tween(190, easing = FastOutSlowInEasing),
            targetOffsetX = { full -> (full * 0.12f).roundToInt() },
        ) + fadeOut(animationSpec = tween(150))
    } else {
        slideOutHorizontally(
            animationSpec = tween(180, easing = FastOutSlowInEasing),
            targetOffsetX = { full -> (-full * 0.05f).roundToInt() },
        ) + fadeOut(animationSpec = tween(150))
    }
    return (enter togetherWith exit).using(SizeTransform(clip = false)).apply {
        targetContentZIndex = 1f
    }
}
