package id.far.diqot.core.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotTheme
import kotlin.math.PI
import kotlin.math.sin

internal val LocalLiquidTabScale = staticCompositionLocalOf { { 1f } }

/**
 * Isi satu tab dengan transisi halus yang mengikuti nilai [activation]:
 * 1 = aktif penuh, 0 = tidak aktif; dibaca di fase draw (graphicsLayer) sehingga
 * ikon outline→filled, warna, bobot teks, dan skala berubah mulus tanpa recomposition.
 */
@Composable
internal fun NavTabVisual(
    item: DiqotNavItem,
    activation: () -> Float,
    scale: () -> Float = { 1f },
    labelMode: DiqotTabLabelMode = DiqotTabLabelMode.All,
    selected: Boolean = false,
    tapCount: Int = 0,
) {
    val colors = DiqotTheme.colors
    Column(
        modifier = Modifier.graphicsLayer {
            val s = scale()
            scaleX = s
            scaleY = s
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            DiqotAnimatedIcon(
                imageVector = item.iconOutline,
                contentDescription = item.label,
                tint = colors.textSecondary,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        val a = activation().coerceIn(0f, 1f)
                        alpha = 1f - a
                        val s = 1f - 0.08f * a
                        scaleX = s
                        scaleY = s
                    },
            )
            DiqotAnimatedIcon(
                imageVector = item.iconFilled,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        val a = activation().coerceIn(0f, 1f)
                        alpha = a
                        // sedikit membesar saat transisi (bump) lalu mendarat halus di 1.04x
                        val bump = sin(a * PI.toFloat()) * 0.10f
                        val s = 0.90f + 0.14f * a + bump
                        scaleX = s
                        scaleY = s
                    },
                trigger = if (selected) tapCount + 1 else 0,
            )
        }
        if (labelMode != DiqotTabLabelMode.None) {
            Box(contentAlignment = Alignment.Center) {
                if (labelMode == DiqotTabLabelMode.All) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        fontWeight = FontWeight.W500,
                        maxLines = 1,
                        modifier = Modifier.graphicsLayer {
                            alpha = (1f - activation().coerceIn(0f, 1f))
                        },
                    )
                }
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.W700,
                    maxLines = 1,
                    modifier = Modifier.graphicsLayer {
                        alpha = activation().coerceIn(0f, 1f)
                    },
                )
            }
        }
    }
}

/** Pill tab statis (tanpa animasi kapsul) untuk mode Performa Hemat / animasi mati. */
@Composable
internal fun StaticTabs(
    items: List<DiqotNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    labelMode: DiqotTabLabelMode = DiqotTabLabelMode.All,
    animated: Boolean = true,
) {
    val colors = DiqotTheme.colors
    val haptic = rememberHapticTick()
    val capsule = remember { DiqotShapes.Pill }
    val tapCounts = remember { mutableStateListOf<Int>().apply { repeat(items.size) { add(0) } } }
    DiqotGlassSurface(
        modifier = modifier,
        shape = capsule,
        recipe = DiqotGlassRecipe.Bar,
        surfaceColor = colors.glassNav,
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val animatedActivation by animateFloatAsState(
                    targetValue = if (selected) 1f else 0f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                    label = "staticTabActivation",
                )
                val activation = if (animated) animatedActivation else if (selected) 1f else 0f
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(capsule)
                        .background(
                            if (selected) colors.glassControlSelected else Color.Transparent
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = LocalIndication.current,
                            role = Role.Tab,
                            onClick = {
                                if (index < tapCounts.size) tapCounts[index] = tapCounts[index] + 1
                                haptic()
                                onSelect(index)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    NavTabVisual(
                        item = item,
                        activation = { activation },
                        labelMode = labelMode,
                        selected = selected,
                        tapCount = if (index < tapCounts.size) tapCounts[index] else 0,
                    )
                }
            }
        }
    }
}
