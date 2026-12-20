package id.farfajr.feature.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrRadioDot
import id.farfajr.core.designsystem.components.FarFajrSegmentedPill
import id.farfajr.core.designsystem.components.rememberHapticTick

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
internal fun HeroPreview() {
    val colors = FarFajrTheme.colors
    Box(
        modifier = Modifier
            .size(width = 104.dp, height = 140.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(colors.heroTop, colors.heroMid, colors.heroBottom))),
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
                    .clip(RoundedCornerShape(FarFajrRadius.Pill))
                    .background(colors.onHero.copy(alpha = 0.28f)),
            )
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
                    color = colors.heroAccent,
                    startAngle = 180f,
                    sweepAngle = 118f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Box(
                modifier = Modifier
                    .size(width = 38.dp, height = 5.dp)
                    .clip(RoundedCornerShape(FarFajrRadius.Pill))
                    .background(colors.onHero.copy(alpha = 0.9f)),
            )
            Box(
                modifier = Modifier
                    .size(width = 24.dp, height = 4.dp)
                    .clip(RoundedCornerShape(FarFajrRadius.Pill))
                    .background(colors.onHero.copy(alpha = 0.5f)),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                .background(colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceMuted),
                    )
                }
            }
        }
    }
}

@Composable
internal fun MiniShortcutTile(icon: ImageVector, label: String, modifier: Modifier = Modifier) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(FarFajrRadius.Md))
            .background(colors.canvas)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.W500),
            color = colors.textPrimary,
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
                .clip(RoundedCornerShape(FarFajrRadius.Md))
                .background(if (selected) colors.accentSoft else colors.surfaceMuted),
            contentAlignment = Alignment.Center,
        ) {
            preview()
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, fontWeight = FontWeight.W500),
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(5.dp))
        FarFajrRadioDot(selected = selected, size = 18.dp)
    }
}

@Composable
internal fun NavPreview() {
    val colors = FarFajrTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp)
            .clip(RoundedCornerShape(14.dp))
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
                    .clip(RoundedCornerShape(FarFajrRadius.Pill))
                    .background(colors.surfaceMuted)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PreviewTab(icon = FarFajrIcons.HomeFilled, label = "Beranda", selected = true)
                PreviewTab(icon = FarFajrIcons.LibraryOutline, label = "Sholawat", selected = false)
                PreviewTab(icon = FarFajrIcons.PersonOutline, label = "Saya", selected = false)
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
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
internal fun PreviewTab(icon: ImageVector, label: String, selected: Boolean) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(FarFajrRadius.Pill))
            .background(if (selected) colors.surface else Color.Transparent)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = colors.textPrimary,
            maxLines = 1,
        )
    }
}
