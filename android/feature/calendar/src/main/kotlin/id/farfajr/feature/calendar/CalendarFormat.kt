package id.farfajr.feature.calendar

import id.farfajr.core.nativebridge.CalendarEventKind
import id.farfajr.core.nativebridge.CalendarGregorianDate
import id.farfajr.core.nativebridge.CalendarHijriDate
import id.farfajr.core.nativebridge.CalendarMonthGrid
import id.farfajr.core.nativebridge.CalendarMonthMode

internal val CalendarHijriMonthNames = listOf(
    "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir", "Jumadil Awal", "Jumadil Akhir",
    "Rajab", "Sya'ban", "Ramadan", "Syawal", "Dzulqa'dah", "Dzulhijjah",
)

internal val CalendarGregorianMonthNames = listOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember",
)

private val CalendarGregorianMonthShort = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
)

private fun hijriMonthName(month: Int): String =
    CalendarHijriMonthNames[(month - 1).coerceIn(0, CalendarHijriMonthNames.lastIndex)]

private fun gregorianMonthName(month: Int): String =
    CalendarGregorianMonthNames[(month - 1).coerceIn(0, CalendarGregorianMonthNames.lastIndex)]

private fun gregorianMonthShort(month: Int): String =
    CalendarGregorianMonthShort[(month - 1).coerceIn(0, CalendarGregorianMonthShort.lastIndex)]

internal fun formatHijriDate(date: CalendarHijriDate): String =
    "${date.day} ${hijriMonthName(date.month)} ${date.year} H"

internal fun formatGregorianDate(date: CalendarGregorianDate): String =
    "${date.day} ${gregorianMonthName(date.month)} ${date.year}"

internal fun formatMonthTitle(mode: CalendarMonthMode, year: Int, month: Int): String = when (mode) {
    CalendarMonthMode.Hijri -> "${hijriMonthName(month)} $year H"
    CalendarMonthMode.Gregorian -> "${gregorianMonthName(month)} $year"
}

internal fun formatGregorianRange(start: CalendarGregorianDate, end: CalendarGregorianDate): String = when {
    start == end -> formatGregorianDate(start)
    start.year == end.year && start.month == end.month ->
        "${start.day}–${end.day} ${gregorianMonthName(start.month)} ${start.year}"
    start.year == end.year ->
        "${start.day} ${gregorianMonthShort(start.month)} – ${end.day} ${gregorianMonthShort(end.month)} ${start.year}"
    else ->
        "${start.day} ${gregorianMonthShort(start.month)} ${start.year} – " +
            "${end.day} ${gregorianMonthShort(end.month)} ${end.year}"
}

internal fun formatHijriRange(start: CalendarHijriDate, end: CalendarHijriDate): String = when {
    start == end -> formatHijriDate(start)
    start.year == end.year && start.month == end.month ->
        "${start.day}–${end.day} ${hijriMonthName(start.month)} ${start.year} H"
    start.year == end.year ->
        "${start.day} ${hijriMonthName(start.month)} – ${end.day} ${hijriMonthName(end.month)} ${start.year} H"
    else ->
        "${start.day} ${hijriMonthName(start.month)} ${start.year} – " +
            "${end.day} ${hijriMonthName(end.month)} ${end.year} H"
}

/** Subjudul rentang bulan: Hijriah menampilkan rentang Masehi, Masehi menampilkan rentang Hijriah. */
internal fun formatMonthSubtitle(grid: CalendarMonthGrid): String? {
    val first = grid.days.firstOrNull() ?: return null
    val last = grid.days.lastOrNull() ?: return null
    return when (grid.mode) {
        CalendarMonthMode.Hijri -> formatGregorianRange(first.gregorian, last.gregorian)
        CalendarMonthMode.Gregorian -> formatHijriRange(first.hijri, last.hijri)
    }
}

internal fun shiftMonth(year: Int, month: Int, delta: Int): Pair<Int, Int> {
    val total = year * 12 + (month - 1) + delta
    val nextYear = Math.floorDiv(total, 12)
    val nextMonth = Math.floorMod(total, 12) + 1
    return nextYear to nextMonth
}

internal fun eventKindLabel(kind: CalendarEventKind): String = when (kind) {
    CalendarEventKind.Holiday -> "Hari besar"
    CalendarEventKind.Observance -> "Peringatan"
}
