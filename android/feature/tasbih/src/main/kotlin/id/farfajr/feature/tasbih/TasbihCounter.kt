package id.farfajr.feature.tasbih

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrOverline
import id.farfajr.core.designsystem.components.farFajrPressScale
import id.farfajr.core.designsystem.components.rememberHapticTick
import id.farfajr.core.tasbih.TasbihDefaults
import id.farfajr.core.tasbih.TasbihDzikirPresets
import id.farfajr.core.tasbih.isTasbihTargetReached
import id.farfajr.core.tasbih.tasbihCounterCaption
import id.farfajr.core.tasbih.tasbihRoundProgress

@Composable
internal fun DzikirSelector(
    dzikir: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val fonts = FarFajrTheme.fonts
    val arabic = TasbihDzikirPresets.firstOrNull { it.label.equals(dzikir, ignoreCase = true) }?.arabic
    FarFajrCard(
        onClick = onClick,
        modifier = modifier,
        color = colors.surface,
        contentPadding = PaddingValues(horizontal = FarFajrSpacing.CardPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                FarFajrOverline(text = "Dzikir")
                Text(
                    text = dzikir,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(FarFajrSpacing.Sm))
            Icon(
                imageVector = FarFajrIcons.ChevronDown,
                contentDescription = "Pilih dzikir",
                tint = colors.textTertiary,
                modifier = Modifier.size(20.dp),
            )
        }
        if (!arabic.isNullOrBlank()) {
            Text(
                text = arabic,
                style = TextStyle(
                    fontFamily = fonts.arabicUi,
                    fontSize = 21.sp,
                    lineHeight = 34.sp,
                    textDirection = TextDirection.Rtl,
                    color = colors.textSecondary,
                ),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
internal fun TasbihCounter(
    count: Int,
    target: Int,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    val interaction = remember { MutableInteractionSource() }
    val progress by animateFloatAsState(
        targetValue = tasbihRoundProgress(count, target),
        animationSpec = tween(durationMillis = 180),
        label = "tasbihRoundProgress",
    )
    val reached = isTasbihTargetReached(count, target)
    val caption = tasbihCounterCaption(count, target)
    Box(
        modifier = modifier
            .size(300.dp)
            .farFajrPressScale(interaction, pressedScale = 0.965f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptic()
                    onTap()
                },
            )
            .semantics {
                contentDescription = "Tasbih, $count hitungan. $caption. Ketuk untuk menambah."
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val strokePx = 12.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = colors.surfaceInset,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            if (progress > 0.001f) {
                drawArc(
                    color = colors.accent,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        Box(
            modifier = Modifier
                .size(226.dp)
                .clip(CircleShape)
                .background(colors.primary),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = counterFontSize(count),
                        lineHeight = counterLineHeight(count),
                        fontWeight = FontWeight.W800,
                        fontFeatureSettings = "tnum",
                    ),
                    color = colors.onPrimary,
                    maxLines = 1,
                )
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.W500),
                    color = if (reached) colors.accent else colors.onPrimary.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

private fun counterFontSize(count: Int) = when {
    count < 1_000 -> 84.sp
    count < 10_000 -> 66.sp
    else -> 52.sp
}

private fun counterLineHeight(count: Int) = when {
    count < 1_000 -> 92.sp
    count < 10_000 -> 74.sp
    else -> 60.sp
}

@Composable
internal fun TargetSelector(
    target: Int,
    onSelect: (Int) -> Unit,
    onCustom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val isPreset = target in TasbihDefaults.TARGET_PRESETS
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "Target",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textTertiary,
        )
        TasbihDefaults.TARGET_PRESETS.forEach { preset ->
            TargetChip(
                text = preset.toString(),
                selected = target == preset,
                contentDescription = "Target $preset",
                onClick = { onSelect(preset) },
            )
        }
        TargetChip(
            text = if (isPreset) "Lainnya" else target.toString(),
            selected = !isPreset,
            contentDescription = if (isPreset) "Target kustom" else "Target kustom $target, ketuk untuk mengubah",
            onClick = onCustom,
        )
    }
}

@Composable
private fun TargetChip(
    text: String,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(FarFajrRadius.Pill))
            .background(if (selected) colors.primary else colors.surfaceMuted)
            .clickable(role = Role.RadioButton) {
                haptic()
                onClick()
            }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.onPrimary else colors.textSecondary,
            modifier = Modifier.semantics { this.contentDescription = contentDescription },
        )
    }
}
