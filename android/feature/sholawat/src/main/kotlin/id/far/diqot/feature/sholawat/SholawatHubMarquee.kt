package id.far.diqot.feature.sholawat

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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.components.LocalDiqotEffects
import kotlinx.coroutines.delay

/**
 * Teks satu baris yang berjalan (marquee) hanya bila lebarnya melebihi kontainer.
 * Tepi kiri teks dibiarkan solid (tidak transparan); hanya tepi kanan yang memudar transparan.
 */
@Composable
internal fun RightFadeMarqueeText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    speedDpPerSec: Float = 32f,
    initialDelayMs: Long = 1_600L,
    repeatDelayMs: Long = 1_000L,
) {
    val density = LocalDensity.current
    val marqueeEnabled = LocalDiqotEffects.current.marquee
    val measurer = rememberTextMeasurer()
    val textWidthPx = remember(text, style, density) {
        measurer.measure(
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
    val fadeFraction = 0.18f

    BoxWithConstraints(
        modifier = modifier
            .clipToBounds()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                // Mask hanya di tepi kanan: kiri tetap solid, kanan memudar ke transparan.
                drawRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black,
                            (1f - fadeFraction) to Color.Black,
                            1f to Color.Transparent,
                        ),
                    ),
                    blendMode = BlendMode.DstIn,
                )
            },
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
