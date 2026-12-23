package id.far.diqot.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.far.diqot.core.designsystem.DiqotTheme

/**
 * Emblem Diqot (buku terbuka bertumpuk + 6 batang waveform + busur jam setengah lingkaran
 * di kanan dengan angka 12–6), digambar ulang sebagai vector Compose mengikuti ikon peluncur.
 * Koordinat memakai ruang sumber 432×432 piksel (sama dengan `ic_launcher_foreground.png`).
 */
private const val EmblemViewUnits = 220f
private const val EmblemCenterX = 229.5f
private const val EmblemCenterY = 215.5f
private const val BarCenterY = 197f

internal const val WaveBarCount = 6
internal const val ClockNumeralCount = 7

internal val EmblemWhite = Color(0xFFFFFFFF)
private val EmblemShadow = Color(0xFF014433)

private data class WaveBar(val cx: Float, val halfWidth: Float, val halfHeight: Float)

// Urutan kiri → kanan; tinggi mengikuti ikon: pendek, tinggi, sedang, tertinggi, tinggi, pendek.
private val WaveBars = listOf(
    WaveBar(187.6f, 2.3f, 6.5f),
    WaveBar(198.0f, 2.5f, 16.0f),
    WaveBar(209.0f, 2.5f, 7.5f),
    WaveBar(221.0f, 2.7f, 25.5f),
    WaveBar(233.0f, 2.6f, 14.5f),
    WaveBar(243.7f, 2.7f, 6.5f),
)

private val ClockNumerals = listOf(
    "12" to Offset(215f, 140.5f),
    "1" to Offset(252.5f, 152f),
    "2" to Offset(278.5f, 177.5f),
    "3" to Offset(290.5f, 215.5f),
    "4" to Offset(278.5f, 252.5f),
    "5" to Offset(252.5f, 279.5f),
    "6" to Offset(215f, 290.5f),
)

private fun lerp(a: Offset, b: Offset, t: Float): Offset =
    Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

/** Wajah buku: belah ketupat putih dengan sudut membulat. */
private fun buildFacePath(): Path {
    val points = listOf(
        Offset(216f, 153.2f),
        Offset(280.4f, 196.5f),
        Offset(216f, 239.8f),
        Offset(151.8f, 196.5f),
    )
    val corner = 0.16f
    return Path().apply {
        for (index in points.indices) {
            val previous = points[(index + 3) % points.size]
            val current = points[index]
            val next = points[(index + 1) % points.size]
            val start = lerp(current, previous, corner)
            val end = lerp(current, next, corner)
            if (index == 0) moveTo(start.x, start.y) else lineTo(start.x, start.y)
            quadraticTo(current.x, current.y, end.x, end.y)
        }
        close()
    }
}

/** Lipatan kiri + tumpukan halaman berbentuk V di bawah wajah buku. */
private fun buildPageStackPath(shiftY: Float = 0f): Path = Path().apply {
    moveTo(154.2f, 197f + shiftY)
    lineTo(154.2f, 216.5f + shiftY)
    lineTo(216f, 260f + shiftY)
    lineTo(277.8f, 218f + shiftY)
}

/** Bulan sabit jam di sisi kanan: busur luar 12 → 6 lalu busur dalam kembali 6 → 12. */
private fun buildClockArcPath(): Path {
    val outerCx = 219.8f
    val outerCy = 215f
    val outerR = 89.2f
    val innerCx = 211.7f
    val innerCy = 215f
    val innerR = 88.3f
    return Path().apply {
        arcTo(
            rect = Rect(outerCx - outerR, outerCy - outerR, outerCx + outerR, outerCy + outerR),
            startAngleDegrees = -99.6f,
            sweepAngleDegrees = 199.2f,
            forceMoveTo = true,
        )
        arcTo(
            rect = Rect(innerCx - innerR, innerCy - innerR, innerCx + innerR, innerCy + innerR),
            startAngleDegrees = 94.4f,
            sweepAngleDegrees = -188.8f,
            forceMoveTo = false,
        )
        close()
    }
}

