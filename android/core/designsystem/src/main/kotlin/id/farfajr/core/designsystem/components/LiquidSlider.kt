package id.farfajr.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.utils.DampedDragAnimation
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import id.farfajr.core.designsystem.FarFajrShapes
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import kotlinx.coroutines.flow.collectLatest

/**
 * LiquidSlider — port dari Kyant0/AndroidLiquidGlass (Apache-2.0),
 * `catalog/components/LiquidSlider.kt`:
 * - track kapsul 6 dp (`liquidTrack`) dengan isi aksen lime yang mengikuti nilai;
 * - knob kaca 40 x 24 dp yang bisa digeser (DampedDragAnimation, membesar 1,5x saat ditekan,
 *   lensa kromatik `lens(10/14 dp, chromaticAberration = true)`, Highlight.Ambient, Shadow,
 *   InnerShadow), serta ketuk track untuk melompat ke posisi.
 * Kompatibel dengan pemanggil FarFajrSlider sebelumnya (termasuk [onValueChangeFinished]).
 */
@Composable
fun FarFajrSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val rangeStart = valueRange.start
    val rangeEnd = valueRange.endInclusive
    val rangeSpan = (rangeEnd - rangeStart).coerceAtLeast(0.0001f)
    val fx = LocalFarFajrEffects.current
    val accentColor = colors.accent
    val trackColor = colors.liquidTrack
    val backdrop = rememberControlBackdrop(colors.surface)
    val trackBackdrop = rememberLayerBackdrop()
    val capsule = remember { FarFajrShapes.Pill }
    val animationScope = rememberCoroutineScope()
    val trackWidthRef = remember { intArrayOf(0) }

    var didDrag by remember { mutableStateOf(false) }
    val valueState = rememberUpdatedState(value)
    val onValueChangeState = rememberUpdatedState(onValueChange)
    val onFinishedState = rememberUpdatedState(onValueChangeFinished)
    val enabledState = rememberUpdatedState(enabled)

    val dampedDragAnimation = remember(animationScope) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = value.coerceIn(valueRange),
            valueRange = valueRange,
            visibilityThreshold = 0.001f * rangeSpan,
            initialScale = 1f,
            pressedScale = 1.5f,
            onDragStarted = {},
            onDragStopped = {
                if (didDrag) {
                    didDrag = false
                    if (enabledState.value) {
                        onValueChangeState.value(targetValue)
                        onFinishedState.value?.invoke()
                        haptic()
                    }
                }
            },
            onDrag = { _, dragAmount ->
                val trackWidth = trackWidthRef[0]
                if (enabledState.value && trackWidth > 0) {
                    if (!didDrag) didDrag = dragAmount.x != 0f
                    val delta = rangeSpan * (dragAmount.x / trackWidth)
                    val next = if (isLtr) {
                        (targetValue + delta).fastCoerceIn(rangeStart, rangeEnd)
                    } else {
                        (targetValue - delta).fastCoerceIn(rangeStart, rangeEnd)
                    }
                    onValueChangeState.value(next)
                }
            },
        )
    }
    LaunchedEffect(dampedDragAnimation) {
        snapshotFlow { valueState.value }
            .collectLatest { newValue ->
                if (dampedDragAnimation.targetValue != newValue) {
                    dampedDragAnimation.updateValue(newValue)
                }
            }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = FarFajrSpacing.TouchTargetMin)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(valueState.value, valueRange)
                setProgress { target ->
                    if (!enabledState.value) {
                        false
                    } else {
                        val coerced = target.coerceIn(valueRange)
                        dampedDragAnimation.animateToValue(coerced)
                        onValueChangeState.value(coerced)
                        onFinishedState.value?.invoke()
                        true
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val trackWidth = constraints.maxWidth
        trackWidthRef[0] = trackWidth

        // Area ketuk di belakang knob: ketuk track untuk lompat ke nilai posisi jari.
        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(trackWidth, enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { position ->
                        val fraction = (position.x / trackWidth).fastCoerceIn(0f, 1f)
                        val target = if (isLtr) {
                            rangeStart + (rangeEnd - rangeStart) * fraction
                        } else {
                            rangeEnd - (rangeEnd - rangeStart) * fraction
                        }
                        haptic()
                        dampedDragAnimation.animateToValue(target)
                        onValueChangeState.value(target)
                        onFinishedState.value?.invoke()
                    }
                },
        )

        // Track + isi aksen; direkam sebagai layerBackdrop untuk refraksi knob.
        Box(Modifier.layerBackdrop(trackBackdrop)) {
            Box(
                modifier = Modifier
                    .clip(capsule)
                    .alpha(if (enabled) 1f else 0.5f)
                    .background(trackColor)
                    .height(6.dp)
                    .fillMaxWidth(),
            )
            Box(
                modifier = Modifier
                    .clip(capsule)
                    .alpha(if (enabled) 1f else 0.5f)
                    .background(accentColor)
                    .height(6.dp)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val width = (constraints.maxWidth * dampedDragAnimation.progress.coerceIn(0f, 1f))
                            .fastRoundToInt()
                        layout(width, placeable.height) {
                            placeable.place(0, 0)
                        }
                    },
            )
        }

        // Knob kaca LiquidSlider (area sentuh 40 x 44 dp, visual 40 x 24 dp).
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX =
                        (-size.width / 2f + trackWidth * dampedDragAnimation.progress)
                            .fastCoerceIn(-size.width / 4f, trackWidth - size.width * 3f / 4f) *
                            if (isLtr) 1f else -1f
                }
                .then(if (enabled) dampedDragAnimation.modifier else Modifier)
                .size(width = 40.dp, height = 44.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .drawBackdrop(
                        backdrop = rememberCombinedBackdrop(
                            backdrop,
                            rememberBackdrop(trackBackdrop) { drawBackdrop ->
                                val progress = dampedDragAnimation.pressProgress
                                val scaleX = lerp(2f / 3f, 1f, progress)
                                val scaleY = lerp(0f, 1f, progress)
                                scale(scaleX, scaleY) {
                                    drawBackdrop()
                                }
                            },
                        ),
                        shape = { capsule },
                        effects = {
                            val progress = dampedDragAnimation.pressProgress
                            if (fx.blur) blur(8.dp.toPx() * (1f - progress))
                            if (fx.lens) {
                                lens(
                                    10.dp.toPx() * progress,
                                    14.dp.toPx() * progress,
                                    chromaticAberration = fx.chromatic,
                                )
                            }
                        },
                        highlight = if (fx.highlight) {
                            {
                                val progress = dampedDragAnimation.pressProgress
                                Highlight.Ambient.copy(
                                    width = Highlight.Ambient.width / 1.5f,
                                    blurRadius = Highlight.Ambient.blurRadius / 1.5f,
                                    alpha = progress,
                                )
                            }
                        } else {
                            null
                        },
                        shadow = if (fx.rich) {
                            {
                                Shadow(
                                    radius = 4.dp,
                                    color = colors.shadow.copy(alpha = 0.06f),
                                )
                            }
                        } else {
                            null
                        },
                        innerShadow = if (fx.rich) {
                            {
                                val progress = dampedDragAnimation.pressProgress
                                InnerShadow(
                                    radius = 4.dp * progress,
                                    alpha = progress,
                                )
                            }
                        } else {
                            null
                        },
                        layerBlock = {
                            scaleX = dampedDragAnimation.scaleX
                            scaleY = dampedDragAnimation.scaleY
                            val velocity = dampedDragAnimation.velocity / 10f
                            scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                            scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                        },
                        onDrawSurface = {
                            val progress = dampedDragAnimation.pressProgress
                            drawRect(Color.White.copy(alpha = 1f - progress))
                        },
                    )
                    .size(width = 40.dp, height = 24.dp),
            )
        }
    }
}
