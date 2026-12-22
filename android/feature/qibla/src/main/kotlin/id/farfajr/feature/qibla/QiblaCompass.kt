package id.farfajr.feature.qibla

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.farfajr.core.designsystem.FarFajrShapes
import id.farfajr.core.designsystem.FarFajrTheme
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dial kompas arah kiblat:
 * - piringan & angka mata angin berputar mengikuti arah hadap ponsel (`headingDegrees` dari Utara sejati);
 * - penunjuk tetap di atas = arah pandang ponsel;
 * - panah & lencana Ka'bah menempel pada arah kiblat (`qiblaBearingDegrees`) dan akan sejajar
 *   dengan penunjuk atas saat ponsel menghadap kiblat;
 * - saat `aligned`, lencana membesar dan muncul cincin aksen.
 */
@Composable
internal fun QiblaCompassDial(
    headingDegrees: Float?,
    qiblaBearingDegrees: Float,
    aligned: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val heading = headingDegrees ?: 0f
    val alignedScale by animateFloatAsState(
        targetValue = if (aligned) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 320f),
        label = "qiblaAlignedScale",
    )
    val textMeasurer = rememberTextMeasurer()
    val labelStyle: TextStyle = MaterialTheme.typography.titleSmall.copy(
        fontWeight = FontWeight.W700,
        fontSize = 15.sp,
    )
    val cardinalLayouts = remember(textMeasurer, labelStyle) {
        listOf("U" to 0f, "T" to 90f, "S" to 180f, "B" to 270f).associate { (label, angle) ->
            label to (textMeasurer.measure(AnnotatedString(label), labelStyle) to angle)
        }
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f + 4.dp.toPx()
        val radius = size.minDimension / 2f - 16.dp.toPx()

        // Piringan dial.
        drawCircle(color = colors.canvas, radius = radius, center = Offset(cx, cy))

        // Halo lembut saat sudah menghadap kiblat.
        if (alignedScale > 0.01f) {
            drawCircle(
                color = colors.accent.copy(alpha = 0.20f * alignedScale),
                radius = radius * (0.80f + 0.04f * alignedScale),
                center = Offset(cx, cy),
            )
        }

        // Tick derajat setiap 15° (utama tiap 90°, sedang tiap 45°).
        val tickOuter = radius - 6.dp.toPx()
        for (angle in 0 until 360 step 15) {
            val radians = Math.toRadians((angle - heading).toDouble())
            val isMajor = angle % 90 == 0
            val isMedium = angle % 45 == 0
            val tickLength = when {
                isMajor -> 12.dp.toPx()
                isMedium -> 8.dp.toPx()
                else -> 5.dp.toPx()
            }
            val tickColor = when {
                isMajor -> colors.accentText
                isMedium -> colors.textTertiary.copy(alpha = 0.72f)
                else -> colors.textTertiary.copy(alpha = 0.42f)
            }
            drawLine(
                color = tickColor,
                start = polar(cx, cy, tickOuter - tickLength, radians),
                end = polar(cx, cy, tickOuter, radians),
                strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // Huruf mata angin: U(0°) T(90°) S(180°) B(270°).
        val labelRadius = radius - 35.dp.toPx()
        cardinalLayouts.forEach { (label, pair) ->
            val (layout, worldAngle) = pair
            val radians = Math.toRadians((worldAngle - heading).toDouble())
            val position = polar(cx, cy, labelRadius, radians)
            drawText(
                textLayoutResult = layout,
                color = if (label == "U") colors.accentText else colors.textSecondary,
                topLeft = Offset(
                    position.x - layout.size.width / 2f,
                    position.y - layout.size.height / 2f,
                ),
            )
        }

        // Penunjuk tetap di puncak dial = arah pandang atas ponsel.
        val pointerTipY = cy - radius - 1.dp.toPx()
        val pointerPath = Path().apply {
            moveTo(cx, pointerTipY)
            lineTo(cx - 7.dp.toPx(), pointerTipY - 8.dp.toPx())
            lineTo(cx + 7.dp.toPx(), pointerTipY - 8.dp.toPx())
            close()
        }
        drawPath(pointerPath, color = if (aligned) colors.accentText else colors.textTertiary)

        // Arah kiblat di layar = bearing kiblat − arah hadap ponsel.
        val qiblaRadians = Math.toRadians((qiblaBearingDegrees - heading).toDouble())
        val markerDistance = radius - 20.dp.toPx()
        val markerCenter = polar(cx, cy, markerDistance, qiblaRadians)
        val badgeRadius = 15.dp.toPx() * (1f + 0.14f * alignedScale)

        // Cincin aksen saat sudah terarah.
        if (alignedScale > 0.01f) {
            drawCircle(
                color = colors.accentText.copy(alpha = 0.30f * alignedScale),
                radius = badgeRadius + 7.dp.toPx() * alignedScale,
                center = markerCenter,
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        // Panah dari dekat pusat menuju lencana Ka'bah.
        val shaftStart = polar(cx, cy, 58.dp.toPx(), qiblaRadians)
        val tipDistance = markerDistance - 21.dp.toPx()
        val headLength = 11.dp.toPx()
        val headHalfWidth = 6.5.dp.toPx()
        val shaftEnd = polar(cx, cy, tipDistance - headLength, qiblaRadians)
        drawLine(
            color = colors.accentText,
            start = shaftStart,
            end = shaftEnd,
            strokeWidth = (4.dp.toPx() + 1.dp.toPx() * alignedScale),
            cap = StrokeCap.Round,
        )
        val tip = polar(cx, cy, tipDistance, qiblaRadians)
        val headBase = polar(cx, cy, tipDistance - headLength, qiblaRadians)
        val ux = sin(qiblaRadians).toFloat()
        val uy = -cos(qiblaRadians).toFloat()
        val px = -uy
        val py = ux
        val headPath = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(headBase.x + px * headHalfWidth, headBase.y + py * headHalfWidth)
            lineTo(headBase.x - px * headHalfWidth, headBase.y - py * headHalfWidth)
            close()
        }
        drawPath(headPath, color = colors.accentText)

        // Lencana Ka'bah: lingkaran aksen + siluet kubus dengan pita emas.
        drawCircle(color = colors.accentText, radius = badgeRadius, center = markerCenter)
        val glyphColor = if (colors.isDark) colors.onAccent else colors.onPrimary
        val cubeHalf = 6.5.dp.toPx() * (1f + 0.10f * alignedScale)
        val cubeOutline = FarFajrShapes.rounded(1.6.dp).createOutline(
            size = Size(cubeHalf * 2f, cubeHalf * 2f),
            layoutDirection = layoutDirection,
            density = this,
        )
        translate(left = markerCenter.x - cubeHalf, top = markerCenter.y - cubeHalf) {
            drawOutline(cubeOutline, glyphColor)
        }
        val bandY = markerCenter.y - cubeHalf * 0.45f
        drawLine(
            color = colors.accentText,
            start = Offset(markerCenter.x - cubeHalf, bandY),
            end = Offset(markerCenter.x + cubeHalf, bandY),
            strokeWidth = 1.8.dp.toPx(),
        )
    }
}

private fun polar(cx: Float, cy: Float, radius: Float, radians: Double): Offset = Offset(
    x = cx + radius * sin(radians).toFloat(),
    y = cy - radius * cos(radians).toFloat(),
)
