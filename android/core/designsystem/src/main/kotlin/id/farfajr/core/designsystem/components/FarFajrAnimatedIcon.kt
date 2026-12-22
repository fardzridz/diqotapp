package id.farfajr.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import id.farfajr.core.designsystem.FARFAJR_ICON_DEFAULT_STROKE
import id.farfajr.core.designsystem.FarFajrIconSpecs
import id.farfajr.core.designsystem.FarFajrLayerVisual
import id.farfajr.core.designsystem.farFajrIconDurationMs
import id.farfajr.core.designsystem.farFajrIconVisual

private val DefaultLayerVisual = FarFajrLayerVisual()

/**
 * Ikon far-fajr dengan animasi Moving Icons/Lucide.
 *
 * Ikon dicari berdasarkan `imageVector.name` di [FarFajrIconSpecs]; bila tidak ada, jatuh ke
 * `Icon` Material biasa. Animasi diputar saat [trigger] berubah ke nilai non-nol (mis. penghitung
 * klik di tombol atau `1` saat tab dipilih); `trigger = 0` tidak memutar animasi.
 */
@Composable
fun FarFajrAnimatedIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    trigger: Int = 0,
    strokeWidth: Float = FARFAJR_ICON_DEFAULT_STROKE,
) {
    val spec = remember(imageVector.name) { FarFajrIconSpecs[imageVector.name] }
    if (spec == null) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            modifier = modifier,
            tint = tint,
        )
        return
    }
    val paths = remember(spec) {
        spec.layers.map { layer -> addPathNodes(layer.pathData).toPath() }
    }
    // Progress 1 = pose netral (ikon penuh); animasi selalu snap ke 0 lalu maju ke 1.
    val progress = remember { Animatable(1f) }
    var lastTrigger by remember { mutableIntStateOf(trigger) }
    LaunchedEffect(trigger, spec.name) {
        if (trigger == lastTrigger) return@LaunchedEffect
        lastTrigger = trigger
        val duration = farFajrIconDurationMs(spec.name)
        if (trigger != 0 && duration > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = duration, easing = LinearEasing),
            )
        }
    }

    Canvas(
        modifier = modifier.semantics {
            if (contentDescription != null) this.contentDescription = contentDescription
        },
    ) {
        val unit = size.minDimension / 24f
        if (unit <= 0f) return@Canvas
        val visual = farFajrIconVisual(spec.name, progress.value)
        withTransform({
            translate(
                (size.width - 24f * unit) / 2f,
                (size.height - 24f * unit) / 2f,
            )
            scale(unit, unit, pivot = Offset.Zero)
        }) {
            withTransform({
                if (visual.translateX != 0f || visual.translateY != 0f) {
                    translate(visual.translateX, visual.translateY)
                }
                if (visual.rotate != 0f) {
                    rotate(visual.rotate, Offset(visual.rotatePivotX, visual.rotatePivotY))
                }
                if (visual.scaleX != 1f || visual.scaleY != 1f) {
                    scale(visual.scaleX, visual.scaleY, Offset(visual.scalePivotX, visual.scalePivotY))
                }
            }) {
                spec.layers.forEachIndexed { index, layer ->
                    val lv = visual.layers[index] ?: DefaultLayerVisual
                    if (lv.alpha <= 0f) return@forEachIndexed
                    val color = tint.copy(alpha = tint.alpha * lv.alpha)
                    val basePath = if (lv.pathOverride != null) {
                        addPathNodes(lv.pathOverride).toPath()
                    } else {
                        paths[index]
                    }
                    val sw = layer.strokeWidth ?: strokeWidth
                    if (sw <= 0f) {
                        withLayerTransform(lv) { drawPath(basePath, color = color) }
                    } else {
                        val strokePath = if (lv.trimStart > 0f || lv.trimEnd < 1f) {
                            trimPath(basePath, lv.trimStart, lv.trimEnd)
                        } else {
                            basePath
                        }
                        withLayerTransform(lv) {
                            drawPath(
                                path = strokePath,
                                color = color,
                                style = Stroke(
                                    width = sw,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

private inline fun androidx.compose.ui.graphics.drawscope.DrawScope.withLayerTransform(
    visual: FarFajrLayerVisual,
    crossinline draw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit,
) {
    if (visual.translateX == 0f && visual.translateY == 0f &&
        visual.rotate == 0f && visual.scaleX == 1f && visual.scaleY == 1f
    ) {
        draw()
    } else {
        withTransform({
            if (visual.translateX != 0f || visual.translateY != 0f) {
                translate(visual.translateX, visual.translateY)
            }
            if (visual.rotate != 0f) {
                rotate(visual.rotate, Offset(visual.pivotX, visual.pivotY))
            }
            if (visual.scaleX != 1f || visual.scaleY != 1f) {
                scale(visual.scaleX, visual.scaleY, Offset(visual.pivotX, visual.pivotY))
            }
        }) {
            draw()
        }
    }
}

private fun trimPath(source: Path, start: Float, end: Float): Path {
    if (end <= start) return Path()
    val measure = PathMeasure()
    measure.setPath(source, false)
    val length = measure.length
    if (length <= 0f) return source
    val out = Path()
    measure.getSegment(
        startDistance = length * start.coerceIn(0f, 1f),
        stopDistance = length * end.coerceIn(0f, 1f),
        destination = out,
        startWithMoveTo = true,
    )
    return out
}
