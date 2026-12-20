package id.farfajr.feature.settings

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Ukuran kapsul awal yang konsisten untuk semua pemicu (68 × 36 dp, kapsul penuh). */
internal val PopoverSeedWidth: Dp = 68.dp
internal val PopoverSeedHeight: Dp = 36.dp
internal val PopoverCardCorner: Dp = 20.dp

private data class PillRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val radius: Float,
)

/** Geometri pill -> kartu: kapsul awal dipusatkan di ikon unfold lalu melar memenuhi kartu. */
private fun pillRect(
    size: Size,
    widthProgress: Float,
    heightProgress: Float,
    cornerPx: Float,
    expandUp: Boolean,
    anchorX: Float,
    density: Density,
): PillRect {
    val seedW = with(density) { PopoverSeedWidth.toPx() }.coerceAtMost(size.width)
    val seedH = with(density) { PopoverSeedHeight.toPx() }.coerceAtMost(size.height)
    val pw = widthProgress.coerceIn(0f, 1f)
    val ph = heightProgress.coerceIn(0f, 1f)
    val curW = (seedW + (size.width - seedW) * pw).coerceIn(1f, size.width)
    val curH = (seedH + (size.height - seedH) * ph).coerceIn(1f, size.height)
    val iconX = size.width * anchorX.coerceIn(0f, 1f)
    val closedLeft = (iconX - seedW / 2f).coerceIn(0f, (size.width - seedW).coerceAtLeast(0f))
    val left = closedLeft * (1f - pw)
    val top = if (expandUp) size.height - curH else 0f
    val radius = cornerPx.coerceAtMost(curW / 2f).coerceAtMost(curH / 2f)
    return PillRect(left, top, curW, curH, radius)
}

private class MorphingPillShape(
    private val widthProgress: Float,
    private val heightProgress: Float,
    private val cornerRadiusPx: Float,
    private val expandUp: Boolean,
    private val anchorXFraction: Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = pillRect(size, widthProgress, heightProgress, cornerRadiusPx, expandUp, anchorXFraction, density)
        return Outline.Rounded(
            RoundRect(
                left = r.left,
                top = r.top,
                right = r.left + r.width,
                bottom = r.top + r.height,
                cornerRadius = CornerRadius(r.radius, r.radius),
            )
        )
    }
}

/**
 * Bingkai popover morph kapsul -> kartu yang GPU-only di fase gambar:
 * - kapsul awal 68 × 36 dp (konsisten di semua pemicu) dipusatkan di ikon unfold;
 * - kaca `drawBackdrop` statis penuh (direkam sekali), morph lewat klip `graphicsLayer`;
 * - `bounceScale` memberi pantulan swell 1,0 → 1,035 → 1,0 di akhir buka;
 * - isi selalu 1,0× (tanpa scale shape), diklip, di-fade, dan di-blur makin pekat saat menutup.
 * Semua state animasi dibaca di fase layer/draw sehingga tidak memicu recomposition.
 */
