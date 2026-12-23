package id.far.diqot.core.designsystem.components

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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kyant.shapes.RoundedCornerStyle
import com.kyant.shapes.roundedRectangleOutline

/**
 * Geometri awal mengacu frame-by-frame HyperOS (1080×1920):
 * - lebar awal = 75,2% lebar akhir (setelah bounce 0,99 → terlihat ±74,5%);
 * - tinggi awal = 44 dp (satu baris) lalu melar ke tinggi kartu penuh;
 * - konten di-scale seragam mengikuti lebar (0,745 → 1,0) di sekitar pivot dekat ikon;
 * - sudut kartu 20 dp (ter-clamp kapsul saat tinggi awal kecil).
 */
internal val PopoverSeedHeight: Dp = 44.dp
internal val PopoverCardCorner: Dp = 20.dp
internal const val PopoverSeedWidthFraction: Float = 0.752f

private data class PillRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val radius: Float,
)

/**
 * Rect kaca yang sedang morph:
 * - lebar = lerp(seedW, fullW, widthProgress), tinggi = lerp(seedH, fullH, heightProgress);
 * - skala konten s = lebar / fullWidth;
 * - pivot (pivotX, pivotY) dekat ikon unfold: kiri = pivotX·(1−s), atas = pivotY·(1−s)
 *   untuk buka bawah; untuk flip atas sisi bawah dicerminkan (H − (H−pivotY)·s).
 */
private fun pillRect(
    size: Size,
    widthProgress: Float,
    heightProgress: Float,
    cornerPx: Float,
    expandUp: Boolean,
    pivotX: Float,
    pivotY: Float,
    density: Density,
): PillRect {
    val wp = widthProgress.coerceIn(0f, 1f)
    val hp = heightProgress.coerceIn(0f, 1f)
    val seedW = size.width * PopoverSeedWidthFraction
    val seedH = with(density) { PopoverSeedHeight.toPx() }.coerceAtMost(size.height)
    val curW = (seedW + (size.width - seedW) * wp).coerceIn(1f, size.width)
    val curH = (seedH + (size.height - seedH) * hp).coerceIn(1f, size.height)
    val s = curW / size.width
    val px = size.width * pivotX.coerceIn(0f, 1f)
    val py = size.height * pivotY.coerceIn(0f, 1f)
    val left = px * (1f - s)
    val top = if (expandUp) {
        (py + s * (size.height - py)) - curH
    } else {
        py * (1f - s)
    }
    val radius = cornerPx.coerceAtMost(curW / 2f).coerceAtMost(curH / 2f)
    return PillRect(left, top, curW, curH, radius)
}

private fun pillOutline(r: PillRect): Outline =
    roundedRectangleOutline(
        size = Size(r.width, r.height),
        topLeft = r.radius,
        topRight = r.radius,
        bottomRight = r.radius,
        bottomLeft = r.radius,
        style = RoundedCornerStyle.Continuous,
    )

private class MorphingPillShape(
    private val widthProgress: Float,
    private val heightProgress: Float,
    private val cornerRadiusPx: Float,
    private val expandUp: Boolean,
    private val pivotX: Float,
    private val pivotY: Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = pillRect(size, widthProgress, heightProgress, cornerRadiusPx, expandUp, pivotX, pivotY, density)
        // Bentuk dasar memakai kurva kontinu Kyant0/Shapes, lalu digeser ke posisi rect morph.
        return when (val outline = pillOutline(r)) {
            is Outline.Generic -> Outline.Generic(
                Path().apply { addPath(outline.path, Offset(r.left, r.top)) }
            )

            is Outline.Rounded -> Outline.Rounded(
                RoundRect(
                    left = r.left,
                    top = r.top,
                    right = r.left + r.width,
                    bottom = r.top + r.height,
                    cornerRadius = CornerRadius(r.radius, r.radius),
                )
            )

            is Outline.Rectangle -> Outline.Rectangle(
                Rect(left = r.left, top = r.top, right = r.left + r.width, bottom = r.top + r.height)
            )
        }
    }
}

/**
 * Bingkai popover mengikuti pola HyperOS:
 * 0) bayangan outline mengikuti rect morph;
 * 1) kaca Liquid Glass statis penuh (direkam sekali) diklip rect morph;
 * 2) hairline kaca di layer overlay terklip;
 * 3) isi di-scale seragam s (0,745 → 1,0) di sekitar pivot lalu diklip rect morph;
 *    saat menutup isi di-blur makin pekat (kabut di dalam kapsul).
 * Semua lapisan ditranslasi oleh gelombang `wave = 4·o·(1−o)` dan dipantulkan `bounceScale`.
 * Semua state dibaca di fase layer/draw → tanpa recomposition.
 */
