package id.farfajr.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.utils.DampedDragAnimation
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import kotlinx.coroutines.flow.collectLatest

/**
 * Backdrop untuk kontrol liquid: mirror halaman aktif bila ada; jika tidak (di dalam
 * LazyColumn Pengaturan, bottom sheet, atau layar tanpa mirror) pakai kanvas warna
 * permukaan agar efek lensa kaca tetap bekerja tanpa koordinat yang salah.
 */
@Composable
internal fun rememberControlBackdrop(surfaceColor: Color): Backdrop {
    val fallbackDraw: DrawScope.() -> Unit = remember(surfaceColor) {
        { drawRect(surfaceColor) }
    }
    val fallback = rememberCanvasBackdrop(fallbackDraw)
    return LocalFarFajrPageMirror.current ?: fallback
}

/**
 * LiquidToggle — port dari Kyant0/AndroidLiquidGlass (Apache-2.0),
 * `catalog/components/LiquidToggle.kt`:
 * - track kapsul 64 x 28 dp (trackColor #787878 20% / #787880 36% → switchOn saat aktif);
 * - knob kaca 40 x 24 dp yang bisa diketuk & digeser, membesar 1,5x saat ditekan dan
 *   berubah menjadi lensa kromatik (`lens(5/10 dp, chromaticAberration = true)`) di atas
 *   refraksi track (`rememberBackdrop` + `rememberCombinedBackdrop`), `DampedDragAnimation`,
 *   Highlight.Ambient, Shadow, InnerShadow.
 * Area sentuh diperluas ke 68 x 48 dp dan seluruh permukaan track dapat disentuh/digeser.
 */
@Composable
fun FarFajrSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = FarFajrTheme.colors
    val fx = LocalFarFajrEffects.current
    val haptic = rememberHapticTick()
    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val dragWidth = with(density) { 20.dp.toPx() }
    val accentColor = colors.switchOn
    val trackColor = colors.liquidTrack
    val backdrop = rememberControlBackdrop(colors.surface)
    val trackBackdrop = rememberLayerBackdrop()
    val capsule = remember { RoundedCornerShape(percent = 50) }
    val animationScope = rememberCoroutineScope()

    var didDrag by remember { mutableStateOf(false) }
    var fraction by remember { mutableFloatStateOf(if (checked) 1f else 0f) }
    val checkedState = rememberUpdatedState(checked)
    val onSelectState = rememberUpdatedState(onCheckedChange)
    val enabledState = rememberUpdatedState(enabled)

    val dampedDragAnimation = remember(animationScope) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = fraction,
            valueRange = 0f..1f,
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 1.5f,
            onDragStarted = {},
            onDragStopped = {
                if (!enabledState.value) {
                    fraction = if (checkedState.value) 1f else 0f
                    didDrag = false
                } else {
                    val next = if (didDrag) {
                        didDrag = false
                        if (targetValue >= 0.5f) 1f else 0f
                    } else {
                        if (checkedState.value) 0f else 1f
                    }
                    val nextChecked = next == 1f
                    fraction = next
                    if (nextChecked != checkedState.value) {
                        haptic()
                        onSelectState.value(nextChecked)
                    }
                }
            },
            onDrag = { _, dragAmount ->
                if (enabledState.value) {
                    if (!didDrag) didDrag = dragAmount.x != 0f
                    val delta = dragAmount.x / dragWidth
                    fraction = if (isLtr) {
                        (fraction + delta).fastCoerceIn(0f, 1f)
                    } else {
                        (fraction - delta).fastCoerceIn(0f, 1f)
                    }
                }
            },
        )
    }
    LaunchedEffect(dampedDragAnimation) {
        snapshotFlow { fraction }
            .collectLatest { value -> dampedDragAnimation.updateValue(value) }
    }
    LaunchedEffect(dampedDragAnimation) {
        snapshotFlow { checkedState.value }
            .collectLatest { isSelected ->
                val target = if (isSelected) 1f else 0f
                if (target != fraction) {
                    fraction = target
                    dampedDragAnimation.animateToValue(target)
                }
            }
    }

    Box(
        modifier = modifier
            .size(width = 68.dp, height = FarFajrSpacing.TouchTargetMin)
            .then(if (enabled) dampedDragAnimation.modifier else Modifier)
            .alpha(if (enabled) 1f else 0.45f)
            .semantics {
                role = Role.Switch
                toggleableState = ToggleableState(checkedState.value)
                stateDescription = if (checkedState.value) "Aktif" else "Nonaktif"
                onClick {
                    if (enabledState.value) {
                        haptic()
                        onSelectState.value(!checkedState.value)
                    }
                    true
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(width = 64.dp, height = 28.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            // Track: direkam sebagai layerBackdrop agar bisa direfraksi oleh knob kaca.
            Box(
                modifier = Modifier
                    .layerBackdrop(trackBackdrop)
                    .clip(capsule)
                    .drawBehind {
                        val value = dampedDragAnimation.value
                        drawRect(lerp(trackColor, accentColor, value))
                    }
                    .size(width = 64.dp, height = 28.dp),
            )

            // Knob kaca LiquidToggle.
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val value = dampedDragAnimation.value
                        val padding = 2.dp.toPx()
                        translationX = if (isLtr) {
                            lerp(padding, padding + dragWidth, value)
                        } else {
                            lerp(-padding, -(padding + dragWidth), value)
                        }
                    }
                    .drawBackdrop(
                        backdrop = rememberCombinedBackdrop(
                            backdrop,
                            rememberBackdrop(trackBackdrop) { drawBackdrop ->
                                val progress = dampedDragAnimation.pressProgress
                                val scaleX = lerp(2f / 3f, 0.75f, progress)
                                val scaleY = lerp(0f, 0.75f, progress)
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
                                    5.dp.toPx() * progress,
                                    10.dp.toPx() * progress,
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
                        shadow = {
                            Shadow(
                                radius = 4.dp,
                                color = Color.Black.copy(alpha = 0.05f),
                            )
                        },
                        innerShadow = {
                            val progress = dampedDragAnimation.pressProgress
                            InnerShadow(
                                radius = 4.dp * progress,
                                alpha = progress,
                            )
                        },
                        layerBlock = {
                            scaleX = dampedDragAnimation.scaleX
                            scaleY = dampedDragAnimation.scaleY
                            val velocity = dampedDragAnimation.velocity / 50f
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
