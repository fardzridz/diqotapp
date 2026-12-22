package id.farfajr.feature.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrShapes
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrRadioDot
import id.farfajr.core.designsystem.components.rememberHapticTick
import id.farfajr.core.preferences.GaugeStyle
import id.farfajr.core.preferences.HeroBackdropStyle
import id.farfajr.core.preferences.ShortcutCardStyle
import id.farfajr.core.preferences.ShortcutTheme
import id.farfajr.core.preferences.TabLabelMode

@Composable
internal fun LabeledPill(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
) {
    val colors = FarFajrTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.W600),
            color = colors.textPrimary,
        )
        SettingsPillDropdown(value = value, options = options, onValueChange = onValueChange)
    }
}

@Composable
internal fun HeroPreview(
    heroBackdrop: HeroBackdropStyle,
    gaugeStyle: GaugeStyle,
) {
    val colors = FarFajrTheme.colors
    val backdrop = if (heroBackdrop == HeroBackdropStyle.Solid) {
        SolidColor(colors.heroBottom)
    } else {
        Brush.verticalGradient(listOf(colors.heroTop, colors.heroMid, colors.heroBottom))
    }
    Box(
        modifier = Modifier
            .size(width = 104.dp, height = 140.dp)
            .clip(FarFajrShapes.Md)
            .background(backdrop),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.padding(top = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 28.dp, height = 8.dp)
                    .clip(FarFajrShapes.Pill)
                    .background(colors.onHero.copy(alpha = 0.28f)),
            )
            if (gaugeStyle == GaugeStyle.Full) {
                Canvas(modifier = Modifier.size(48.dp)) {
                    val stroke = 4.dp.toPx()
                    val diameter = size.minDimension - stroke
                    val topLeft = Offset(stroke / 2f, stroke / 2f)
                    val arcSize = Size(diameter, diameter)
                    drawArc(
                        color = colors.heroRingTrack,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = colors.accent,
                        startAngle = -90f,
                        sweepAngle = 240f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
            } else {
                Canvas(modifier = Modifier.size(width = 78.dp, height = 42.dp)) {
                    val stroke = 4.dp.toPx()
                    val inset = stroke / 2f
                    val diameter = size.width - stroke
                    val topLeft = Offset(inset, inset)
                    val arcSize = Size(diameter, diameter)
                    drawArc(
                        color = colors.heroRingTrack,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = colors.accent,
                        startAngle = 180f,
                        sweepAngle = 118f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(width = 38.dp, height = 5.dp)
                    .clip(FarFajrShapes.Pill)
                    .background(colors.onHero.copy(alpha = 0.9f)),
            )
            Box(
                modifier = Modifier
                    .size(width = 24.dp, height = 4.dp)
                    .clip(FarFajrShapes.Pill)
                    .background(colors.onHero.copy(alpha = 0.5f)),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(34.dp)
                .clip(FarFajrShapes.rounded(topStart = FarFajrRadius.Sm, topEnd = FarFajrRadius.Sm))
                .background(colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(FarFajrShapes.Circle)
                            .background(colors.surfaceMuted),
                    )
                }
            }
        }
    }
}

@Composable
internal fun shortcutCardBrush(
    cardStyle: ShortcutCardStyle,
    cardTheme: ShortcutTheme,
): Brush {
    val colors = FarFajrTheme.colors
    return when (cardTheme) {
        ShortcutTheme.Jade -> if (cardStyle == ShortcutCardStyle.Glass) {
            Brush.verticalGradient(listOf(colors.heroTop, colors.heroBottom))
        } else {
            SolidColor(colors.heroBottom)
        }
        ShortcutTheme.Neutral -> if (cardStyle == ShortcutCardStyle.Glass) {
            Brush.verticalGradient(listOf(colors.surface, colors.surfaceMuted))
        } else {
            SolidColor(colors.surface)
        }
        ShortcutTheme.Night -> if (cardStyle == ShortcutCardStyle.Glass) {
            Brush.verticalGradient(listOf(colors.nightStart, colors.nightEnd))
        } else {
            SolidColor(colors.nightStart)
        }
    }
}

@Composable
internal fun MiniShortcutTile(
    icon: ImageVector,
    label: String,
    cardStyle: ShortcutCardStyle,
    cardTheme: ShortcutTheme,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val background: Brush = shortcutCardBrush(cardStyle, cardTheme)
    val contentColor = when (cardTheme) {
        ShortcutTheme.Jade -> colors.onHero
        ShortcutTheme.Neutral -> colors.textPrimary
        ShortcutTheme.Night -> colors.onNight
    }
    val iconTint = when (cardTheme) {
        ShortcutTheme.Jade -> colors.accent
        ShortcutTheme.Neutral -> colors.textPrimary
        ShortcutTheme.Night -> colors.onNight
    }
    val iconContainer = when (cardTheme) {
        ShortcutTheme.Jade -> colors.onHero.copy(alpha = 0.14f)
        ShortcutTheme.Neutral -> colors.surfaceMuted
        ShortcutTheme.Night -> colors.onNight.copy(alpha = 0.14f)
    }
    Row(
        modifier = modifier
            .height(46.dp)
            .clip(FarFajrShapes.Md)
            .background(background)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(FarFajrShapes.Sm)
                .background(iconContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(14.dp),
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun VisualRadioCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    Column(
        modifier = modifier.clickable(role = Role.RadioButton) {
            haptic()
            onClick()
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(FarFajrShapes.Md)
                .background(if (selected) colors.primaryContainer else colors.surfaceMuted),
            contentAlignment = Alignment.Center,
        ) {
            preview()
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(5.dp))
        FarFajrRadioDot(selected = selected, size = 18.dp)
    }
}

@Composable
internal fun NavPreview(labelMode: TabLabelMode) {
    val colors = FarFajrTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp)
            .clip(FarFajrShapes.Md)
            .background(colors.canvas)
            .padding(vertical = 4.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .height(44.dp)
                    .clip(FarFajrShapes.Pill)
                    .background(colors.surfaceMuted)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PreviewTab(
                    icon = FarFajrIcons.HomeFilled,
                    label = "Beranda",
                    selected = true,
                    showLabel = labelMode != TabLabelMode.None,
                )
                PreviewTab(
                    icon = FarFajrIcons.LibraryOutline,
                    label = "Sholawat",
                    selected = false,
                    showLabel = labelMode == TabLabelMode.All,
                )
                PreviewTab(
                    icon = FarFajrIcons.PersonOutline,
                    label = "Saya",
                    selected = false,
                    showLabel = labelMode == TabLabelMode.All,
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(FarFajrShapes.Circle)
                    .background(colors.surfaceMuted),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = FarFajrIcons.Search,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
internal fun PreviewTab(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    showLabel: Boolean = true,
) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = Modifier
            .height(36.dp)
            .clip(FarFajrShapes.Pill)
            .background(if (selected) colors.surface else Color.Transparent)
            .padding(horizontal = if (showLabel) 10.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(15.dp),
        )
        if (showLabel) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
