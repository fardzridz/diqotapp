package id.far.diqot.core.designsystem.components

import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.utils.DampedDragAnimation
import com.kyant.backdrop.catalog.utils.InteractiveHighlight
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotTheme
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/**
 * Pill tab Liquid Glass asli Kyant0 (port LiquidBottomTabs): kapsul aktif bisa ditekan &
 * digeser dengan DampedDragAnimation, lensa kromatik saat ditekan, highlight interaktif,
 * serta lapisan tab ber-tint tersembunyi sebagai sumber refraksi kapsul.
 * [enabled] = false mencabut semua pointer input (dipakai untuk lapisan yang sedang memudar).
 */
@Composable
internal fun LiquidTabs(
    items: List<DiqotNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    labelMode: DiqotTabLabelMode = DiqotTabLabelMode.All,
    enabled: Boolean = true,
) {
    if (items.isEmpty()) return
    val colors = DiqotTheme.colors
    val fx = LocalDiqotEffects.current
    val accentColor = colors.primary
    val containerColor = colors.glassNav
    val hapticTick = rememberHapticTick()
    val tabsCount = items.size
    val safeSelected = selectedIndex.coerceIn(0, tabsCount - 1)
    val tabsBackdrop = rememberLayerBackdrop()
    val capsule = remember { DiqotShapes.Pill }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val tabWidth = with(density) {
            (constraints.maxWidth.toFloat() - 8f.dp.toPx()) / tabsCount
        }

        val offsetAnimation = remember { androidx.compose.animation.core.Animatable(0f) }
        val panelOffset by remember(density) {
            derivedStateOf {
                val fraction = (offsetAnimation.value / constraints.maxWidth).fastCoerceIn(-1f, 1f)
                with(density) {
                    4f.dp.toPx() * fraction.sign * androidx.compose.animation.core.EaseOut.transform(abs(fraction))
                }
            }
        }

        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        var currentIndex by remember { mutableIntStateOf(safeSelected) }
        val tapCounts = remember(tabsCount) {
            mutableStateListOf<Int>().apply { repeat(tabsCount) { add(0) } }
        }

        val dampedDragAnimation = remember(animationScope, tabsCount) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = currentIndex.toFloat(),
                valueRange = 0f..(tabsCount - 1).coerceAtLeast(1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 78f / 56f,
                onDragStarted = { hapticTick() },
                onDragStopped = {
                    val targetIndex = targetValue.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                    currentIndex = targetIndex
                    animateToValue(targetIndex.toFloat())
                    animationScope.launch {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    }
                },
                onDrag = { _, dragAmount ->
                    updateValue(
                        (targetValue + dragAmount.x / tabWidth * if (isLtr) 1f else -1f)
                            .fastCoerceIn(0f, (tabsCount - 1).toFloat())
                    )
                    animationScope.launch {
                        offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                    }
                },
            )
        }

        // Efek kolektor berumur sepanjang komposisi LiquidTabs (juga saat lapisan belum aktif),
        // jadi nilai terbaru dibaca lewat State agar tidak tertahan pada komposisi pertama.
        val latestEnabled by rememberUpdatedState(enabled)
        val latestOnSelect by rememberUpdatedState(onSelect)
        LaunchedEffect(safeSelected) {
            if (currentIndex != safeSelected) currentIndex = safeSelected
        }
        LaunchedEffect(dampedDragAnimation) {
            snapshotFlow { currentIndex }
                .drop(1)
                .collectLatest { index ->
                    dampedDragAnimation.animateToValue(index.toFloat())
                    if (latestEnabled) {
                        latestOnSelect(index)
                        hapticTick()
                    }
                }
        }

        val activationFor: (Int) -> Float = { index ->
            (1f - abs(dampedDragAnimation.value - index)).fastCoerceIn(0f, 1f)
        }
        val interactiveHighlight = remember(animationScope) {
            InteractiveHighlight(
                animationScope = animationScope,
                position = { size, _ ->
                    Offset(
                        if (isLtr) (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset
                        else size.width - (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset,
                        size.height / 2f,
                    )
                },
            )
        }

        // 1) Pill kaca utama (resep Bar: vibrancy + blur 8 dp + lens 24/24 dp) berisi tab.
        val barRecipe = DiqotGlassRecipe.Bar
        Row(
            modifier = Modifier
                .graphicsLayer { translationX = panelOffset }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { capsule },
                    effects = {
                        if (fx.rich) vibrancy()
                        if (fx.blur) blur(barRecipe.blur.toPx())
                        if (fx.lens) {
                            lens(
                                barRecipe.refractionHeight.toPx(),
                                barRecipe.refractionAmount.toPx(),
                                chromaticAberration = fx.chromatic,
                            )
                        }
                    },
                    highlight = if (fx.highlight) ({ Highlight.Default }) else null,
                    layerBlock = {
                        val progress = if (enabled) dampedDragAnimation.pressProgress else 0f
                        val scale = lerp(1f, 1f + 16f.dp.toPx() / size.width, progress)
                        scaleX = scale
                        scaleY = scale
                    },
                    onDrawSurface = { drawRect(containerColor) },
                )
                .then(if (fx.highlight) interactiveHighlight.modifier else Modifier)
                .height(64.dp)
                .fillMaxWidth()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(capsule)
                        .then(
                            if (enabled) {
                                Modifier.clickable(
                                    interactionSource = null,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = {
                                        if (index < tapCounts.size) tapCounts[index] = tapCounts[index] + 1
                                        if (currentIndex != index) currentIndex = index
                                    },
                                )
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    NavTabVisual(
                        item = item,
                        activation = { activationFor(index) },
                        labelMode = labelMode,
                        // currentIndex berubah langsung saat diketuk/di-drag, sehingga animasi ikon
                        // berjalan bersamaan dengan transisi kapsul (bukan menunggu onSelect selesai).
                        selected = index == currentIndex,
                        tapCount = if (index < tapCounts.size) tapCounts[index] else 0,
                    )
                }
            }
        }

        // 2) Lapisan tab tersembunyi (tinted) sebagai sumber refraksi kapsul aktif.
        CompositionLocalProvider(
            LocalLiquidTabScale provides {
                lerp(1f, 1.2f, if (enabled) dampedDragAnimation.pressProgress else 0f)
            },
        ) {
            Row(
                modifier = Modifier
                    .clearAndSetSemantics {}
                    .graphicsLayer { alpha = 0f }
                    .layerBackdrop(tabsBackdrop)
                    .graphicsLayer { translationX = panelOffset }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { capsule },
                        effects = {
                            val progress = if (enabled) dampedDragAnimation.pressProgress else 0f
                            if (fx.rich) vibrancy()
                            if (fx.blur) blur(barRecipe.blur.toPx())
                            if (fx.lens) {
                                lens(
                                    barRecipe.refractionHeight.toPx() * progress,
                                    barRecipe.refractionAmount.toPx() * progress,
                                    chromaticAberration = fx.chromatic,
                                )
                            }
                        },
                        highlight = if (fx.highlight) {
                            {
                                val progress = if (enabled) dampedDragAnimation.pressProgress else 0f
                                Highlight.Default.copy(alpha = progress)
                            }
                        } else {
                            null
                        },
                        onDrawSurface = { drawRect(containerColor) },
                    )
                    .then(if (fx.highlight) interactiveHighlight.modifier else Modifier)
                    .height(56.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 4f.dp)
                    .graphicsLayer { colorFilter = ColorFilter.tint(accentColor) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val scale = LocalLiquidTabScale.current
                items.forEachIndexed { index, item ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        NavTabVisual(
                            item = item,
                            activation = { activationFor(index) },
                            scale = scale,
                            labelMode = labelMode,
                            selected = false,
                        )
                    }
                }
            }
        }

        // 3) Kapsul tab aktif: saat diam = pil halus; saat ditekan/digeser = lensa kaca
        //    dengan chromatic aberration, highlight, shadow, inner shadow, dan stretch kecepatan.
        Box(
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    translationX =
                        if (isLtr) dampedDragAnimation.value * tabWidth + panelOffset
                        else size.width - (dampedDragAnimation.value + 1f) * tabWidth + panelOffset
                }
                .then(if (enabled && fx.highlight) interactiveHighlight.gestureModifier else Modifier)
                .then(if (enabled) dampedDragAnimation.modifier else Modifier)
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                    shape = { capsule },
                    effects = {
                        val progress = if (enabled) dampedDragAnimation.pressProgress else 0f
                        if (fx.lens) {
                            lens(
                                10f.dp.toPx() * progress,
                                14f.dp.toPx() * progress,
                                chromaticAberration = fx.chromatic,
                            )
                        }
                    },
                    highlight = if (fx.highlight) {
                        {
                            val progress = if (enabled) dampedDragAnimation.pressProgress else 0f
                            Highlight.Default.copy(alpha = progress)
                        }
                    } else {
                        null
                    },
                    shadow = if (fx.rich) {
                        {
                            val progress = if (enabled) dampedDragAnimation.pressProgress else 0f
                            Shadow(alpha = progress)
                        }
                    } else {
                        null
                    },
                    innerShadow = if (fx.rich) {
                        {
                            val progress = if (enabled) dampedDragAnimation.pressProgress else 0f
                            InnerShadow(
                                radius = 8f.dp * progress,
                                alpha = progress,
                            )
                        }
                    } else {
                        null
                    },
                    layerBlock = {
                        val progress = if (enabled) dampedDragAnimation.pressProgress else 0f
                        scaleX = if (enabled) dampedDragAnimation.scaleX else 1f
                        scaleY = if (enabled) dampedDragAnimation.scaleY else 1f
                        val velocity = if (enabled) dampedDragAnimation.velocity / 10f else 0f
                        scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                        scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                        if (progress <= 0f) {
                            scaleX = 1f
                            scaleY = 1f
                        }
                    },
                    onDrawSurface = {
                        val progress = if (enabled) dampedDragAnimation.pressProgress else 0f
                        drawRect(
                            colors.glassControlSelected,
                            alpha = 1f - progress,
                        )
                        drawRect(colors.shadow.copy(alpha = 0.03f * progress))
                    },
                )
                .height(56.dp)
                .fillMaxWidth(1f / tabsCount),
        )
    }
}
