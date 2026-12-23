package id.far.diqot.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.components.LocalDiqotEffects
import kotlinx.coroutines.delay

/**
 * Teks satu baris yang berjalan (marquee) hanya jika lebarnya melebihi kontainer:
 * - diam bila teks pendek (muat);
 * - bila overflow: jeda awal 1,8 dtk → bergulir linear lambat (~34 dp/dtk) → jeda 1,2 dtk → ulang;
 * - teks digambar solid (tanpa efek transparan/fade), ter-clip rapi di batas kontainer.
 */
@Composable
internal fun FadingMarqueeText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    speedDpPerSec: Float = 34f,
    initialDelayMs: Long = 1_800L,
    repeatDelayMs: Long = 1_200L,
) {
    val density = LocalDensity.current
    val marqueeEnabled = LocalDiqotEffects.current.marquee
    val textMeasurer = rememberTextMeasurer()
    val textWidthPx = remember(text, style, density) {
        textMeasurer.measure(
            text = AnnotatedString(text),
            style = style,
            softWrap = false,
            maxLines = 1,
            density = density,
        ).size.width.toFloat()
    }
    val speedPxPerSec = remember(density, speedDpPerSec) {
        with(density) { speedDpPerSec.dp.toPx() }
    }
    val offsetX = remember { Animatable(0f) }

    BoxWithConstraints(
        modifier = modifier.clipToBounds(),
        contentAlignment = Alignment.CenterStart,
    ) {
        val containerWidthPx = constraints.maxWidth.toFloat()
        val overflowPx = (textWidthPx - containerWidthPx).coerceAtLeast(0f)
        val overflowing = overflowPx > 1f && containerWidthPx > 0f

        LaunchedEffect(overflowing, overflowPx, containerWidthPx, speedPxPerSec, marqueeEnabled) {
            offsetX.snapTo(0f)
            if (overflowing && marqueeEnabled) {
                val durationMs = ((overflowPx / speedPxPerSec) * 1000f).toInt().coerceAtLeast(600)
                while (true) {
                    delay(initialDelayMs)
                    offsetX.animateTo(
                        targetValue = -overflowPx,
                        animationSpec = tween(durationMillis = durationMs, easing = LinearEasing),
                    )
                    delay(repeatDelayMs)
                    offsetX.snapTo(0f)
                }
            }
        }

        Text(
            text = text,
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                .graphicsLayer { translationX = offsetX.value },
        )
    }
}
