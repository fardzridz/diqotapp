package id.far.diqot.feature.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotRadius
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.preferences.GaugeStyle
import id.far.diqot.core.preferences.HeroBackdropStyle

/** Pratinjau mini hero Beranda untuk kartu Tampilan. */
@Composable
internal fun HeroPreview(
    heroBackdrop: HeroBackdropStyle,
    gaugeStyle: GaugeStyle,
) {
    val colors = DiqotTheme.colors
    val backdrop = if (heroBackdrop == HeroBackdropStyle.Solid) {
        SolidColor(colors.heroBottom)
    } else {
        Brush.verticalGradient(listOf(colors.heroTop, colors.heroMid, colors.heroBottom))
    }
    Box(
        modifier = Modifier
            .size(width = 104.dp, height = 140.dp)
            .clip(DiqotShapes.Md)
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
                    .clip(DiqotShapes.Pill)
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
                    .clip(DiqotShapes.Pill)
                    .background(colors.onHero.copy(alpha = 0.9f)),
            )
            Box(
                modifier = Modifier
                    .size(width = 24.dp, height = 4.dp)
                    .clip(DiqotShapes.Pill)
                    .background(colors.onHero.copy(alpha = 0.5f)),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(34.dp)
                .clip(DiqotShapes.rounded(topStart = DiqotRadius.Sm, topEnd = DiqotRadius.Sm))
                .background(colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(DiqotShapes.Circle)
                            .background(colors.surfaceMuted),
                    )
                }
            }
        }
    }
}
