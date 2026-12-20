package id.farfajr.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.ExperimentalAnimationSpecApi
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.keyframesWithSpline
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.LocalFarFajrPageMirror
import id.farfajr.core.designsystem.components.rememberHapticTick
import kotlin.math.roundToInt

/** Satu popover aktif yang dirender host di akar layar Pengaturan (di atas mirror halaman). */
internal class SettingsPopoverEntry(
    val key: Any,
    val anchorBounds: Rect,
    val width: Dp,
    val onDismissRequest: () -> Unit,
    val content: @Composable ColumnScope.() -> Unit,
)

/** Status host popover: hanya satu popover terbuka pada satu waktu. */
@Stable
internal class SettingsPopoverHostState {
    var entry by mutableStateOf<SettingsPopoverEntry?>(null)
        private set
    var visible by mutableStateOf(false)
        private set

    fun show(entry: SettingsPopoverEntry) {
        this.entry = entry
        visible = true
    }

    fun hide(key: Any) {
        if (entry?.key == key) visible = false
    }

    fun release(key: Any) {
        if (entry?.key == key) visible = false
    }

    fun clear(key: Any) {
        if (entry?.key == key && !visible) entry = null
    }

    fun dismiss() {
        val current = entry ?: return
        if (!visible) return
        visible = false
        current.onDismissRequest()
    }
}

internal val LocalSettingsPopoverHost = staticCompositionLocalOf<SettingsPopoverHostState?> { null }

/**
 * Host overlay popover di dalam jendela yang sama dengan halaman Pengaturan.
 * Dirender sebagai sibling di luar `.farFajrMirrorSource(pageMirror)` dan diberi
 * `LocalFarFajrPageMirror` sehingga `drawBackdrop` bisa memburamkan, merefraksi, dan
 * mewarnai konten halaman tepat di belakang popover (Liquid Glass asli, bukan sekadar
 * kartu translusen). Posisi dihitung dari bounds pemicu di root + ukuran konten popover;
 * transformOrigin mengikuti titik pemicu, termasuk saat popover membalik ke atas.
 */
