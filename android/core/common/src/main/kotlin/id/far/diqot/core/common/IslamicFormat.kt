package id.far.diqot.core.common

import id.far.diqot.core.nativebridge.CalendarGregorianDate
import id.far.diqot.core.nativebridge.CalendarHijriDate
import id.far.diqot.core.nativebridge.CalendarNativeBridge
import id.far.diqot.core.nativebridge.PrayerSlot
import id.far.diqot.core.nativebridge.PrayerSlotKey
import id.far.diqot.core.nativebridge.PrayerTimeStandard as NativePrayerTimeStandard
import id.far.diqot.core.preferences.PrayerTimeFormat
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.util.Locale

/** Nama bulan Hijriah Indonesia — sumber tunggal untuk Beranda, Kalender, dan widget. */
val HijriMonthNames: List<String> = listOf(
    "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir", "Jumadil Awal", "Jumadil Akhir",
    "Rajab", "Sya'ban", "Ramadan", "Syawal", "Dzulqa'dah", "Dzulhijjah",
)

private fun hijriMonthName(month: Int): String =
    HijriMonthNames[(month - 1).coerceIn(0, HijriMonthNames.lastIndex)]

fun formatHijriDate(day: Int, month: Int, year: Int): String =
    "$day ${hijriMonthName(month)} $year H"

fun formatHijriDate(date: CalendarHijriDate): String =
    formatHijriDate(date.day, date.month, date.year)

/**
 * Tanggal Hijriah (Umm al-Qura) dengan nama bulan Indonesia.
 * Sumber utama Rust core (`calendar-engine`), fallback `java.time`; null bila keduanya gagal.
 */
fun hijriDateLabel(date: LocalDate): String? {
    val converted = CalendarNativeBridge.gregorianToHijri(
        CalendarGregorianDate(date.year, date.monthValue, date.dayOfMonth)
    ).getOrNull()
    if (converted != null) return formatHijriDate(converted)
    return runCatching {
        val hijri = HijrahDate.from(date)
        formatHijriDate(
            day = hijri.get(ChronoField.DAY_OF_MONTH),
            month = hijri.get(ChronoField.MONTH_OF_YEAR),
            year = hijri.get(ChronoField.YEAR),
        )
    }.getOrNull()
}

/** Seperti [hijriDateLabel], tetapi jatuh ke tanggal Masehi Indonesia bila konversi gagal. */
fun hijriDateLabelOrGregorian(date: LocalDate): String {
    return hijriDateLabel(date)
        ?: date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("id", "ID")))
}

/** Format jam tampilan sesuai preferensi 24/12 jam. */
fun formatDisplayTime(hhmm: String, format: PrayerTimeFormat): String {
    if (format == PrayerTimeFormat.Clock24) return hhmm
    val parts = hhmm.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: return hhmm
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: return hhmm
    val hour12 = if (hour % 12 == 0) 12 else hour % 12
    val suffix = if (hour < 12) "AM" else "PM"
    val second = parts.getOrNull(2)?.toIntOrNull()
    return if (second == null) String.format(Locale.US, "%d:%02d %s", hour12, minute, suffix)
    else String.format(Locale.US, "%d:%02d:%02d %s", hour12, minute, second, suffix)
}

/** Jam realtime dengan detik; [period] berisi AM/PM untuk format 12 jam atau null untuk 24 jam. */
data class ClockDisplay(val time: String, val period: String?)

fun formatClockDisplay(hour: Int, minute: Int, second: Int, format: PrayerTimeFormat): ClockDisplay {
    return if (format == PrayerTimeFormat.Clock24) {
        ClockDisplay(String.format(Locale.US, "%02d:%02d:%02d", hour, minute, second), null)
    } else {
        val hour12 = if (hour % 12 == 0) 12 else hour % 12
        val period = if (hour < 12) "AM" else "PM"
        ClockDisplay(String.format(Locale.US, "%d:%02d:%02d", hour12, minute, second), period)
    }
}

/** Label waktu sholat; Dzuhur di hari Jumat ditampilkan "Jumat". */
fun prayerLabel(slot: PrayerSlot, isFriday: Boolean): String =
    if (isFriday && slot.key == PrayerSlotKey.Dhuhr) "Jumat" else slot.label

fun prayerLabel(key: PrayerSlotKey, isFriday: Boolean): String =
    if (isFriday && key == PrayerSlotKey.Dhuhr) "Jumat" else key.label

fun indonesianZoneLabel(timezoneId: String): String = when (timezoneId) {
    "Asia/Jakarta", "Asia/Pontianak" -> "WIB"
    "Asia/Makassar" -> "WITA"
    "Asia/Jayapura" -> "WIT"
    else -> "W.S"
}

fun prayerZoneBadge(standard: NativePrayerTimeStandard, timezoneId: String): String = when (standard) {
    NativePrayerTimeStandard.LocalCivil -> indonesianZoneLabel(timezoneId)
    NativePrayerTimeStandard.Istiwak -> "WIS"
    NativePrayerTimeStandard.Ghurubiyah -> "Ghurubiyah"
}
