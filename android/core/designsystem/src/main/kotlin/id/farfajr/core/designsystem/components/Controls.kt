package id.farfajr.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrElevation
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme

/** Tombol radio bulat tanpa border: lingkaran penuh + titik tengah kontras tinggi. */
@Composable
fun FarFajrRadioDot(
    selected: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    val colors = FarFajrTheme.colors
    val container by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.surfaceInset,
        label = "radioContainer",
    )
    val dotSize by animateDpAsState(
        targetValue = if (selected) 8.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 650f),
        label = "radioDot",
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(dotSize)
                .clip(CircleShape)
                .background(colors.onPrimary),
        )
    }
}

data class FarFajrChoice<T>(
    val value: T,
    val title: String,
    val description: String? = null,
)

/** Baris pilihan radio untuk sheet/dialog (gaya daftar Auvalys, tekan mengecil + getar). */
@Composable
fun FarFajrRadioRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
) {
    val colors = FarFajrTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val haptic = rememberHapticTick()
    val shape = RoundedCornerShape(FarFajrRadius.Md)
    val background by animateColorAsState(
        targetValue = if (selected) colors.surfaceMuted else Color.Transparent,
        label = "radioRowBackground",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .farFajrPressScale(interaction, enabled = enabled, pressedScale = 0.985f)
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(background)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = {
                    haptic()
                    onClick()
                },
            )
            .padding(horizontal = FarFajrSpacing.Md, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FarFajrRadioDot(selected = selected)
        Spacer(Modifier.width(FarFajrSpacing.Md))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.W700 else FontWeight.W600,
                color = if (enabled) colors.textPrimary else colors.textTertiary,
            )
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) colors.textSecondary else colors.textTertiary,
                )
            }
        }
    }
}

/**
 * Segmented pill Auvalys: track #DADBDB tinggi 32 dp (area sentuh 44 dp), padding 2 dp,
 * thumb putih 28 dp meluncur dengan spring, label 13 sp semibold, pemisah tipis antar
 * segmen yang tidak terpilih.
 */
@Composable
fun FarFajrSegmentedPill(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (options.isEmpty()) return
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    val shape = RoundedCornerShape(FarFajrRadius.Pill)
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val animatedIndex by animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "segmentedIndex",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clip(shape)
                .background(colors.surfaceInset)
                .padding(2.dp),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val slot = maxWidth / options.size
                // Pemisah tipis antar segmen yang berdua-duanya tidak terpilih (detail Auvalys).
                for (index in 1 until options.size) {
                    val leftSelected = index - 1 == safeIndex
                    val rightSelected = index == safeIndex
                    if (!leftSelected && !rightSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset(x = slot * index - 0.5.dp)
                                .width(1.dp)
                                .height(14.dp)
                                .background(colors.textTertiary.copy(alpha = 0.28f)),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .offset(x = slot * animatedIndex)
                        .width(slot)
                        .fillMaxHeight()
                        .shadow(
                            elevation = FarFajrElevation.Small,
                            shape = shape,
                            ambientColor = Color.Black.copy(alpha = 0.10f),
                            spotColor = Color.Black.copy(alpha = 0.14f),
                            clip = false,
                        )
                        .clip(shape)
                        .background(if (colors.isDark) colors.surfaceElevated else colors.surface),
                )
                Row(modifier = Modifier.fillMaxSize()) {
                    options.forEachIndexed { index, label ->
                        val selected = index == safeIndex
                        val textColor by animateColorAsState(
                            targetValue = if (selected) colors.textPrimary else colors.textSecondary,
                            label = "segmentedText",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(shape)
                                .selectable(
                                    selected = selected,
                                    enabled = enabled,
                                    role = Role.Tab,
                                    onClick = {
                                        haptic()
                                        onSelect(index)
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = textColor,
                                fontWeight = if (selected) FontWeight.W600 else FontWeight.W500,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
