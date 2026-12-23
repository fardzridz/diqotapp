package id.far.diqot.core.designsystem.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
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
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

data class DiqotNavItem(
    val label: String,
    val iconOutline: ImageVector,
    val iconFilled: ImageVector,
)

/** Mode dasar bottom bar: tab root biasa atau mode Modul Musik. */
enum class DiqotBottomBarMode { Normal, Music }

/** Puncak "tirai kaca" transisi: 1 di tengah morph, 0 di kedua keadaan diam. */
private fun morphVeil(progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    return (4f * p * (1f - p)).coerceIn(0f, 1f)
}

/**
 * Bottom bar Liquid Glass dengan morph mulus antara dua keadaan:
 * - **Normal:** pill `LiquidTabs` Kyant0 3 tab (`Beranda · Sholawat · Saya`) + tombol bulat Musik.
 * - **Musik:** pill tab menyusut menjadi tombol bulat Beranda di kiri; tombol Musik melebar
 *   menjadi pill `LiquidTabs` berisi tab modul musik (`Musik · Download · Pengaturan`).
 *
 * Pill tab tetap memakai kapsul liquid glass asli Kyant0 (kapsul aktif bisa ditekan & digeser,
 * lensa refraksi + chromatic aberration + highlight interaktif). Saat morph, lebar kedua slot
 * dianimasikan dengan pegas, lapisan lama/baru bersilang di dalam klip pil, dan satu permukaan
 * kaca transisi menjaga bentuk pil tetap mulus. Lapisan yang tidak aktif tidak memiliki
 * pointer input sama sekali, sehingga tidak pernah menghalangi klik lapisan aktif.
 * Saat `LocalDiqotEffects.current.tab == false`, bar dirender statis tanpa animasi.
 */
@Composable
fun DiqotMorphBottomBar(
    mode: DiqotBottomBarMode,
    normalItems: List<DiqotNavItem>,
    normalSelectedIndex: Int,
    onSelectNormal: (Int) -> Unit,
    musicItems: List<DiqotNavItem>,
    musicSelectedIndex: Int,
    onSelectMusic: (Int) -> Unit,
    onOpenMusic: () -> Unit,
    onExitMusic: () -> Unit,
    modifier: Modifier = Modifier,
    labelMode: DiqotTabLabelMode = DiqotTabLabelMode.All,
) {
    if (normalItems.isEmpty() || musicItems.isEmpty()) return
    val fx = LocalDiqotEffects.current
    if (!fx.tab) {
        StaticMorphBar(
            mode = mode,
            normalItems = normalItems,
            normalSelectedIndex = normalSelectedIndex,
            onSelectNormal = onSelectNormal,
            musicItems = musicItems,
            musicSelectedIndex = musicSelectedIndex,
            onSelectMusic = onSelectMusic,
            onOpenMusic = onOpenMusic,
            onExitMusic = onExitMusic,
            labelMode = labelMode,
            modifier = modifier,
        )
        return
    }

    val colors = DiqotTheme.colors
    val backdrop = rememberGlassBackdrop(colors.canvas)
    val transition = updateTransition(targetState = mode, label = "bottomBarMorph")
    val progress by transition.animateFloat(
        transitionSpec = {
            spring(dampingRatio = 0.82f, stiffness = 380f, visibilityThreshold = 0.001f)
        },
        label = "morphProgress",
    ) { state -> if (state == DiqotBottomBarMode.Music) 1f else 0f }
    val musicMode = mode == DiqotBottomBarMode.Music
    // Nilai progress dijepit untuk geometri/alpha; spring tetap boleh memantul di nilai aslinya.
    val clamped = progress.coerceIn(0f, 1f)
    // Klip pil hanya diperlukan saat lebar slot berbeda dari lebar konten (fase morph).
    // Saat diam, LiquidTabs Kyant0 digambar tanpa klip agar kapsul yang membesar saat ditekan,
    // lensa kromatik, highlight, dan bayangannya tidak terpotong.
    val morphing = clamped > 0.0005f && clamped < 0.9995f
    // Konten lama memudar lebih dulu, konten baru muncul mendekati bentuk akhir, sehingga tepi
    // yang sedang menyusut/melebar tidak pernah terlihat sebagai potongan tab.
    val outgoingAlpha = (1f - clamped / 0.45f).coerceIn(0f, 1f)
    val incomingAlpha = ((clamped - 0.30f) / 0.55f).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DiqotSpacing.ScreenMargin)
            .height(64.dp),
    ) {
        val gap = 4.dp
        val circleWidth = 64.dp
        val bigWidth = (maxWidth - gap - circleWidth).coerceAtLeast(circleWidth)
        val leftWidth = lerpDp(bigWidth, circleWidth, clamped)
        val rightWidth = (maxWidth - gap - leftWidth).coerceAtLeast(0.dp)

        // Slot kiri: pill LiquidTabs normal (menyusut) ↔ tombol bulat Beranda (mode Musik).
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(leftWidth)
                .height(64.dp)
                .then(if (morphing) Modifier.clip(DiqotShapes.Pill) else Modifier),
        ) {
            DiqotGlassSurface(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = morphVeil(clamped) },
                shape = DiqotShapes.Pill,
                recipe = DiqotGlassRecipe.Bar,
                surfaceColor = lerpColor(colors.glassNav, colors.glassControl, clamped),
                contentAlignment = Alignment.Center,
            ) {}
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(bigWidth)
                    .fillMaxHeight()
                    .graphicsLayer { alpha = outgoingAlpha }
                    .then(if (musicMode) Modifier.clearAndSetSemantics {} else Modifier),
            ) {
                LiquidTabs(
                    items = normalItems,
                    selectedIndex = normalSelectedIndex,
                    onSelect = onSelectNormal,
                    backdrop = backdrop,
                    modifier = Modifier.fillMaxSize(),
                    labelMode = labelMode,
                    enabled = !musicMode,
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(circleWidth)
                    .graphicsLayer { alpha = incomingAlpha }
                    .then(if (musicMode) Modifier else Modifier.clearAndSetSemantics {}),
            ) {
                BarCircleButton(
                    item = normalItems.first(),
                    selected = true,
                    labelMode = labelMode,
                    enabled = musicMode,
                    onClick = onExitMusic,
                )
            }
        }

        // Slot kanan: tombol bulat Musik (normal) ↔ pill LiquidTabs modul musik (mode Musik).
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(rightWidth)
                .height(64.dp)
                .then(if (morphing) Modifier.clip(DiqotShapes.Pill) else Modifier),
        ) {
            DiqotGlassSurface(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = morphVeil(clamped) },
                shape = DiqotShapes.Pill,
                recipe = DiqotGlassRecipe.Bar,
                surfaceColor = lerpColor(colors.glassControl, colors.glassNav, clamped),
                contentAlignment = Alignment.Center,
            ) {}
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(circleWidth)
                    .graphicsLayer { alpha = outgoingAlpha }
                    .then(if (musicMode) Modifier.clearAndSetSemantics {} else Modifier),
            ) {
                BarCircleButton(
                    item = musicItems.first(),
                    selected = false,
                    labelMode = labelMode,
                    enabled = !musicMode,
                    onClick = onOpenMusic,
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(bigWidth)
                    .fillMaxHeight()
                    .graphicsLayer { alpha = incomingAlpha }
                    .then(if (musicMode) Modifier else Modifier.clearAndSetSemantics {}),
            ) {
                LiquidTabs(
                    items = musicItems,
                    selectedIndex = musicSelectedIndex,
                    onSelect = onSelectMusic,
                    backdrop = backdrop,
                    modifier = Modifier.fillMaxSize(),
                    labelMode = labelMode,
                    enabled = musicMode,
                )
            }
        }
    }
}

