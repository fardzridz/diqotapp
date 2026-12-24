package id.far.diqot.core.designsystem.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import com.kyant.backdrop.catalog.utils.InteractiveHighlight
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme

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
 * - **Normal:** pill `LiquidTabs` 3 tab (`Beranda · Majmuk · Saya`) + tombol bulat Alhan.
 * - **Alhan (expanded):** tombol bulat Beranda netral di kiri + pill `Alhan · Download · Pengaturan`;
 *   Mini Player (slot dari pemanggil) mengambang 8 dp di atas bar.
 * - **Alhan (collapsed):** saat pengguna scroll ke bawah, tombol Beranda menyusut dan kapsul
 *   menyatu dengan Mini Player menjadi satu kapsul `[ikon tab aktif | Mini Player]`.
 *   Mengetuk ikon tab aktif memekarkan kembali bar.
 *
 * [alhanCircleContent] opsional menggantikan ikon tombol bulat Alhan di bar normal,
 * misalnya dengan sampul lagu yang sedang diputar dari modul Alhan.
 *
 * Saat `LocalDiqotEffects.current.tab == false`, seluruh transisi memakai `snap()` (instan).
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
    miniPlayerCollapsed: Boolean = false,
    onExpandCollapsedBar: () -> Unit = {},
    onMiniPlayerOpen: () -> Unit = {},
    onMiniPlayerDismiss: () -> Unit = {},
    onMiniPlayerMorphDrag: ((upDistancePx: Float, fromCollapsed: Boolean) -> Unit)? = null,
    onMiniPlayerMorphRelease: (() -> Unit)? = null,
    onMiniPlayerMorphCancel: (() -> Unit)? = null,
    miniPlayerBackground: (@Composable () -> Unit)? = null,
    miniPlayerContent: (@Composable (Boolean) -> Unit)? = null,
    alhanCircleContent: (@Composable () -> Unit)? = null,
) {
    if (normalItems.isEmpty() || musicItems.isEmpty()) return
    val fx = LocalDiqotEffects.current
    val animated = fx.tab
    val colors = DiqotTheme.colors
    val backdrop = rememberGlassBackdrop(colors.canvas)
    val background = miniPlayerBackground
    val content = miniPlayerContent
    val hasMiniPlayer = background != null && content != null
    val musicMode = mode == DiqotBottomBarMode.Music
    val effectiveCollapsed = miniPlayerCollapsed && musicMode && hasMiniPlayer

    val morphTransition = updateTransition(targetState = mode, label = "bottomBarMorph")
    val progress by morphTransition.animateFloat(
        transitionSpec = {
            if (animated) {
                spring(dampingRatio = 0.82f, stiffness = 380f, visibilityThreshold = 0.001f)
            } else {
                snap()
            }
        },
        label = "morphProgress",
    ) { state -> if (state == DiqotBottomBarMode.Music) 1f else 0f }

    val collapseTransition = updateTransition(targetState = effectiveCollapsed, label = "bottomBarCollapse")
    val collapseProgress by collapseTransition.animateFloat(
        transitionSpec = {
            if (animated) {
                spring(
                    dampingRatio = 0.8f,
                    stiffness = Spring.StiffnessMediumLow,
                    visibilityThreshold = 0.001f,
                )
            } else {
                snap()
            }
        },
        label = "collapseProgress",
    ) { collapsed -> if (collapsed) 1f else 0f }

    val clamped = progress.coerceIn(0f, 1f)
    val collapse = collapseProgress.coerceIn(0f, 1f)
    val morphing = clamped > 0.0005f && clamped < 0.9995f
    val outgoingAlpha = (1f - clamped / 0.45f).coerceIn(0f, 1f)
    val incomingAlpha = ((clamped - 0.30f) / 0.55f).coerceIn(0f, 1f)
    val expandedBarAlpha = (1f - collapse / 0.45f).coerceIn(0f, 1f)
    val collapsedBarAlpha = ((collapse - 0.35f) / 0.55f).coerceIn(0f, 1f)
    val expandedMiniAlpha = (1f - collapse / 0.55f).coerceIn(0f, 1f)

    val barHeight = 64.dp
    val miniHeight = 64.dp
    val miniGap = 8.dp
    val expandedHeight = if (hasMiniPlayer) miniHeight + miniGap + barHeight else barHeight
    val totalHeight = lerpDp(expandedHeight, barHeight, collapse)
    val expandedBlocked = effectiveCollapsed
    val collapsedBlocked = !effectiveCollapsed

    // Gestur vertikal Mini Player: geser ke atas → buka Sedang Diputar, geser ke bawah → tutup.
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 48.dp.toPx() }
    val openThresholdPx = with(density) { 40.dp.toPx() }
    val latestOpen by rememberUpdatedState(onMiniPlayerOpen)
    val latestDismiss by rememberUpdatedState(onMiniPlayerDismiss)
    val latestMorphDrag by rememberUpdatedState(onMiniPlayerMorphDrag)
    val latestMorphRelease by rememberUpdatedState(onMiniPlayerMorphRelease)
    val latestMorphCancel by rememberUpdatedState(onMiniPlayerMorphCancel)
    val latestCollapsed by rememberUpdatedState(effectiveCollapsed)
    var dragTarget by remember { mutableFloatStateOf(0f) }
    val dragOffset by animateFloatAsState(
        targetValue = dragTarget,
        animationSpec = if (animated) {
            spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)
        } else {
            snap()
        },
        label = "miniPlayerDrag",
    )
    val dragModifier = Modifier.pointerInput(dismissThresholdPx, openThresholdPx) {
        var upTotal = 0f
        var morphingUp = false
        detectVerticalDragGestures(
            onDragStart = {
                dragTarget = 0f
                upTotal = 0f
                morphingUp = false
            },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                val morphDrag = latestMorphDrag
                if (morphDrag != null && (morphingUp || (dragAmount < 0f && dragTarget <= 0f))) {
                    if (dragAmount < 0f) {
                        upTotal += -dragAmount
                    } else {
                        upTotal = (upTotal - dragAmount).coerceAtLeast(0f)
                    }
                    morphingUp = true
                    morphDrag(upTotal, latestCollapsed)
                } else {
                    dragTarget += dragAmount
                }
            },
            onDragEnd = {
                if (morphingUp) {
                    morphingUp = false
                    val release = latestMorphRelease
                    if (release != null) {
                        release()
                    } else if (upTotal >= openThresholdPx) {
                        latestOpen()
                    }
                } else {
                    val total = dragTarget
                    dragTarget = 0f
                    when {
                        total >= dismissThresholdPx -> latestDismiss()
                        total <= -openThresholdPx -> latestOpen()
                    }
                }
                upTotal = 0f
            },
            onDragCancel = {
                dragTarget = 0f
                if (morphingUp) {
                    morphingUp = false
                    latestMorphCancel?.invoke()
                }
                upTotal = 0f
            },
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DiqotSpacing.ScreenMargin)
            .height(totalHeight),
    ) {
        val gap = 4.dp
        val circleWidth = 64.dp
        val bigWidth = (maxWidth - gap - circleWidth).coerceAtLeast(circleWidth)
        val leftWidth = lerpDp(bigWidth, circleWidth, clamped)
        val rightWidth = (maxWidth - gap - leftWidth).coerceAtLeast(0.dp)

        // Layer mini player mengambang di atas bar (expanded), turun & memudar saat collapse.
        if (hasMiniPlayer && collapse < 0.999f) {
            // Bentuk pil yang sama dengan kapsul collapsed: Capsule() Kyant0/Shapes (G2).
            val miniShape = DiqotShapes.Pill
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .height(miniHeight)
                    .graphicsLayer {
                        val dragPx = dragOffset
                        val dragFade = (dragPx / (miniHeight.toPx() * 2.5f)).coerceIn(0f, 0.35f)
                        alpha = expandedMiniAlpha * (1f - dragFade)
                        translationY = (miniGap + barHeight).toPx() * collapse + dragPx
                        val scale = 1f - 0.03f * collapse
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(miniShape)
                    .border(1.dp, Color.White.copy(alpha = 0.15f), miniShape)
                    .consumeTouches(expandedBlocked)
                    .then(if (expandedBlocked) Modifier else dragModifier),
            ) {
                background()
                content(false)
            }
        }

        // Bottom bar expanded: Beranda bulat netral + kapsul tab modul.
        if (collapse < 0.999f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(barHeight)
                    .graphicsLayer { alpha = expandedBarAlpha }
                    .consumeTouches(expandedBlocked),
            ) {
                if (animated) {
                    // Slot kiri: pill LiquidTabs normal (menyusut) ↔ tombol bulat Beranda (mode Musik).
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(leftWidth)
                            .height(barHeight)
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
                                enabled = !musicMode && !expandedBlocked,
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
                                selected = false,
                                labelMode = labelMode,
                                enabled = musicMode && !expandedBlocked,
                                onClick = onExitMusic,
                            )
                        }
                    }

                    // Slot kanan: tombol bulat Alhan (normal) ↔ pill LiquidTabs modul musik.
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(rightWidth)
                            .height(barHeight)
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
                                enabled = !musicMode && !expandedBlocked,
                                onClick = onOpenMusic,
                                content = alhanCircleContent,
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
                                enabled = musicMode && !expandedBlocked,
                            )
                        }
                    }
                } else {
                    ExpandedStaticBar(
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
                        alhanCircleContent = alhanCircleContent,
                    )
                }
            }
        }

        // Bottom bar collapsed: satu kapsul [ikon tab aktif | Mini Player].
        if (hasMiniPlayer && (collapse > 0.001f || (effectiveCollapsed && !animated))) {
            val activeIndex = musicSelectedIndex.coerceIn(0, musicItems.lastIndex)
            val activeItem = musicItems[activeIndex]
            val haptic = rememberHapticTick()
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(barHeight)
                    .graphicsLayer {
                        val dragPx = dragOffset
                        val dragFade = (dragPx / (barHeight.toPx() * 2.5f)).coerceIn(0f, 0.35f)
                        alpha = collapsedBarAlpha * (1f - dragFade)
                        translationY = dragPx
                        val scale = 0.96f + 0.04f * collapse
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(DiqotShapes.Pill)
                    .border(1.dp, Color.White.copy(alpha = 0.15f), DiqotShapes.Pill)
                    .consumeTouches(collapsedBlocked),
            ) {
                background()
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .fillMaxHeight()
                            .clickable(role = Role.Button) {
                                haptic()
                                onExpandCollapsedBar()
                            }
                            .semantics {
                                contentDescription = "Buka navigasi, tab ${activeItem.label} aktif"
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = activeItem.iconFilled,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(Color.White.copy(alpha = 0.2f)),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(if (collapsedBlocked) Modifier else dragModifier),
                    ) {
                        content(true)
                    }
                }
            }
        }
    }
}

/** Versi statis (tanpa animasi) bottom bar expanded untuk mode Performa Hemat. */
@Composable
private fun ExpandedStaticBar(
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
    alhanCircleContent: (@Composable () -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxSize(),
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
                content = alhanCircleContent,
            )
        } else {
            BarCircleButton(
                item = normalItems.first(),
                selected = false,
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

/** Tombol bulat kaca (Alhan / Beranda) dengan permukaan Liquid Glass + highlight interaktif. */
@Composable
private fun BarCircleButton(
    item: DiqotNavItem,
    selected: Boolean,
    labelMode: DiqotTabLabelMode,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: (@Composable () -> Unit)? = null,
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
            .then(
                if (content != null) {
                    Modifier.semantics { contentDescription = item.label }
                } else {
                    Modifier
                },
            )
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
            if (content != null) {
                content()
            } else {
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
}

/** Blokir sentuhan pada lapisan yang sedang tersembunyi selama animasi morph. */
private fun Modifier.consumeTouches(blocked: Boolean): Modifier {
    if (!blocked) return this
    return pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { change -> change.consume() }
            }
        }
    }
}
