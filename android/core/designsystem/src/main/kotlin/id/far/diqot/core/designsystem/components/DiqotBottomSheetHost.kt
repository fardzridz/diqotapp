package id.far.diqot.core.designsystem.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.ExperimentalAnimationSpecApi
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Satu sheet aktif yang dirender host kaca di akar aplikasi (di atas mirror halaman). */
class DiqotBottomSheetEntry(
    val key: Any,
    val scrollable: () -> Boolean,
    val onDismissRequest: () -> Unit,
    val content: @Composable ColumnScope.() -> Unit,
)

/** Status host bottom sheet kaca: satu sheet aktif pada satu waktu. */
@Stable
class DiqotBottomSheetHostState {
    var entry by mutableStateOf<DiqotBottomSheetEntry?>(null)
        private set
    var visible by mutableStateOf(false)
        private set

    /** True selama sheet masih dirender (termasuk animasi tutup). */
    val isActive: Boolean
        get() = entry != null

    fun show(entry: DiqotBottomSheetEntry) {
        if (this.entry !== entry) this.entry = entry
        visible = true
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

val LocalDiqotBottomSheetHost = staticCompositionLocalOf<DiqotBottomSheetHostState?> { null }

/**
 * Host bottom sheet kaca Liquid Glass (Backdrop Kyant0). Dirender sebagai lapisan
 * overlay di dalam jendela yang sama dengan halaman (di luar mirror source), memakai
 * [backdrop] halaman untuk blur, refraksi lensa, vibrancy, dan highlight kaca asli.
 *
 * Perilaku: slide-up spring, scrim gelap yang bisa diketuk, back untuk menutup,
 * tarik handle ke bawah untuk menutup, serta inset navigation bar / keyboard.
 */
@OptIn(ExperimentalAnimationSpecApi::class)
@Composable
fun DiqotBottomSheetHost(
    state: DiqotBottomSheetHostState,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val entry = state.entry
    val visible = state.visible

    BackHandler(enabled = entry != null && visible) { state.dismiss() }

    val current = entry ?: return
    val fx = LocalDiqotEffects.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val transitionState = remember(current.key) { MutableTransitionState(false) }
    transitionState.targetState = visible
    val transition = rememberTransition(transitionState, label = "bottom_sheet")
    val slideProgress = transition.animateFloat(
        transitionSpec = {
            if (targetState) spring(dampingRatio = 0.86f, stiffness = 360f)
            else spring(dampingRatio = 1f, stiffness = 430f)
        },
        label = "sheet_slide",
    ) { if (it) 1f else 0f }
    val scrimProgress = transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(durationMillis = 220, easing = FastOutSlowInEasing)
            else tween(durationMillis = 180, easing = FastOutLinearInEasing)
        },
        label = "sheet_scrim",
    ) { if (it) 1f else 0f }

    // Lepas entri setelah animasi tutup benar-benar selesai.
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

    var dragY by remember(current.key) { mutableFloatStateOf(0f) }
    var sheetHeightPx by remember(current.key) { mutableFloatStateOf(0f) }
    var settleJob by remember(current.key) { mutableStateOf<Job?>(null) }
    val dragState = rememberDraggableState { delta ->
        dragY = (dragY + delta).coerceAtLeast(0f)
    }
    val dismissThresholdPx = with(density) { 88.dp.toPx() }

    val recipe = DiqotGlassRecipe.Sheet
    val tintAlpha = when {
        !fx.blur || !fx.rich -> 0.96f
        colors.isDark -> 0.80f
        else -> 0.76f
    }
    val drawSurface: DrawScope.() -> Unit = remember(colors.surface, tintAlpha) {
        { drawRect(colors.surface.copy(alpha = tintAlpha)) }
    }
    val highlight: (() -> Highlight?)? = if (fx.highlight) {
        { Highlight.Default.copy(alpha = if (colors.isDark) 0.52f else 0.88f) }
    } else {
        null
    }
    val shadow: (() -> Shadow?)? = if (fx.rich) {
        {
            Shadow(
                radius = 24.dp,
                offset = DpOffset(0.dp, -6.dp),
                color = colors.shadow.copy(alpha = if (colors.isDark) 0.42f else 0.22f),
            )
        }
    } else {
        null
    }
    val innerShadow: (() -> InnerShadow?)? = if (fx.rich) {
        { InnerShadow(radius = 16.dp, alpha = if (colors.isDark) 0.30f else 0.16f) }
    } else {
        null
    }
    val sheetShape = DiqotShapes.Sheet
    val glassModifier = Modifier.drawBackdrop(
        backdrop = backdrop,
        shape = { sheetShape },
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
        highlight = highlight,
        shadow = shadow,
        innerShadow = innerShadow,
        onDrawSurface = drawSurface,
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxSheetHeight = maxHeight * 0.92f

        // Scrim + area tap untuk menutup; semua sentuhan ditahan agar tidak tembus ke halaman.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val fraction = if (sheetHeightPx > 0f) {
                        (dragY / sheetHeightPx).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val alpha = 0.34f * scrimProgress.value * (1f - fraction)
                    if (alpha > 0f) drawRect(colors.shadow.copy(alpha = alpha))
                }
                .pointerInput(current.key) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        var isTap = true
                        val slop = viewConfiguration.touchSlop
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                if (isTap) state.dismiss()
                                break
                            }
                            if ((change.position - down.position).getDistance() > slop) isTap = false
                            change.consume()
                        }
                    }
                },
        )

        // Panel kaca menempel bawah layar; slide-up spring + offset tarik handle.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .graphicsLayer {
                    translationY = (1f - slideProgress.value) * size.height + dragY
                },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { sheetHeightPx = it.height.toFloat() }
                    .then(glassModifier)
                    .pointerInput(current.key) {
                        // Tahan sentuhan di area panel agar tidak jatuh ke scrim (tutup).
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent()
                            }
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Lg),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .draggable(
                            state = dragState,
                            orientation = Orientation.Vertical,
                            onDragStarted = {
                                settleJob?.cancel()
                                settleJob = null
                            },
                            onDragStopped = { velocity ->
                                settleJob?.cancel()
                                val threshold = maxOf(dismissThresholdPx, sheetHeightPx * 0.22f)
                                if (dragY > threshold || velocity > 1000f) {
                                    state.dismiss()
                                } else {
                                    settleJob = scope.launch {
                                        animate(
                                            initialValue = dragY,
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = 0.9f,
                                                stiffness = 520f,
                                            ),
                                        ) { value, _ ->
                                            dragY = value
                                        }
                                    }
                                }
                            },
                        )
                        .padding(top = DiqotSpacing.Md, bottom = DiqotSpacing.Xs),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 4.dp)
                            .clip(DiqotShapes.Pill)
                            .background(colors.textTertiary.copy(alpha = 0.45f)),
                    )
                }

                CompositionLocalProvider(
                    LocalDiqotPageMirror provides null,
                    LocalDiqotGlassFallback provides colors.surface,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (current.scrollable()) {
                                    Modifier.verticalScroll(rememberScrollState())
                                } else {
                                    Modifier
                                },
                            )
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(
                                start = DiqotSpacing.ScreenMargin,
                                end = DiqotSpacing.ScreenMargin,
                                top = DiqotSpacing.Xs,
                                bottom = DiqotSpacing.Xxl,
                            ),
                        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Lg),
                        content = current.content,
                    )
                }
            }
        }
    }
}
