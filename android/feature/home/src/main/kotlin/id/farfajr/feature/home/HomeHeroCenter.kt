package id.farfajr.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.LocalFarFajrEffects
import id.farfajr.core.preferences.GaugeStyle
/**
 * Countdown Centerpiece: kontainer relatif 252 x 146 dp berisi tiga lapisan:
 * (1) busur setengah lingkaran 180° stroke 9 dp ujung membulat;
 * (2) pill badge liquid glass di puncak busur (translate -50%, -35%);
 * (3) jam realtime HH:MM:SS 50 sp tabular + subtext hitung mundur 8 dp di bawahnya.
 */
@Composable
internal fun CountdownCenterpiece(
    clockLabel: String,
    countdownLabel: String,
    upcomingLabel: String,
    zoneBadge: String,
    progress: Float,
    gaugeStyle: GaugeStyle,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val fx = LocalFarFajrEffects.current
    val pillShape = RoundedCornerShape(FarFajrRadius.Pill)
    val badgeHighlight: (() -> Highlight?)? = if (fx.highlight) {
        { Highlight.Default.copy(alpha = 0.5f) }
    } else {
        null
    }
    val clockStyle: TextStyle = MaterialTheme.typography.displayLarge.copy(
        fontSize = 48.sp,
        lineHeight = 50.sp,
        fontWeight = FontWeight.W700,
        letterSpacing = (-0.96).sp,
        fontFeatureSettings = "tnum",
    )
    Box(
        modifier = modifier.size(width = 260.dp, height = 150.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Layer 1 — Progress Gauge: busur setengah lingkaran (180°) atau lingkaran penuh (360°).
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = 9.dp.toPx()
            if (gaugeStyle == GaugeStyle.Full) {
                val diameter = 142.dp.toPx() - stroke
                val center = Offset(size.width / 2f, 73.dp.toPx())
                val topLeft = Offset(center.x - diameter / 2f, center.y - diameter / 2f)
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
                if (progress > 0.002f) {
                    drawArc(
                        color = colors.heroAccent,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
            } else {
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
                if (progress > 0.002f) {
                    drawArc(
                        color = colors.heroAccent,
                        startAngle = 180f,
                        sweepAngle = 180f * progress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
            }
        }

        // Layer 2 — Pill badge liquid glass di puncak busur; busur naik mengapit sisi pill
        // (puncak busur di y≈2 dp, busur bertemu sisi pill ±8 dp di atas tepi bawah pill).
        // Offset -2 dp: pill menempati y −2..26 dp di koordinat Box; tepi atas wrapper = tepi atas pill.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-2).dp)
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { pillShape },
                    effects = {
                        if (fx.rich) vibrancy()
                        if (fx.blur) blur(12.dp.toPx())
                    },
                    highlight = badgeHighlight,
                    shadow = {
                        Shadow(
                            radius = 10.dp,
                            color = colors.shadow.copy(alpha = 0.16f),
                        )
                    },
                    onDrawSurface = {
                        drawRect(colors.heroBadgeSurface.copy(alpha = 0.90f))
                    },
                )
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Text(
                text = upcomingLabel,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.heroBadgeText,
                maxLines = 1,
            )
        }

        // Layer 3 — Zona waktu (font reguler) di atas jam realtime + hitung mundur di dalam busur.
        // padding-top 49 dp (kanvas) = 51 dp dari tepi atas pill: teks tidak ikut naik saat busur dinaikkan.
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 49.dp, start = 10.dp, end = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = zoneBadge,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.W400,
                    letterSpacing = 0.2.sp,
                ),
                color = colors.onHero.copy(alpha = 0.85f),
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = clockLabel,
                style = clockStyle,
                color = colors.onHero,
                maxLines = 1,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = countdownLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = colors.onHero.copy(alpha = 0.85f),
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun HeroPrayerTime(
    item: HomePrayerItem,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val highlight = item.isNext
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) colors.heroAccent else colors.heroMuted,
            fontWeight = if (highlight) FontWeight.W700 else FontWeight.W600,
            maxLines = 1,
        )
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = if (highlight) colors.heroAccent else colors.onHero.copy(alpha = 0.86f),
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = item.timeText,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = if (highlight) colors.onHero else colors.onHero.copy(alpha = 0.92f),
            fontWeight = if (highlight) FontWeight.W700 else FontWeight.W600,
            maxLines = 1,
        )
    }
}
