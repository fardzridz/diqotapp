package id.far.diqot.core.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.utils.InteractiveHighlight
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import id.far.diqot.core.designsystem.DiqotTheme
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
typealias DiqotPageMirror = LayerBackdrop

/** Backdrop halaman aktif (sumber latar untuk kaca). Null di layar tanpa mirror. */
val LocalDiqotPageMirror = staticCompositionLocalOf<Backdrop?> { null }

/**
 * Warna latar pengganti saat kaca berada di dalam subtree mirror source / window terpisah
 * (canvas, kartu, atau sheet). Dipakai untuk CanvasBackdrop Kyant0 agar blur/lensa/kilau
 * tetap berjalan tanpa merekam dirinya sendiri.
 */
val LocalDiqotGlassFallback = staticCompositionLocalOf { Color.Unspecified }

@Composable
fun rememberDiqotPageMirror(): LayerBackdrop = rememberLayerBackdrop()

/** Menandai konten halaman sebagai sumber latar kaca; konten tetap digambar normal. */
fun Modifier.diqotMirrorSource(mirror: LayerBackdrop): Modifier = this.layerBackdrop(mirror)

/**
 * Resep kaca Liquid Glass Kyant0 yang dipakai seragam di seluruh aplikasi.
 * Semua efek di dalam resep tetap difilter oleh saklar Performa (`LocalDiqotEffects`).
 */
enum class DiqotGlassRecipe(
    val blur: Dp,
    val refractionHeight: Dp,
    val refractionAmount: Dp,
    /** Bayangan lembut Kyant0 hanya untuk kaca yang mengambang (bar & panel), bukan tombol. */
    val defaultShadow: Boolean,
) {
    /** Bar LiquidBottomTabs: blur 8 dp + lensa 24/24 dp (pill bottom nav, tab kaca melayang). */
    Bar(blur = 8.dp, refractionHeight = 24.dp, refractionAmount = 24.dp, defaultShadow = true),

    /** Kontrol LiquidButton: blur 2 dp + lensa 12/24 dp (tombol bulat/pil/utama/sekunder), tanpa shadow. */
    Control(blur = 2.dp, refractionHeight = 12.dp, refractionAmount = 24.dp, defaultShadow = false),

    /** Panel melayang: blur 12 dp + lensa 18/28 dp (popover, kartu kaca besar). */
    Panel(blur = 12.dp, refractionHeight = 18.dp, refractionAmount = 28.dp, defaultShadow = true),

    /** Bottom sheet kaca: blur 16 dp + lensa tepi atas 20/24 dp. */
    Sheet(blur = 16.dp, refractionHeight = 20.dp, refractionAmount = 24.dp, defaultShadow = true),
}

/**
 * Backdrop untuk komponen kaca: mirror halaman aktif bila tersedia; jika tidak (di dalam
 * mirror source, bottom sheet, dialog, atau layar tanpa mirror) memakai CanvasBackdrop Kyant0
 * berwarna latar yang sesuai sehingga drawBackdrop tetap bekerja tanpa self-inclusion.
 */
@Composable
internal fun rememberGlassBackdrop(fallbackColor: Color): Backdrop {
    val page = LocalDiqotPageMirror.current
    val draw: DrawScope.() -> Unit = remember(fallbackColor) {
        { drawRect(fallbackColor) }
    }
    val canvas = rememberCanvasBackdrop(draw)
    return page ?: canvas
}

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
 * Permukaan kaca Liquid Glass (Kyant0/AndroidLiquidGlass Backdrop).
 * Selalu memakai `drawBackdrop` dengan [DiqotGlassRecipe]; jika tidak ada mirror halaman,
 * latar diambil dari CanvasBackdrop berwarna [LocalDiqotGlassFallback] / `colors.canvas`.
 * - [interactiveHighlight] tidak null: deformasi tekan/geser + kilau interaktif LiquidButton.
 * - [innerShadow] dipakai bila pemanggil butuh inner shadow (mis. kartu kaca).
 * - Flag efek (`blur`, `lens`, `chromatic`, `highlight`, `rich`) dari `LocalDiqotEffects` selalu dihormati.
 */
@Composable
fun DiqotGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape,
    contentAlignment: Alignment = Alignment.TopStart,
    recipe: DiqotGlassRecipe = DiqotGlassRecipe.Control,
    interactiveHighlight: InteractiveHighlight? = null,
    highlight: (() -> Highlight?)? = DefaultHighlight,
    shadow: (() -> Shadow?)? = if (recipe.defaultShadow) DefaultShadow else NoShadow,
    innerShadow: (() -> InnerShadow?)? = NoInnerShadow,
    surfaceColor: Color? = null,
    onDrawSurface: (DrawScope.() -> Unit)? = null,
    onDrawFront: (DrawScope.() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = DiqotTheme.colors
    val fx = LocalDiqotEffects.current
    val interactive = if (fx.highlight) interactiveHighlight else null
    val effectiveHighlight: (() -> Highlight?)? = if (fx.highlight) highlight else null
    val defaultSurface = surfaceColor ?: colors.glassPane
    val drawSurface = remember(defaultSurface, onDrawSurface) {
        onDrawSurface ?: { drawRect(defaultSurface) }
    }
    val fallbackColor = LocalDiqotGlassFallback.current.takeIf { it.isSpecified } ?: colors.canvas
    val backdrop = rememberGlassBackdrop(fallbackColor)

    var m = modifier.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            if (fx.rich) vibrancy()
            if (fx.blur) blur(recipe.blur.toPx())
            if (fx.lens) {
                lens(
                    recipe.refractionHeight.toPx(),
                    recipe.refractionAmount.toPx(),
                    chromaticAberration = fx.chromatic,
                )
            }
        },
        highlight = effectiveHighlight,
        shadow = if (fx.rich) shadow else null,
        innerShadow = if (fx.rich) innerShadow else null,
        layerBlock = interactive?.let { liquidDeformBlock(it) },
        onDrawSurface = drawSurface,
        onDrawFront = onDrawFront,
    )
    if (interactive != null) {
        m = m
            .then(interactive.modifier)
            .then(interactive.gestureModifier)
    }
    Box(modifier = m, contentAlignment = contentAlignment, content = content)
}