/** Tombol bulat kaca (Musik / Beranda) dengan permukaan Liquid Glass + highlight interaktif. */
@Composable
private fun BarCircleButton(
    item: DiqotNavItem,
    selected: Boolean,
    labelMode: DiqotTabLabelMode,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val haptic = rememberHapticTick()
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(scope) }
    val interaction = remember { MutableInteractionSource() }
    var iconTrigger by remember { mutableIntStateOf(0) }
    val clickModifier = if (enabled) {
        Modifier
            .diqotPressScale(interaction, pressedScale = 0.95f)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = {
                    iconTrigger++
                    haptic()
                    onClick()
                },
            )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .size(64.dp)
            .clip(DiqotShapes.Circle)
            .then(clickModifier),
        contentAlignment = Alignment.Center,
    ) {
        DiqotGlassSurface(
            modifier = Modifier.size(64.dp),
            shape = DiqotShapes.Circle,
            recipe = DiqotGlassRecipe.Bar,
            interactiveHighlight = if (enabled) highlight else null,
            surfaceColor = colors.glassControl,
            contentAlignment = Alignment.Center,
        ) {
            NavTabVisual(
                item = item,
                activation = { if (selected) 1f else 0f },
                labelMode = labelMode,
                selected = selected,
                tapCount = iconTrigger,
            )
        }
    }
}

@Composable
private fun StaticMorphBar(
    mode: DiqotBottomBarMode,
    normalItems: List<DiqotNavItem>,
    normalSelectedIndex: Int,
    onSelectNormal: (Int) -> Unit,
    musicItems: List<DiqotNavItem>,
    musicSelectedIndex: Int,
    onSelectMusic: (Int) -> Unit,
    onOpenMusic: () -> Unit,
    onExitMusic: () -> Unit,
    labelMode: DiqotTabLabelMode,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DiqotSpacing.ScreenMargin)
            .height(64.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (mode == DiqotBottomBarMode.Normal) {
            StaticTabs(
                items = normalItems,
                selectedIndex = normalSelectedIndex,
                onSelect = onSelectNormal,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                labelMode = labelMode,
                animated = false,
            )
            BarCircleButton(
                item = musicItems.first(),
                selected = false,
                labelMode = labelMode,
                enabled = true,
                onClick = onOpenMusic,
            )
        } else {
            BarCircleButton(
                item = normalItems.first(),
                selected = true,
                labelMode = labelMode,
                enabled = true,
                onClick = onExitMusic,
            )
            StaticTabs(
                items = musicItems,
                selectedIndex = musicSelectedIndex,
                onSelect = onSelectMusic,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                labelMode = labelMode,
                animated = false,
            )
        }
    }
}
