package id.far.diqot.feature.home

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotBottomSheet
import id.far.diqot.core.nativebridge.PrayerDay
import id.far.diqot.core.preferences.CardSize
import id.far.diqot.core.preferences.PrayerTimeFormat

/**
 * Bottom sheet "Jadwal lengkap": satu-satunya tempat daftar lengkap waktu sholat di Beranda.
 * Dibuka dari pil "Menuju …" atau baris lima waktu di hero; geser kiri/kanan untuk kemarin/besok.
 */
@Composable
internal fun HomeScheduleSheet(
    schedule: PrayerDay?,
    title: String,
    nowEpochSeconds: Long,
    nextEpochSeconds: Long?,
    isToday: Boolean,
    isFriday: Boolean,
    timeFormat: PrayerTimeFormat,
    standardLabel: String,
    showImsakDhuha: Boolean,
    markNextPrayer: Boolean,
    cardSize: CardSize,
    swipeEnabled: Boolean,
    methodSummary: String?,
    error: String?,
    onSwipeDay: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val thresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
    val swipeModifier = if (swipeEnabled) {
        Modifier.pointerInput(swipeEnabled) {
            var dragTotal = 0f
            detectHorizontalDragGestures(
                onDragStart = { dragTotal = 0f },
                onHorizontalDrag = { _, dragAmount -> dragTotal += dragAmount },
                onDragEnd = {
                    when {
                        dragTotal <= -thresholdPx -> onSwipeDay(1)
                        dragTotal >= thresholdPx -> onSwipeDay(-1)
                    }
                },
                onDragCancel = { dragTotal = 0f },
            )
        }
    } else {
        Modifier
    }

    DiqotBottomSheet(onDismissRequest = onDismiss, scrollable = true) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Jadwal lengkap",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = if (swipeEnabled) {
                    "Geser kiri atau kanan untuk melihat kemarin & besok."
                } else {
                    "Waktu sholat hari ini."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(swipeModifier),
        ) {
            if (schedule != null) {
                HomeScheduleSection(
                    schedule = schedule,
                    title = title,
                    nowEpochSeconds = nowEpochSeconds,
                    nextEpochSeconds = nextEpochSeconds,
                    isToday = isToday,
                    isFriday = isFriday,
                    timeFormat = timeFormat,
                    standardLabel = standardLabel,
                    showImsakDhuha = showImsakDhuha,
                    markNextPrayer = markNextPrayer,
                    cardSize = cardSize,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Text(
                    text = "Jadwal belum tersedia untuk hari ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }
        HomeFootnote(
            methodSummary = methodSummary,
            error = error,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
