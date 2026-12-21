package id.farfajr.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrDialog
import id.farfajr.core.designsystem.components.FarFajrPrimaryButton
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.preferences.PerformanceMode
import kotlin.math.roundToInt

private data class BenchmarkResult(
    val fps: Int,
    val jankPercent: Int,
    val recommended: PerformanceMode,
) {
    val summary: String get() = "cocok ${recommended.label}, $fps fps"
}

/**
 * Tes ponsel: mengukur laju frame nyata selama ±2 detik dengan frame clock Compose.
 * Hasil dipakai untuk merekomendasikan mode performa (Maksimal / Seimbang / Hemat).
 */
@Composable
internal fun PerformanceBenchmarkDialog(
    onDismiss: () -> Unit,
    onApplyRecommendation: (fps: Int, summary: String, recommended: PerformanceMode) -> Unit,
) {
    val colors = FarFajrTheme.colors
    var progress by remember { mutableFloatStateOf(0f) }
    var result by remember { mutableStateOf<BenchmarkResult?>(null) }

    LaunchedEffect(Unit) {
        val durationNanos = 2_000_000_000L
        val start = withFrameNanos { it }
        var last = start
        val intervals = ArrayList<Long>()
        while (true) {
            val now = withFrameNanos { it }
            val delta = now - last
            if (delta > 0L) {
                intervals += delta
                last = now
            }
            val elapsed = now - start
            progress = (elapsed.toFloat() / durationNanos).coerceIn(0f, 1f)
            if (elapsed >= durationNanos) break
        }
        val elapsedSec = ((last - start) / 1_000_000_000.0).coerceAtLeast(0.001)
        val fps = (intervals.size / elapsedSec).roundToInt().coerceAtLeast(1)
        val sorted = intervals.sorted()
        val median = sorted.getOrElse(sorted.size / 2) { 16_666_667L }.coerceAtLeast(1L)
        val janky = intervals.count { it > median * 2L }
        val jankPercent = if (intervals.isEmpty()) 0 else janky * 100 / intervals.size
        val recommended = when {
            fps >= 55 && jankPercent <= 10 -> PerformanceMode.Max
            fps >= 38 -> PerformanceMode.Balanced
            else -> PerformanceMode.Low
        }
        result = BenchmarkResult(fps = fps, jankPercent = jankPercent, recommended = recommended)
    }

    val currentResult = result
    FarFajrDialog(
        onDismissRequest = onDismiss,
        title = "Tes ponsel",
        icon = FarFajrIcons.Speed,
        message = if (currentResult == null) {
            "Mengukur laju frame ponsel selama 2 detik. Biarkan layar ini terbuka."
        } else {
            "Rata-rata ${currentResult.fps} fps dengan ${currentResult.jankPercent}% frame tersendat. Rekomendasi: mode ${currentResult.recommended.label}."
        },
        buttons = {
            if (currentResult == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(FarFajrRadius.Pill))
                        .background(colors.surfaceMuted),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                            .height(8.dp)
                            .clip(RoundedCornerShape(FarFajrRadius.Pill))
                            .background(colors.primary),
                    )
                }
                Text(
                    text = "${(progress * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                FarFajrPrimaryButton(
                    text = "Terapkan mode ${currentResult.recommended.label}",
                    onClick = {
                        onApplyRecommendation(
                            currentResult.fps,
                            currentResult.summary,
                            currentResult.recommended,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            FarFajrTonalButton(
                text = if (currentResult == null) "Batalkan" else "Tutup",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    )
}