@OptIn(ExperimentalAnimationSpecApi::class)
@Composable
internal fun SettingsPopoverHost(
    state: SettingsPopoverHostState,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val backdrop = LocalFarFajrPageMirror.current
    val density = LocalDensity.current
    val entry = state.entry
    val visible = state.visible

    BackHandler(enabled = entry != null && visible) { state.dismiss() }

    val current = entry ?: return

    // State transisi dibuat ulang per entri dan selalu mulai dari `false` agar animasi masuk
    // (mekar dari tombol) pasti berjalan dari nilai awal, bukan langsung snap ke target.
    val transitionState = remember(current.key) { MutableTransitionState(false) }
    transitionState.targetState = visible
    val transition = rememberTransition(transitionState, label = "settings_popover")

    // Motion mengacu frame-by-frame HyperOS: lebar/konten di-scale 0,745 -> 1,0 dan tinggi
    // 44 dp -> penuh (spring lebih lambat), gelombang offset turun-naik lewat spline, lalu
    // swell halus 1,012 -> 1,0 di layer terluar (tanpa remeasure/redraw kaca).
    val widthProgressState = transition.animateFloat(
        transitionSpec = {
            if (targetState) spring(dampingRatio = 0.78f, stiffness = 340f)
            else spring(dampingRatio = 0.86f, stiffness = 420f)
        },
        label = "popover_width",
    ) { if (it) 1f else 0f }
    val heightProgressState = transition.animateFloat(
        transitionSpec = {
            if (targetState) spring(dampingRatio = 0.76f, stiffness = 310f)
            else spring(dampingRatio = 0.82f, stiffness = 380f)
        },
        label = "popover_height",
    ) { if (it) 1f else 0f }
    val bounceState = transition.animateFloat(
        transitionSpec = {
            if (targetState) {
                keyframes {
                    durationMillis = 440
                    1.012f at 360 using FastOutSlowInEasing
                    1f at 440 using FastOutSlowInEasing
                }
            } else {
                tween(durationMillis = 180)
            }
        },
        label = "popover_bounce",
    ) { if (it) 1f else 0.99f }
    val containerAlphaState = transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(durationMillis = 70, easing = LinearEasing)
            else tween(durationMillis = 140, delayMillis = 130, easing = FastOutLinearInEasing)
        },
        label = "popover_container_alpha",
    ) { if (it) 1f else 0f }
    val contentAlphaState = transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(durationMillis = 140, delayMillis = 55, easing = LinearOutSlowInEasing)
            else tween(durationMillis = 160, delayMillis = 30, easing = FastOutLinearInEasing)
        },
        label = "popover_content_alpha",
    ) { if (it) 1f else 0f }
    val contentBlurState = transition.animateDp(
        transitionSpec = {
            if (targetState) tween(durationMillis = 110)
            else tween(durationMillis = 200, easing = FastOutSlowInEasing)
        },
        label = "popover_content_blur",
    ) { if (it) 0.dp else 12.dp }
    val offsetState = transition.animateFloat(
        transitionSpec = {
            if (targetState) {
                // o: 1 -> 0; gelombang w = 4·o·(1−o): 0 -> +1 (turun maks) -> −0,09 -> 0.
                keyframesWithSpline {
                    durationMillis = 440
                    1.0f at 0
                    0.5f at 190
                    -0.0225f at 380
                    0.0f at 440
                }
            } else {
                spring(dampingRatio = 0.84f, stiffness = 420f)
            }
        },
        label = "popover_offset",
    ) { if (it) 0f else 1f }
    val scrimState = transition.animateFloat(
        transitionSpec = { tween(durationMillis = if (targetState) 160 else 220) },
        label = "popover_scrim",
    ) { if (it) 1f else 0f }

    // Lepas entri hanya setelah seluruh transisi benar-benar selesai & kembali ke state tertutup.
    LaunchedEffect(
        current.key,
        transitionState.isIdle,
        transitionState.currentState,
        transitionState.targetState,
    ) {
        if (transitionState.isIdle && !transitionState.currentState && !transitionState.targetState) {
            state.clear(current.key)
        }
    }

    var hostOrigin by remember { mutableStateOf(Offset.Zero) }
    val pivotXState = remember(current.key) { mutableStateOf(0.88f) }
    val pivotYState = remember(current.key) { mutableStateOf(0.14f) }
    val waveAmpState = remember(current.key) { mutableStateOf(0f) }
    val opensAboveState = remember(current.key) { mutableStateOf(false) }

    val edgePx = with(density) { 16.dp.toPx() }
    val safeGapPx = with(density) { 2.dp.toPx() }
    val rightInsetPx = with(density) { 12.dp.toPx() }
    val pivotInsetPx = with(density) { 23.dp.toPx() }
    val safeTopPx = maxOf(edgePx, WindowInsets.statusBars.getTop(density) + safeGapPx)
    val safeBottomPx = maxOf(edgePx, WindowInsets.navigationBars.getBottom(density) + safeGapPx)

    // Bentuk kaca dasar statis (kartu penuh 20 dp); morph pill -> kartu dilakukan klip layer
    // di SettingsPopoverFrame sehingga node drawBackdrop yang berat tidak di-resize per frame.
    val cardShape = RoundedCornerShape(PopoverCardCorner)
    val shadowColor = Color.Black.copy(alpha = if (colors.isDark) 0.46f else 0.20f)
    val rimColor = colors.onHero.copy(alpha = if (colors.isDark) 0.18f else 0.50f)
    val glassSurface: DrawScope.() -> Unit = remember(colors.surface, colors.isDark) {
        {
            drawRect(
                colors.surface.copy(alpha = if (colors.isDark) 0.68f else 0.54f),
            )
        }
    }
    val glassModifier: Modifier = if (backdrop != null) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { cardShape },
            effects = {
                vibrancy()
                blur(12.dp.toPx())
                lens(18.dp.toPx(), 28.dp.toPx(), chromaticAberration = true)
            },
            highlight = {
                Highlight.Default.copy(alpha = if (colors.isDark) 0.55f else 0.90f)
            },
            shadow = null,
            innerShadow = {
                InnerShadow(
                    radius = 12.dp,
                    alpha = if (colors.isDark) 0.34f else 0.20f,
                )
            },
            onDrawSurface = glassSurface,
        )
    } else {
        Modifier
            .clip(cardShape)
            .background(colors.surface.copy(alpha = if (colors.isDark) 0.94f else 0.92f))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { hostOrigin = it.positionInRoot() },
    ) {
        // Scrim tipis yang menangkap tap di luar popover (sekaligus menahan gulir halaman).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val alpha = scrimState.value
                    if (alpha > 0f) drawRect(Color.Black.copy(alpha = 0.10f * alpha))
                }
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClick = { state.dismiss() },
                ),
        )

        Box(
            modifier = Modifier
                .layout { measurable, constraints ->
                    val hostWidth = constraints.maxWidth
                    val hostHeight = constraints.maxHeight
                    val maxPopupWidth = (hostWidth - edgePx * 2f).roundToInt().coerceAtLeast(1)
                    val popupWidth = current.width.roundToPx().coerceIn(1, maxPopupWidth)
                    val maxPopupHeight =
                        (hostHeight - safeTopPx - safeBottomPx).roundToInt().coerceAtLeast(1)
                    val placeable = measurable.measure(
                        Constraints(
                            minWidth = popupWidth,
                            maxWidth = popupWidth,
                            minHeight = 0,
                            maxHeight = maxPopupHeight,
                        ),
                    )
                    val hostW = hostWidth.toFloat()
                    val hostH = hostHeight.toFloat()
                    val anchor = current.anchorBounds.translate(-hostOrigin.x, -hostOrigin.y)
                    // Referensi HyperOS: tepi kanan popover sejajar tepi kanan ikon unfold,
                    // tepi atas (buka bawah) menimpa 70% bawah baris pemicu — bukan di bawahnya.
                    val anchorRight = anchor.right - rightInsetPx
                    val maxX = (hostW - placeable.width - edgePx).coerceAtLeast(edgePx)
                    val x = (anchorRight - placeable.width).coerceIn(edgePx, maxX)
                    val below = anchor.top + anchor.height * 0.30f
                    val above = anchor.bottom - anchor.height * 0.30f - placeable.height
                    val maxY = (hostH - safeBottomPx - placeable.height).coerceAtLeast(safeTopPx)
                    val fitsBelow = below <= maxY
                    val fitsAbove = above >= safeTopPx
                    // Buka di bawah bila muat; jika tidak, flip ke atas bila muat; jika keduanya
                    // tidak muat pilih sisi dengan ruang lebih lega.
                    val opensAbove = when {
                        fitsBelow -> false
                        fitsAbove -> true
                        else -> (anchor.top - safeTopPx) > (hostH - safeBottomPx - anchor.bottom)
                    }
                    val y = if (opensAbove) {
                        above.coerceAtLeast(safeTopPx)
                    } else {
                        below.coerceAtMost(maxY)
                    }
                    opensAboveState.value = opensAbove
                    // Pivot skala: 23 dp kiri dari tepi kanan popover, 70% tinggi baris dari
                    // tepi atas (buka bawah) atau cerminannya (flip atas).
                    pivotXState.value = if (placeable.width > 0) {
                        (((anchorRight - pivotInsetPx) - x) / placeable.width).coerceIn(0.05f, 0.98f)
                    } else {
                        0.88f
                    }
                    val pivotRatio = if (placeable.height > 0) {
                        (anchor.height * 0.70f) / placeable.height
                    } else {
                        0.14f
                    }
                    pivotYState.value = (if (opensAbove) 1f - pivotRatio else pivotRatio)
                        .coerceIn(0.04f, 0.96f)
                    waveAmpState.value = anchor.height * 0.18f
                    layout(hostWidth, hostHeight) {
                        placeable.place(x.roundToInt(), y.roundToInt())
                    }
                }
                .pointerInput(Unit) {
                    // Menahan tap di area kosong kartu agar tidak diteruskan ke scrim.
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent()
                        }
                    }
                },
        ) {
            SettingsPopoverFrame(
                widthProgress = widthProgressState,
                heightProgress = heightProgressState,
                bounceScale = bounceState,
                wave = offsetState,
                waveAmp = waveAmpState,
                pivotXFraction = pivotXState,
                pivotYFraction = pivotYState,
                expandAbove = opensAboveState,
                containerAlpha = containerAlphaState,
                contentAlpha = contentAlphaState,
                contentBlur = contentBlurState,
                shadowColor = shadowColor,
                rimColor = rimColor,
                glassModifier = glassModifier,
                content = current.content,
            )
        }
    }
}

