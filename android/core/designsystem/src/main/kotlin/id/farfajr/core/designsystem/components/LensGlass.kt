package id.farfajr.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.ui.draw.drawBehind
import com.kyant.backdrop.catalog.utils.InteractiveHighlight
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import id.farfajr.core.designsystem.FarFajrElevation
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrTheme
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Jembatan ke library Liquid Glass resmi "Backdrop" (Kyant0/AndroidLiquidGlass, Apache-2.0),
 * sumber yang sama dengan referensi yang diminta. Semua efek kaca (vibrancy, blur, lensa
 * refraksi + chromatic aberration, Highlight, Shadow, InnerShadow, InteractiveHighlight,
 * DampedDragAnimation) berasal dari library tersebut; kode di-vendor apa adanya di paket
 * `com.kyant.backdrop` agar kompatibel dengan Compose/Kotlin proyek ini.
 */
typealias FarFajrPageMirror = LayerBackdrop

/** Backdrop halaman aktif (sumber latar untuk kaca). Null di layar tanpa mirror. */
val LocalFarFajrPageMirror = staticCompositionLocalOf<Backdrop?> { null }

@Composable
fun rememberFarFajrPageMirror(): LayerBackdrop = rememberLayerBackdrop()

/** Menandai konten halaman sebagai sumber latar kaca; konten tetap digambar normal. */
fun Modifier.farFajrMirrorSource(mirror: LayerBackdrop): Modifier = this.layerBackdrop(mirror)

private val DefaultHighlight: () -> Highlight? = { Highlight.Default }
private val DefaultShadow: () -> Shadow? = { Shadow.Default }
private val NoShadow: () -> Shadow? = { null }
private val NoInnerShadow: () -> InnerShadow? = { null }

/** Deformasi interaktif LiquidButton: tekan membesar sedikit, geser mengikuti jari dengan redaman tanh. */
internal fun liquidDeformBlock(highlight: InteractiveHighlight): GraphicsLayerScope.() -> Unit = {
    val width = size.width
    val height = size.height
    if (width > 0f && height > 0f) {
        val progress = highlight.pressProgress
        val scale = lerpFloat(1f, 1f + 4.dp.toPx() / size.height, progress)
        val maxOffset = size.minDimension
        val offset = highlight.offset
        translationX = maxOffset * tanh(0.05f * offset.x / maxOffset)
        translationY = maxOffset * tanh(0.05f * offset.y / maxOffset)
        val maxDragScale = 4.dp.toPx() / size.height
        val offsetAngle = atan2(offset.y, offset.x)
        scaleX = scale +
            maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension) *
            (width / height).coerceAtMost(1f)
        scaleY = scale +
            maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension) *
            (height / width).coerceAtMost(1f)
    }
}

internal fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

/**
 * Permukaan kaca Liquid Glass.
 * - [barEffects] true: resep bar Auvalys/LiquidBottomTabs (vibrancy + blur 8 dp + lens 24/24 dp).
 * - [barEffects] false: resep kontrol LiquidButton (vibrancy + blur 2 dp + lens 12/24 dp).
 * - [interactiveHighlight] tidak null: deformasi tekan/geser + kilau interaktif LiquidButton.
 * - [innerShadow] dipakai tombol aktif bottom bar saat diangkat (chromatic lens).
 */
@Composable
fun FarFajrGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape,
    contentAlignment: Alignment = Alignment.TopStart,
    barEffects: Boolean = false,
    interactiveHighlight: InteractiveHighlight? = null,
    highlight: (() -> Highlight?)? = DefaultHighlight,
    shadow: (() -> Shadow?)? = DefaultShadow,
    innerShadow: (() -> InnerShadow?)? = NoInnerShadow,
    surfaceColor: Color? = null,
    onDrawSurface: (DrawScope.() -> Unit)? = null,
    onDrawFront: (DrawScope.() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = LocalFarFajrPageMirror.current
    val colors = FarFajrTheme.colors
    val fx = LocalFarFajrEffects.current
    val interactive = if (fx.highlight) interactiveHighlight else null
    val effectiveHighlight: (() -> Highlight?)? = if (fx.highlight) highlight else null
    val defaultSurface = surfaceColor ?: if (colors.isDark) {
        Color(0xFF121212).copy(alpha = 0.42f)
    } else {
        Color(0xFFFAFAFA).copy(alpha = 0.42f)
    }
    val drawSurface = remember(defaultSurface, onDrawSurface) {
        onDrawSurface ?: { drawRect(defaultSurface) }
    }

    val baseModifier = if (backdrop != null) {
        var m = modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                if (fx.rich) vibrancy()
                if (barEffects) {
                    if (fx.blur) blur(8.dp.toPx())
                    if (fx.lens) lens(24.dp.toPx(), 24.dp.toPx())
                } else {
                    if (fx.blur) blur(2.dp.toPx())
                    if (fx.lens) lens(12.dp.toPx(), 24.dp.toPx())
                }
            },
            highlight = effectiveHighlight,
            shadow = if (fx.rich) shadow else null,
            innerShadow = innerShadow,
            layerBlock = interactive?.let { liquidDeformBlock(it) },
            onDrawSurface = drawSurface,
            onDrawFront = onDrawFront,
        )
        if (interactive != null) {
            m = m
                .then(interactive.modifier)
                .then(interactive.gestureModifier)
        }
        m
    } else {
        // Fallback tanpa backdrop (API < 31, dialog, atau layar tanpa mirror):
        // bila pemanggil memberi onDrawSurface (mis. tombol solid) pakai itu; selain itu gradien kaca.
        val base = modifier
            .shadow(
                elevation = FarFajrElevation.Glass,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.30f else 0.08f),
                spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.34f else 0.10f),
                clip = false,
            )
            .clip(shape)
            .drawBehind {
                if (onDrawSurface != null) {
                    onDrawSurface()
                } else {
                    drawRect(
                        Brush.verticalGradient(
                            if (colors.isDark) {
                                listOf(
                                    colors.surfaceElevated.copy(alpha = 0.92f),
                                    colors.surface.copy(alpha = 0.78f),
                                )
                            } else {
                                listOf(Color.White.copy(alpha = 0.90f), Color.White.copy(alpha = 0.70f))
                            }
                        )
                    )
                }
                // Kilau atas tipis ala Liquid Glass (Highlight.Default) agar tombol tetap terasa kaca.
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.24f),
                        0.5f to Color.Transparent,
                        1f to Color.Transparent,
                    )
                )
            }
        if (interactive != null) {
            base
                .graphicsLayer(liquidDeformBlock(interactive))
                .then(interactive.modifier)
                .then(interactive.gestureModifier)
        } else {
            base
        }
    }
    Box(modifier = baseModifier, contentAlignment = contentAlignment, content = content)
}