/**
 * @param bookAlpha 0..1 untuk bagian buku (bayangan, halaman, wajah).
 * @param barProgress progres tumbuh tiap batang waveform (indeks 0..5, kiri → kanan).
 * @param arcProgress 0..1 sapuan busur jam dari atas (12) ke bawah (6).
 * @param numeralProgress progres munculnya angka 12, 1, 2, 3, 4, 5, 6.
 * @param cutoutColor warna latar di belakang emblem; batang waveform diukir dengan warna ini.
 */
@Composable
internal fun DiqotEmblem(
    modifier: Modifier = Modifier,
    bookAlpha: Float = 1f,
    barProgress: (Int) -> Float = { 1f },
    arcProgress: Float = 1f,
    numeralProgress: (Int) -> Float = { 1f },
    cutoutColor: Color = Color(0xFF006450),
) {
    val facePath = remember { buildFacePath() }
    val pageStackPath = remember { buildPageStackPath() }
    val shadowStackPath = remember { buildPageStackPath(shiftY = 11.5f) }
    val clockArcPath = remember { buildClockArcPath() }

    val textMeasurer = rememberTextMeasurer()
    val fontFamily = DiqotTheme.fonts.latin
    val density = LocalDensity.current
    val numeralStyle = remember(fontFamily, density) {
        with(density) {
            TextStyle(
                fontFamily = fontFamily,
                fontWeight = FontWeight.W700,
                fontSize = 16.4f.toSp(),
                letterSpacing = 0.sp,
            )
        }
    }
    val numeralLayouts = remember(textMeasurer, numeralStyle) {
        ClockNumerals.map { (label, _) -> textMeasurer.measure(label, numeralStyle) }
    }

    Canvas(modifier = modifier.size(220.dp)) {
        val unit = size.minDimension / EmblemViewUnits
        withTransform({
            translate(size.width / 2f, size.height / 2f)
            scale(unit, unit, pivot = Offset.Zero)
            translate(-EmblemCenterX, -EmblemCenterY)
        }) {
            val base = bookAlpha.coerceIn(0f, 1f)
            if (base > 0.001f) {
                drawPath(
                    path = shadowStackPath,
                    color = EmblemShadow.copy(alpha = 0.94f * base),
                    style = Stroke(width = 9.6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawPath(
                    path = pageStackPath,
                    color = EmblemWhite.copy(alpha = base),
                    style = Stroke(width = 8.6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawPath(path = facePath, color = EmblemWhite.copy(alpha = base))
            }

            WaveBars.forEachIndexed { index, bar ->
                val progress = barProgress(index).coerceIn(0f, 1f)
                if (progress > 0.001f) {
                    val half = bar.halfHeight * progress
                    drawLine(
                        color = cutoutColor,
                        start = Offset(bar.cx, BarCenterY - half),
                        end = Offset(bar.cx, BarCenterY + half),
                        strokeWidth = bar.halfWidth * 2f,
                        cap = StrokeCap.Round,
                    )
                }
            }

            val arc = arcProgress.coerceIn(0f, 1f)
            if (arc > 0.001f) {
                clipRect(left = 190f, top = 112f, right = 322f, bottom = 112f + 206f * arc) {
                    drawPath(path = clockArcPath, color = EmblemWhite)
                }
            }

            ClockNumerals.forEachIndexed { index, (_, center) ->
                val progress = numeralProgress(index).coerceIn(0f, 1f)
                if (progress > 0.001f) {
                    val layout = numeralLayouts[index]
                    val topLeft = Offset(
                        x = center.x - layout.size.width / 2f,
                        y = center.y - layout.size.height / 2f,
                    )
                    drawText(
                        textLayoutResult = layout,
                        color = EmblemWhite,
                        topLeft = topLeft,
                        alpha = progress,
                    )
                }
            }
        }
    }
}
