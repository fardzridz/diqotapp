package id.far.diqot.platform.widget

import android.content.Context
import id.far.diqot.core.common.ObligatoryPrayerKeys
import id.far.diqot.core.common.formatDisplayTime
import id.far.diqot.core.common.visibleOnSchedule
import id.far.diqot.core.common.hijriDateLabel
import id.far.diqot.core.common.prayerLabel
import id.far.diqot.core.common.toCalculationConfig
import id.far.diqot.core.common.toNativeStandard
import id.far.diqot.core.common.toPrayerLocation
import id.far.diqot.core.preferences.GENERIC_LOCATION_CURRENT
import id.far.diqot.core.preferences.SettingsRepository
import id.far.diqot.core.preferences.dateZone
import id.far.diqot.core.preferences.timezoneOrSystem
import id.far.diqot.core.nativebridge.PrayerNativeBridge
import id.far.diqot.core.nativebridge.PrayerSlotKey
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import kotlin.math.roundToInt

internal data class WidgetPrayerRow(
    val key: PrayerSlotKey,
    val label: String,
    val timeText: String,
    val isNext: Boolean,
)

internal data class PrayerWidgetSnapshot(
    val locationName: String,
    val hijriDateLabel: String?,
    val nextPrayerName: String,
    val nextPrayerTime: String,
    val nextPrayerEpochSeconds: Long,
    /** Waktu refresh berikutnya: waktu sholat berikutnya atau tengah malam (zona jadwal/tanggal). */
    val nextRefreshEpochSeconds: Long,
    val progressPercent: Int,
    val prayers: List<WidgetPrayerRow>,
)

/**
 * Menyusun data widget dari pengaturan tersimpan + Rust core (prayer-engine & calendar-engine):
 * waktu sholat 5 waktu hari ini, waktu sholat berikutnya, progres menuju waktu berikutnya,
 * dan tanggal Hijriah. Berjalan offline. Semua pemetaan & format memakai `:core:common`
 * agar sama persis dengan Beranda dan alarm.
 */
internal object PrayerWidgetData {
    suspend fun load(context: Context): PrayerWidgetSnapshot? {
        val settings = runCatching {
            SettingsRepository(context.applicationContext).current()
        }.getOrNull() ?: return null

        val location = settings.toPrayerLocation()
        val config = settings.prayer.toCalculationConfig()
        val standard = settings.prayer.timeStandard.toNativeStandard()
        val zone = timezoneOrSystem(settings.location.timezone)
        val dateZone = settings.dateZone()
        val today = LocalDate.now(zone)
        val todayDate = LocalDate.now(dateZone)
        val dates = listOf(today.minusDays(1), today, today.plusDays(1))
        val schedules = dates.map { date ->
            PrayerNativeBridge.computeDay(
                location = location,
                dateLocal = date.toString(),
                config = config,
                standard = standard,
            ).getOrNull()
        }
        val todaySchedule = schedules[1] ?: return null
        val todaySlots = todaySchedule.slots.associateBy { it.key }

        val nowMillis = System.currentTimeMillis()
        val nowSeconds = nowMillis / 1000L
        val occurrences = schedules.filterNotNull().flatMap { day ->
            day.slots.filter { it.key.visibleOnSchedule(settings.appearance.showImsakDhuha) }
        }
        val next = occurrences.firstOrNull { it.epochSeconds > nowSeconds } ?: return null
        val previous = occurrences.lastOrNull { it.epochSeconds <= nowSeconds }

        val nextMillis = next.epochSeconds * 1000L
        val previousMillis = previous?.epochSeconds?.times(1000L) ?: (nextMillis - 6 * 60 * 60 * 1000L)
        val span = (nextMillis - previousMillis).coerceAtLeast(1L)
        val elapsed = (nowMillis - previousMillis).coerceIn(0L, span)
        val progressPercent = ((elapsed.toDouble() / span.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)

        val nextZoned = Instant.ofEpochSecond(next.epochSeconds).atZone(zone)
        val nextIsToday = nextZoned.toLocalDate() == today
        val nextLabel = prayerLabel(next, nextZoned.dayOfWeek == DayOfWeek.FRIDAY)
        val todayIsFriday = today.dayOfWeek == DayOfWeek.FRIDAY
        val rows = ObligatoryPrayerKeys.map { key ->
            val slot = todaySlots[key]
            WidgetPrayerRow(
                key = key,
                label = prayerLabel(key, todayIsFriday),
                timeText = slot?.let { formatDisplayTime(it.displayHhmm, settings.prayer.timeFormat) } ?: "--:--",
                isNext = nextIsToday && key == next.key,
            )
        }

        // Segarkan juga saat tengah malam (zona jadwal & zona tanggal) agar tanggal Hijriah
        // serta jadwal "hari ini" tidak basi setelah Isya sampai menunggu Subuh berikutnya.
        val nextScheduleMidnight = today.plusDays(1).atStartOfDay(zone).toEpochSecond()
        val nextDateMidnight = todayDate.plusDays(1).atStartOfDay(dateZone).toEpochSecond()
        val nextRefreshEpochSeconds = minOf(
            next.epochSeconds + 1L,
            nextScheduleMidnight + 1L,
            nextDateMidnight + 1L,
        )

        return PrayerWidgetSnapshot(
            locationName = settings.location.name.takeIf { it.isNotBlank() } ?: GENERIC_LOCATION_CURRENT,
            hijriDateLabel = hijriDateLabel(todayDate),
            nextPrayerName = nextLabel,
            nextPrayerTime = formatDisplayTime(next.displayHhmmss, settings.prayer.timeFormat),
            nextPrayerEpochSeconds = next.epochSeconds,
            nextRefreshEpochSeconds = nextRefreshEpochSeconds,
            progressPercent = progressPercent,
            prayers = rows,
        )
    }
}