@Composable
internal fun DiqotPopoverFrame(
    widthProgress: State<Float>,
    heightProgress: State<Float>,
    bounceScale: State<Float>,
    wave: State<Float>,
    waveAmp: State<Float>,
    pivotXFraction: State<Float>,
    pivotYFraction: State<Float>,
    expandAbove: State<Boolean>,
    containerAlpha: State<Float>,
    contentAlpha: State<Float>,
    contentBlur: State<Dp>,
    shadowColor: Color,
    rimColor: Color,
    glassModifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Layout(
        content = {
            // 0) Bayangan lembut mengikuti bentuk rect morph.
            Box(
                modifier = Modifier.graphicsLayer {
                    val up = expandAbove.value
                    val pxF = pivotXFraction.value
                    val pyF = pivotYFraction.value
                    val o = wave.value
                    val w = 4f * o * (1f - o)
                    translationX = -w * waveAmp.value * 0.42f
                    translationY = w * waveAmp.value * if (up) -1f else 1f
                    val bounce = bounceScale.value
                    scaleX = bounce
                    scaleY = bounce
                    transformOrigin = TransformOrigin(pxF, pyF)
                    alpha = containerAlpha.value
                    shape = MorphingPillShape(
                        widthProgress.value,
                        heightProgress.value,
                        PopoverCardCorner.toPx(),
                        up,
                        pxF,
                        pyF,
                    )
                    clip = false
                    shadowElevation = 20.dp.toPx()
                    ambientShadowColor = shadowColor
                    spotShadowColor = shadowColor
                },
            )
            // 1) Kaca Liquid Glass penuh, diklip rect morph (layer kaca tidak di-resize).
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val up = expandAbove.value
                        val pxF = pivotXFraction.value
                        val pyF = pivotYFraction.value
                        val o = wave.value
                        val w = 4f * o * (1f - o)
                        translationX = -w * waveAmp.value * 0.42f
                        translationY = w * waveAmp.value * if (up) -1f else 1f
                        val bounce = bounceScale.value
                        scaleX = bounce
                        scaleY = bounce
                        transformOrigin = TransformOrigin(pxF, pyF)
                        alpha = containerAlpha.value
                        shape = MorphingPillShape(
                            widthProgress.value,
                            heightProgress.value,
                            PopoverCardCorner.toPx(),
                            up,
                            pxF,
                            pyF,
                        )
                        clip = true
                    }
                    .then(glassModifier),
            )
            // 2) Hairline kaca mengikuti tepi rect morph.
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val up = expandAbove.value
                        val pxF = pivotXFraction.value
                        val pyF = pivotYFraction.value
                        val o = wave.value
                        val w = 4f * o * (1f - o)
                        translationX = -w * waveAmp.value * 0.42f
                        translationY = w * waveAmp.value * if (up) -1f else 1f
                        val bounce = bounceScale.value
                        scaleX = bounce
                        scaleY = bounce
                        transformOrigin = TransformOrigin(pxF, pyF)
                        alpha = containerAlpha.value
                        shape = MorphingPillShape(
                            widthProgress.value,
                            heightProgress.value,
                            PopoverCardCorner.toPx(),
                            up,
                            pxF,
                            pyF,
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
                            pivotX = pivotXFraction.value,
                            pivotY = pivotYFraction.value,
                            density = this,
                        )
                        val outline = pillOutline(r)
                        translate(left = r.left, top = r.top) {
                            drawOutline(
                                outline = outline,
                                color = rimColor,
                                style = Stroke(width = 0.8.dp.toPx()),
                            )
                        }
                    },
            )
            // 3) Isi: diklip rect morph, di-blur saat menutup, lalu di dalamnya di-scale s.
            Box(
                modifier = Modifier.graphicsLayer {
                    val up = expandAbove.value
                    val pxF = pivotXFraction.value
                    val pyF = pivotYFraction.value
                    val o = wave.value
                    val w = 4f * o * (1f - o)
                    translationX = -w * waveAmp.value * 0.42f
                    translationY = w * waveAmp.value * if (up) -1f else 1f
                    val bounce = bounceScale.value
                    scaleX = bounce
                    scaleY = bounce
                    transformOrigin = TransformOrigin(pxF, pyF)
                    alpha = contentAlpha.value
                    shape = MorphingPillShape(
                        widthProgress = widthProgress.value,
                        heightProgress = heightProgress.value,
                        cornerRadiusPx = PopoverCardCorner.toPx(),
                        expandUp = up,
                        pivotX = pxF,
                        pivotY = pyF,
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
                Box(
                    modifier = Modifier.graphicsLayer {
                        val s = PopoverSeedWidthFraction +
                            (1f - PopoverSeedWidthFraction) * widthProgress.value.coerceIn(0f, 1f)
                        scaleX = s
                        scaleY = s
                        transformOrigin = TransformOrigin(pivotXFraction.value, pivotYFraction.value)
                    },
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp),
                        content = content,
                    )
                }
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
