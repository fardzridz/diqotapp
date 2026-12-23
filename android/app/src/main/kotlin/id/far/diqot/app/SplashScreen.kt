package id.far.diqot.app

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SplashJade = Color(0xFF006450)
private const val SplashHoldMs = 650L
private const val ReducedMotionMs = 900L

/**
 * Splash screen native: latar jade polos, emblem Diqot masuk perlahan lalu bagian-bagiannya
 * hidup berurutan (buku → waveform → busur jam → angka), disusul wordmark, lalu tenang sejenak
 * sebelum transisi silang ke layar berikutnya. Bila animasi sistem dimatikan, tampil statis.
 */
@Composable
internal fun DiqotSplashScreen(
    dataReady: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = remember { !ValueAnimator.areAnimatorsEnabled() }
    val book = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val bars = remember { List(WaveBarCount) { Animatable(if (reduceMotion) 1f else 0f) } }
    val arc = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val numerals = remember { List(ClockNumeralCount) { Animatable(if (reduceMotion) 1f else 0f) } }
    val wordmark = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val subtitle = remember { Animatable(if (reduceMotion) 1f else 0f) }

    val latestReady by rememberUpdatedState(dataReady)
    val latestOnFinished by rememberUpdatedState(onFinished)

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            delay(ReducedMotionMs)
        } else {
            coroutineScope {
                launch {
                    delay(60)
                    book.animateTo(1f, tween(durationMillis = 560, easing = FastOutSlowInEasing))
                }
                bars.forEachIndexed { index, animatable ->
                    launch {
                        delay(240L + index * 55L)
                        animatable.animateTo(1f, tween(durationMillis = 380, easing = FastOutSlowInEasing))
                    }
                }
                launch {
                    delay(430)
                    arc.animateTo(1f, tween(durationMillis = 720, easing = FastOutSlowInEasing))
                }
                numerals.forEachIndexed { index, animatable ->
                    launch {
                        delay(600L + index * 62L)
                        animatable.animateTo(1f, tween(durationMillis = 300, easing = FastOutSlowInEasing))
                    }
                }
                launch {
                    delay(840)
                    wordmark.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
                }
                launch {
                    delay(980)
                    subtitle.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
                }
            }
            delay(SplashHoldMs)
        }
        while (!latestReady) delay(16)
        latestOnFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SplashJade),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.offset(y = (-20).dp),
        ) {
            DiqotEmblem(
                modifier = Modifier.graphicsLayer {
                    val progress = book.value
                    alpha = progress
                    val scale = 0.92f + 0.08f * progress
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin.Center
                },
                bookAlpha = 1f,
                barProgress = { index -> bars[index].value },
                arcProgress = arc.value,
                numeralProgress = { index -> numerals[index].value },
                cutoutColor = SplashJade,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Diqot",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 36.sp,
                    lineHeight = 42.sp,
                    fontWeight = FontWeight.W800,
                    letterSpacing = (-0.6).sp,
                ),
                color = Color.White,
                modifier = Modifier.graphicsLayer {
                    val progress = wordmark.value
                    alpha = progress
                    translationY = (1f - progress) * 14.dp.toPx()
                },
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Digital Miqot",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.W500,
                    letterSpacing = 0.5.sp,
                ),
                color = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.graphicsLayer {
                    val progress = subtitle.value
                    alpha = progress
                    translationY = (1f - progress) * 10.dp.toPx()
                },
            )
        }
    }
}