/**
 * Mendaftarkan popover ke host di akar Pengaturan. Tidak menggambar apa pun di tempat
 * pemanggilan; seluruh tampilan kaca, posisi, dan animasi ditangani [SettingsPopoverHost]
 * agar bisa memakai mirror halaman (`drawBackdrop`) tanpa self-inclusion.
 */
@Composable
internal fun SettingsPopoverMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    anchorBounds: Rect,
    width: Dp = 224.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val host = LocalSettingsPopoverHost.current ?: return
    val key = remember { Any() }
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val entry = SettingsPopoverEntry(
        key = key,
        anchorBounds = anchorBounds,
        width = width,
        onDismissRequest = { currentOnDismiss() },
        content = content,
    )
    SideEffect {
        if (expanded) host.show(entry) else host.hide(key)
    }
    DisposableEffect(key) {
        onDispose { host.release(key) }
    }
}

/** Satu baris opsi di dalam popover menu (judul + deskripsi opsional + centang bila terpilih). */
@Composable
internal fun SettingsPopoverItem(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    val hasDescription = !description.isNullOrBlank()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) {
                haptic()
                onClick()
            }
            .padding(
                start = 18.dp,
                end = 18.dp,
                top = if (hasDescription) 10.dp else 13.dp,
                bottom = if (hasDescription) 10.dp else 13.dp,
            ),
        verticalAlignment = if (hasDescription) Alignment.Top else Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(22.dp)
                .padding(top = if (hasDescription) 2.dp else 0.dp),
        ) {
            if (selected) {
                Icon(
                    imageVector = FarFajrIcons.Check,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = if (hasDescription) 17.sp else 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = if (selected) FontWeight.W600 else FontWeight.W400,
                ),
                color = colors.textPrimary,
            )
            if (hasDescription) {
                Text(
                    text = description.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.W400,
                    ),
                    color = colors.textSecondary,
                )
            }
        }
    }
}
