package id.far.diqot.feature.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.kyant.shapes.RoundedRectangle

/** Persegi membulat continuous curvature (Kyant0/Shapes) untuk ornamen siluet. */
private fun DrawScope.drawSoftRoundRect(
    color: Color,
    topLeft: Offset,
    rectSize: Size,
    cornerRadiusPx: Float,
) {
    val outline = RoundedRectangle(cornerRadiusPx.toDp()).createOutline(rectSize, layoutDirection, this)
    translate(left = topLeft.x, top = topLeft.y) {
        drawOutline(outline, color)
    }
}

/** Siluet masjid dekoratif (kubah & menara) di dasar hero. */
internal fun DrawScope.drawMosqueSkyline(
    silhouette: Color,
    baseY: Float,
) {
    val w = size.width

    fun minaret(cx: Float, height: Float, width: Float) {
        val half = width / 2f
        val top = baseY - height
        drawSoftRoundRect(
            color = silhouette,
            topLeft = Offset(cx - width * 0.28f, top + height * 0.16f),
            rectSize = Size(width * 0.56f, height * 0.86f),
            cornerRadiusPx = width * 0.18f,
        )
        drawSoftRoundRect(
            color = silhouette,
            topLeft = Offset(cx - half, top + height * 0.32f),
            rectSize = Size(width, height * 0.055f),
            cornerRadiusPx = half * 0.5f,
        )
        drawSoftRoundRect(
            color = silhouette,
            topLeft = Offset(cx - half * 0.82f, top + height * 0.52f),
            rectSize = Size(width * 0.82f, height * 0.045f),
            cornerRadiusPx = half * 0.5f,
        )
        val cap = Path().apply {
            moveTo(cx - width * 0.32f, top + height * 0.18f)
            quadraticBezierTo(cx - width * 0.30f, top + height * 0.03f, cx, top - height * 0.06f)
            quadraticBezierTo(cx + width * 0.30f, top + height * 0.03f, cx + width * 0.32f, top + height * 0.18f)
            close()
        }
        drawPath(cap, silhouette)
        drawLine(
            color = silhouette,
            start = Offset(cx, top - height * 0.06f),
            end = Offset(cx, top - height * 0.14f),
            strokeWidth = 1.3.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    fun dome(cx: Float, width: Float, height: Float, drumHeight: Float) {
        val drumWidth = width * 0.78f
        drawSoftRoundRect(
            color = silhouette,
            topLeft = Offset(cx - drumWidth / 2f, baseY - drumHeight),
            rectSize = Size(drumWidth, drumHeight + 2f),
            cornerRadiusPx = 2.dp.toPx(),
        )
        val topY = baseY - drumHeight
        val path = Path().apply {
            moveTo(cx - width / 2f, topY + 0.5f)
            cubicTo(
                cx - width / 2f, topY - height * 0.62f,
                cx - width * 0.26f, topY - height * 0.74f,
                cx, topY - height,
            )
            cubicTo(
                cx + width * 0.26f, topY - height * 0.74f,
                cx + width / 2f, topY - height * 0.62f,
                cx + width / 2f, topY + 0.5f,
            )
            close()
        }
        drawPath(path, silhouette)
        val apexY = topY - height
        drawLine(
            color = silhouette,
            start = Offset(cx, apexY),
            end = Offset(cx, apexY - 8.dp.toPx()),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = silhouette,
            radius = 1.7.dp.toPx(),
            center = Offset(cx, apexY - 2.5.dp.toPx()),
        )
    }

    minaret(cx = w * 0.08f, height = 106.dp.toPx(), width = 11.dp.toPx())
    dome(cx = w * 0.225f, width = 62.dp.toPx(), height = 40.dp.toPx(), drumHeight = 26.dp.toPx())
    dome(cx = w * 0.365f, width = 40.dp.toPx(), height = 27.dp.toPx(), drumHeight = 18.dp.toPx())
    dome(cx = w * 0.60f, width = 108.dp.toPx(), height = 64.dp.toPx(), drumHeight = 40.dp.toPx())
    dome(cx = w * 0.80f, width = 50.dp.toPx(), height = 34.dp.toPx(), drumHeight = 22.dp.toPx())
    minaret(cx = w * 0.925f, height = 94.dp.toPx(), width = 10.dp.toPx())
}
