package id.far.diqot.feature.calendar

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
import id.far.diqot.core.nativebridge.CalendarMonthGrid
import id.far.diqot.core.nativebridge.CalendarMonthMode
import kotlin.math.roundToInt

internal data class CalendarMonthTarget(
    val mode: CalendarMonthMode,
    val year: Int,
    val month: Int,
    val grid: CalendarMonthGrid,
)

/** Transisi ganti bulan Kalender: slide + fade mengikuti arah bulan/tombol navigasi. */
internal fun AnimatedContentTransitionScope<CalendarMonthTarget>.calendarMonthTransition(
    enabled: Boolean,
): ContentTransform {
    if (!enabled) {
        return (EnterTransition.None togetherWith ExitTransition.None) using SizeTransform(clip = false)
    }
    val initialIndex = initialState.year * 12 + initialState.month
    val targetIndex = targetState.year * 12 + targetState.month
    val direction = when {
        targetState.mode != initialState.mode ->
            if (targetState.mode.ordinal > initialState.mode.ordinal) 1 else -1
        targetIndex >= initialIndex -> 1
        else -> -1
    }
    val enter = slideInHorizontally(
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        initialOffsetX = { full -> (direction * full * 0.10f).roundToInt() },
    ) + fadeIn(animationSpec = tween(200))
    val exit = slideOutHorizontally(
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        targetOffsetX = { full -> (-direction * full * 0.08f).roundToInt() },
    ) + fadeOut(animationSpec = tween(140))
    return (enter togetherWith exit).using(SizeTransform(clip = false)).apply {
        targetContentZIndex = 1f
    }
}
