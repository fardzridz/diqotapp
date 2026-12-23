package id.far.diqot.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotGlassRecipe
import id.far.diqot.core.designsystem.components.DiqotGlassSurface
import id.far.diqot.core.designsystem.components.LocalDiqotEffects
import id.far.diqot.core.designsystem.components.rememberHapticTick
import id.far.diqot.core.preferences.GaugeStyle
/**
 * Countdown Centerpiece: kontainer relatif 260 x 160 dp berisi tiga lapisan:
 * (1) busur setengah lingkaran 180° stroke 9 dp ujung membulat;
 * (2) pill badge liquid glass di puncak busur (translate -50%, -35%);
 * (3) jam realtime HH:MM:SS 50 sp tabular + subtext hitung mundur 8 dp di bawahnya.
 * Tinggi 160 dp memberi ruang metrik Plus Jakarta Sans yang lebih tinggi dari Inter.
 */
@Composable
internal fun CountdownCenterpiece(
    clockLabel: String,
    clockPeriod: String?,
    countdownLabel: String,
    upcomingLabel: String,
    zoneBadge: String,
    progress: Float,
    gaugeStyle: GaugeStyle,
    onOpenSchedule: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val fx = LocalDiqotEffects.current
    val haptic = rememberHapticTick()
    val pillShape = DiqotShapes.Pill
    val badgeHighlight: (() -> Highlight?)? = if (fx.highlight) {
        { Highlight.Default.copy(alpha = 0.5f) }
    } else {
        null
    }
    val is12Hour = clockPeriod != null
    val clockStyle: TextStyle = MaterialTheme.typography.displayLarge.copy(
        fontSize = if (is12Hour) 44.sp else 48.sp,
        lineHeight = if (is12Hour) 48.sp else 50.sp,
        fontWeight = FontWeight.W700,
        letterSpacing = if (is12Hour) (-0.8).sp else (-0.96).sp,
        fontFeatureSettings = "tnum",
    )
    val clockPeriodSize = 17.sp
    val clockAnnotated = if (clockPeriod == null) {
        AnnotatedString(clockLabel)
    } else {
        buildAnnotatedString {
            append(clockLabel)
            append(" ")
            withStyle(
                SpanStyle(
                    fontSize = clockPeriodSize,
                    fontWeight = FontWeight.W700,
                    letterSpacing = 0.sp,
                ),
            ) {
                append(clockPeriod)
            }
        }
    }
    Box(
        modifier = modifier.size(width = 260.dp, height = 160.dp),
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
                        color = colors.accent,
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
                        color = colors.accent,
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
        DiqotGlassSurface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-2).dp)
                .clip(pillShape)
                .clickable(
                    interactionSource = null,
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        haptic()
                        onOpenSchedule()
                    },
                ),
            shape = pillShape,
            recipe = DiqotGlassRecipe.Control,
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
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = upcomingLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.heroBadgeText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = DiqotIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.heroBadgeText.copy(alpha = 0.75f),
                    modifier = Modifier.size(16.dp),
                )
            }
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
                style = MaterialTheme.typography.bodySmall,
                color = colors.onHero.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = clockAnnotated,
                style = clockStyle,
                color = colors.onHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = countdownLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = colors.onHero.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun HeroPrayerTime(
    item: HomePrayerItem,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val highlight = item.isNext
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) colors.onHero else colors.heroMuted,
            fontWeight = if (highlight) FontWeight.W700 else FontWeight.W600,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = if (highlight) colors.accent else colors.onHero.copy(alpha = 0.86f),
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = item.timeText,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = if (highlight) colors.onHero else colors.onHero.copy(alpha = 0.92f),
            fontWeight = if (highlight) FontWeight.W700 else FontWeight.W600,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