@Composable
internal fun SettingsPopoverFrame(
    widthProgress: State<Float>,
    heightProgress: State<Float>,
    bounceScale: State<Float>,
    anchorXFraction: State<Float>,
    expandAbove: State<Boolean>,
    containerAlpha: State<Float>,
    contentAlpha: State<Float>,
    contentBlur: State<Dp>,
    offset: State<Float>,
    shift: State<Float>,
    shadowColor: Color,
    rimColor: Color,
    glassModifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Layout(
        content = {
            // 0) Bayangan lembut mengikuti bentuk kapsul/kartu (outline layer, tanpa redraw isi).
            Box(
                modifier = Modifier.graphicsLayer {
                    val anchorX = anchorXFraction.value
                    val up = expandAbove.value
                    val bounce = bounceScale.value
                    scaleX = bounce
                    scaleY = bounce
                    transformOrigin = TransformOrigin(anchorX, if (up) 1f else 0f)
                    val shiftPx = offset.value * shift.value
                    translationY = if (up) shiftPx else -shiftPx
                    alpha = containerAlpha.value
                    shape = MorphingPillShape(
                        widthProgress.value,
                        heightProgress.value,
                        PopoverCardCorner.toPx(),
                        up,
                        anchorX,
                    )
                    clip = false
                    shadowElevation = 20.dp.toPx()
                    ambientShadowColor = shadowColor
                    spotShadowColor = shadowColor
                },
            )
            // 1) Kaca Liquid Glass penuh, diklip jendela kapsul/kartu (layer kaca tidak di-resize).
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val anchorX = anchorXFraction.value
                        val up = expandAbove.value
                        val bounce = bounceScale.value
                        scaleX = bounce
                        scaleY = bounce
                        transformOrigin = TransformOrigin(anchorX, if (up) 1f else 0f)
                        val shiftPx = offset.value * shift.value
                        translationY = if (up) shiftPx else -shiftPx
                        alpha = containerAlpha.value
                        shape = MorphingPillShape(
                            widthProgress.value,
                            heightProgress.value,
                            PopoverCardCorner.toPx(),
                            up,
                            anchorX,
                        )
                        clip = true
                    }
                    .then(glassModifier),
            )
            // 2) Hairline kaca mengikuti tepi kapsul/kartu (diklip ke bentuk yang sama).
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val anchorX = anchorXFraction.value
                        val up = expandAbove.value
                        val bounce = bounceScale.value
                        scaleX = bounce
                        scaleY = bounce
                        transformOrigin = TransformOrigin(anchorX, if (up) 1f else 0f)
                        val shiftPx = offset.value * shift.value
                        translationY = if (up) shiftPx else -shiftPx
                        alpha = containerAlpha.value
                        shape = MorphingPillShape(
                            widthProgress.value,
                            heightProgress.value,
                            PopoverCardCorner.toPx(),
                            up,
                            anchorX,
                        )
                        clip = true
                    }
                    .drawBehind {
                        val r = pillRect(
                            size = size,
                            widthProgress = widthProgress.value,
                            heightProgress = heightProgress.value,
                            cornerPx = PopoverCardCorner.toPx(),
                            expandUp = expandAbove.value,
                            anchorX = anchorXFraction.value,
                            density = this,
                        )
                        drawRoundRect(
                            color = rimColor,
                            topLeft = Offset(r.left, r.top),
                            size = Size(r.width, r.height),
                            cornerRadius = CornerRadius(r.radius, r.radius),
                            style = Stroke(width = 0.8.dp.toPx()),
                        )
                    },
            )
            // 3) Isi penuh: diklip, di-fade, di-blur makin pekat saat menutup.
            Box(
                modifier = Modifier.graphicsLayer {
                    val anchorX = anchorXFraction.value
                    val up = expandAbove.value
                    val bounce = bounceScale.value
                    alpha = contentAlpha.value
                    scaleX = bounce
                    scaleY = bounce
                    transformOrigin = TransformOrigin(anchorX, if (up) 1f else 0f)
                    val shiftPx = offset.value * shift.value
                    translationY = if (up) shiftPx else -shiftPx
                    shape = MorphingPillShape(
                        widthProgress = widthProgress.value,
                        heightProgress = heightProgress.value,
                        cornerRadiusPx = PopoverCardCorner.toPx(),
                        expandUp = up,
                        anchorXFraction = anchorX,
                    )
                    clip = true
                    val blurPx = contentBlur.value.toPx()
                    renderEffect = if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        blurPx > 0.01f &&
                        contentAlpha.value > 0.01f
                    ) {
                        BlurEffect(blurPx, blurPx, TileMode.Clamp)
                    } else {
                        null
                    }
                },
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 6.dp),
                    content = content,
                )
            }
        },
    ) { measurables, constraints ->
        val fullWidth = constraints.maxWidth
        val contentPlaceable = measurables[3].measure(
            Constraints(
                minWidth = fullWidth,
                maxWidth = fullWidth,
                minHeight = 0,
                maxHeight = constraints.maxHeight,
            )
        )
        val fullHeight = contentPlaceable.height
        val fixed = Constraints.fixed(fullWidth, fullHeight)
        val shadowPlaceable = measurables[0].measure(fixed)
        val glassPlaceable = measurables[1].measure(fixed)
        val rimPlaceable = measurables[2].measure(fixed)
        layout(fullWidth, fullHeight) {
            shadowPlaceable.place(0, 0)
            glassPlaceable.place(0, 0)
            rimPlaceable.place(0, 0)
            contentPlaceable.place(0, 0)
        }
    }
}
