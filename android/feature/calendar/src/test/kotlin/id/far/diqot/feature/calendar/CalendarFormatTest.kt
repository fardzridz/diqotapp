package id.far.diqot.feature.calendar

import id.far.diqot.core.common.formatHijriDate
import id.far.diqot.core.nativebridge.CalendarEventKind
import id.far.diqot.core.nativebridge.CalendarGregorianDate
import id.far.diqot.core.nativebridge.CalendarHijriDate
import id.far.diqot.core.nativebridge.CalendarMonthMode
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarFormatTest {
    @Test
    fun hijriDateFormattingUsesCommonFormatter() {
        assertEquals("27 Rajab 1448 H", formatHijriDate(CalendarHijriDate(1448, 7, 27)))
        assertEquals("1 Muharram 1449 H", formatHijriDate(CalendarHijriDate(1449, 1, 1)))
    }

    @Test
    fun gregorianDateFormatting() {
        assertEquals("5 Januari 2027", formatGregorianDate(CalendarGregorianDate(2027, 1, 5)))
        assertEquals("31 Desember 2026", formatGregorianDate(CalendarGregorianDate(2026, 12, 31)))
    }

    @Test
    fun monthTitlesFollowMode() {
        assertEquals("Rajab 1448 H", formatMonthTitle(CalendarMonthMode.Hijri, 1448, 7))
        assertEquals("Januari 2027", formatMonthTitle(CalendarMonthMode.Gregorian, 2027, 1))
    }

    @Test
    fun gregorianRangeFormatting() {
        val same = CalendarGregorianDate(2027, 1, 5)
        assertEquals("5 Januari 2027", formatGregorianRange(same, same))
        assertEquals(
            "10–20 Januari 2027",
            formatGregorianRange(CalendarGregorianDate(2027, 1, 10), CalendarGregorianDate(2027, 1, 20)),
        )
        assertEquals(
            "28 Agu – 3 Sep 2026",
            formatGregorianRange(CalendarGregorianDate(2026, 8, 28), CalendarGregorianDate(2026, 9, 3)),
        )
        assertEquals(
            "30 Nov – 2 Des 2026",
            formatGregorianRange(CalendarGregorianDate(2026, 11, 30), CalendarGregorianDate(2026, 12, 2)),
        )
        assertEquals(
            "28 Des 2026 – 3 Jan 2027",
            formatGregorianRange(CalendarGregorianDate(2026, 12, 28), CalendarGregorianDate(2027, 1, 3)),
        )
    }

    @Test
    fun hijriRangeFormatting() {
        val same = CalendarHijriDate(1448, 7, 27)
        assertEquals("27 Rajab 1448 H", formatHijriRange(same, same))
        assertEquals(
            "1–10 Sya'ban 1448 H",
            formatHijriRange(CalendarHijriDate(1448, 8, 1), CalendarHijriDate(1448, 8, 10)),
        )
        assertEquals(
            "1 Rajab – 5 Sya'ban 1448 H",
            formatHijriRange(CalendarHijriDate(1448, 7, 1), CalendarHijriDate(1448, 8, 5)),
        )
        assertEquals(
            "1 Dzulhijjah 1448 – 2 Muharram 1449 H",
            formatHijriRange(CalendarHijriDate(1448, 12, 1), CalendarHijriDate(1449, 1, 2)),
        )
    }

    @Test
    fun shiftMonthHandlesYearBoundaries() {
        assertEquals(1449 to 1, shiftMonth(1448, 12, 1))
        assertEquals(1447 to 12, shiftMonth(1448, 1, -1))
        assertEquals(1448 to 7, shiftMonth(1448, 7, 0))
        assertEquals(2027 to 1, shiftMonth(2026, 12, 1))
    }

    @Test
    fun eventKindLabels() {
        assertEquals("Hari besar", eventKindLabel(CalendarEventKind.Holiday))
        assertEquals("Peringatan", eventKindLabel(CalendarEventKind.Observance))
    }
}
