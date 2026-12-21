package id.farfajr.platform.widget

import android.content.Context
import id.farfajr.core.nativebridge.CalendarGregorianDate
import id.farfajr.core.nativebridge.CalendarNativeBridge
import id.farfajr.core.nativebridge.PrayerCalculationConfig
import id.farfajr.core.nativebridge.PrayerIhtiyatiConfig
import id.farfajr.core.nativebridge.PrayerLocation
import id.farfajr.core.nativebridge.PrayerNativeBridge
import id.farfajr.core.nativebridge.PrayerSlot
import id.farfajr.core.nativebridge.PrayerSlotKey
import id.farfajr.core.nativebridge.PrayerTimeStandard
import id.farfajr.core.preferences.PrayerCalculationSettings
import id.farfajr.core.preferences.PrayerTimeFormat
import id.farfajr.core.preferences.SettingsRepository
import id.farfajr.core.preferences.UserSettings
import id.farfajr.core.preferences.PrayerTimeStandard as SettingsTimeStandard
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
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
    val progressPercent: Int,
    val prayers: List<WidgetPrayerRow>,
)

/**
 * Menyusun data widget dari pengaturan tersimpan + Rust core (prayer-engine & calendar-engine):
 * waktu sholat 5 waktu hari ini, waktu sholat berikutnya, progres menuju waktu berikutnya,
 * dan tanggal Hijriah. Berjalan offline.
 */
internal object PrayerWidgetData {
    private val TrackedKeys = listOf(
        PrayerSlotKey.Fajr,
        PrayerSlotKey.Dhuhr,
        PrayerSlotKey.Asr,
        PrayerSlotKey.Maghrib,
        PrayerSlotKey.Isha,
    )

    private val HijriMonthNames = listOf(
        "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir", "Jumadil Awal", "Jumadil Akhir",
        "Rajab", "Sya'ban", "Ramadan", "Syawal", "Dzulqa'dah", "Dzulhijjah",
    )

    fun load(context: Context): PrayerWidgetSnapshot? {
        val settings = runCatching {
            runBlocking { SettingsRepository(context.applicationContext).settingsFlow.first() }
        }.getOrNull() ?: return null

        val location = PrayerLocation(
            name = settings.location.name,
            latitude = settings.location.latitude,
            longitude = settings.location.longitude,
            elevationM = settings.location.elevationM,
            timezone = settings.location.timezone,
        )
        val config = settings.prayer.toCalculationConfig()
        val standard = when (settings.prayer.timeStandard) {
            SettingsTimeStandard.LocalCivil -> PrayerTimeStandard.LocalCivil
            SettingsTimeStandard.Istiwak -> PrayerTimeStandard.Istiwak
            SettingsTimeStandard.Ghurubiyah -> PrayerTimeStandard.Ghurubiyah
        }
        val zone = runCatching { ZoneId.of(settings.location.timezone) }.getOrElse { ZoneId.systemDefault() }
        val today = LocalDate.now(zone)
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
            day.slots.filter { it.key in TrackedKeys }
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
        val rows = TrackedKeys.map { key ->
            val slot = todaySlots[key]
            WidgetPrayerRow(
                key = key,
                label = if (slot != null) prayerLabel(slot, todayIsFriday) else defaultLabel(key),
                timeText = slot?.let { formatDisplayTime(it.displayHhmm, settings.prayer.timeFormat) } ?: "--:--",
                isNext = nextIsToday && key == next.key,
            )
        }

        return PrayerWidgetSnapshot(
            locationName = settings.location.name.takeIf { it.isNotBlank() } ?: "Lokasi saat ini",
            hijriDateLabel = hijriDateLabel(settings),
            nextPrayerName = nextLabel,
            nextPrayerTime = formatDisplayTime(next.displayHhmm, settings.prayer.timeFormat),
            nextPrayerEpochSeconds = next.epochSeconds,
            progressPercent = progressPercent,
            prayers = rows,
        )
    }

    private fun prayerLabel(slot: PrayerSlot, isFriday: Boolean): String {
        return if (isFriday && slot.key == PrayerSlotKey.Dhuhr) "Jumat" else slot.label
    }

    private fun defaultLabel(key: PrayerSlotKey): String = when (key) {
        PrayerSlotKey.Fajr -> "Subuh"
        PrayerSlotKey.Dhuhr -> "Dzuhur"
        PrayerSlotKey.Asr -> "Ashar"
        PrayerSlotKey.Maghrib -> "Maghrib"
        PrayerSlotKey.Isha -> "Isya"
        else -> key.label
    }

    private fun hijriDateLabel(settings: UserSettings): String? {
        val zone = if (settings.general.dateFollowsPhoneZone) {
            ZoneId.systemDefault()
        } else {
            runCatching { ZoneId.of(settings.location.timezone) }.getOrDefault(ZoneId.systemDefault())
        }
        val date = LocalDate.now(zone)
        val converted = CalendarNativeBridge.gregorianToHijri(
            CalendarGregorianDate(date.year, date.monthValue, date.dayOfMonth)
        ).getOrNull() ?: return null
        val month = HijriMonthNames.getOrElse(converted.month - 1) { "" }
        return "${converted.day} $month ${converted.year} H"
    }

    private fun formatDisplayTime(hhmm: String, format: PrayerTimeFormat): String {
        if (format == PrayerTimeFormat.Clock24) return hhmm
        val parts = hhmm.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return hhmm
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: return hhmm
        val hour12 = if (hour % 12 == 0) 12 else hour % 12
        val suffix = if (hour < 12) "AM" else "PM"
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, suffix)
    }

    private fun PrayerCalculationSettings.toCalculationConfig(): PrayerCalculationConfig {
        return PrayerCalculationConfig(
            methodId = methodId,
            fajrAngle = fajrAngle,
            ishaAngle = ishaAngle,
            maghribAngle = maghribAngle,
            asrShadowFactor = asrShadowFactor,
            imsakMinutesBeforeFajr = imsakMinutesBeforeFajr,
            dhuhaMinutesAfterSunrise = dhuhaMinutesAfterSunrise,
            ihtiyati = PrayerIhtiyatiConfig(
                imsak = ihtiyati.imsak,
                fajr = ihtiyati.fajr,
                sunrise = ihtiyati.sunrise,
                dhuha = ihtiyati.dhuha,
                dhuhr = ihtiyati.dhuhr,
                asr = ihtiyati.asr,
                maghrib = ihtiyati.maghrib,
                isha = ihtiyati.isha,
            ),
            altitudeCorrection = altitudeCorrection,
        )
    }
}
