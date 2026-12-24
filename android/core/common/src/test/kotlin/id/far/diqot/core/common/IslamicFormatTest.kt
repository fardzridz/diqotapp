package id.far.diqot.core.common

import id.far.diqot.core.nativebridge.PrayerSlot
import id.far.diqot.core.nativebridge.PrayerSlotKey
import id.far.diqot.core.nativebridge.PrayerTimeStandard as NativeStandard
import id.far.diqot.core.preferences.PrayerTimeFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class IslamicFormatTest {
    private fun slot(key: PrayerSlotKey) = PrayerSlot(
        key = key,
        label = key.label,
        localHhmm = "12:00",
        localHhmmss = "12:00:00",
        displayHhmm = "12:00",
        displayHhmmss = "12:00:00",
        epochSeconds = 0L,
    )

    @Test
    fun formatHijriDateUsesIndonesianMonthNames() {
        assertEquals("27 Rajab 1448 H", formatHijriDate(27, 7, 1448))
        assertEquals("1 Dzulhijjah 1448 H", formatHijriDate(1, 12, 1448))
    }

    @Test
    fun formatHijriDateClampsInvalidMonth() {
        assertEquals("1 Muharram 1448 H", formatHijriDate(1, 0, 1448))
        assertEquals("1 Dzulhijjah 1448 H", formatHijriDate(1, 13, 1448))
    }

    @Test
    fun hijriMonthNamesHasTwelveMonthsInOrder() {
        assertEquals(12, HijriMonthNames.size)
        assertEquals("Muharram", HijriMonthNames.first())
        assertEquals("Rajab", HijriMonthNames[6])
        assertEquals("Dzulhijjah", HijriMonthNames.last())
    }

    @Test
    fun formatDisplayTime24HourReturnsInput() {
        assertEquals("00:05", formatDisplayTime("00:05", PrayerTimeFormat.Clock24))
        assertEquals("23:59", formatDisplayTime("23:59", PrayerTimeFormat.Clock24))
    }

    @Test
    fun formatDisplayTime12HourConvertsMidnightNoonAndAfternoon() {
        assertEquals("12:05 AM", formatDisplayTime("00:05", PrayerTimeFormat.Clock12))
        assertEquals("12:05 PM", formatDisplayTime("12:05", PrayerTimeFormat.Clock12))
        assertEquals("1:30 PM", formatDisplayTime("13:30", PrayerTimeFormat.Clock12))
        assertEquals("11:59 AM", formatDisplayTime("11:59", PrayerTimeFormat.Clock12))
        assertEquals("11:59 PM", formatDisplayTime("23:59", PrayerTimeFormat.Clock12))
    }

    @Test
    fun formatDisplayTimeInvalidInputFallsBackToRawText() {
        assertEquals("abc", formatDisplayTime("abc", PrayerTimeFormat.Clock12))
        assertEquals("12", formatDisplayTime("12", PrayerTimeFormat.Clock12))
    }

    @Test
    fun formatClockDisplayFollows24And12HourPreference() {
        assertEquals(ClockDisplay("00:16:03", null), formatClockDisplay(0, 16, 3, PrayerTimeFormat.Clock24))
        assertEquals(ClockDisplay("23:58:23", null), formatClockDisplay(23, 58, 23, PrayerTimeFormat.Clock24))
        assertEquals(ClockDisplay("12:16:03", "AM"), formatClockDisplay(0, 16, 3, PrayerTimeFormat.Clock12))
        assertEquals(ClockDisplay("12:05:09", "PM"), formatClockDisplay(12, 5, 9, PrayerTimeFormat.Clock12))
        assertEquals(ClockDisplay("7:05:09", "PM"), formatClockDisplay(19, 5, 9, PrayerTimeFormat.Clock12))
        assertEquals(ClockDisplay("11:59:59", "AM"), formatClockDisplay(11, 59, 59, PrayerTimeFormat.Clock12))
    }

    @Test
    fun prayerLabelMarksFridayDhuhrOnly() {
        assertEquals("Jumat", prayerLabel(slot(PrayerSlotKey.Dhuhr), isFriday = true))
        assertEquals("Dzuhur", prayerLabel(slot(PrayerSlotKey.Dhuhr), isFriday = false))
        assertEquals("Jumat", prayerLabel(PrayerSlotKey.Dhuhr, isFriday = true))
        assertEquals("Ashar", prayerLabel(PrayerSlotKey.Asr, isFriday = true))
        assertEquals("Subuh", prayerLabel(PrayerSlotKey.Fajr, isFriday = true))
    }

    @Test
    fun zoneLabelsAndBadges() {
        assertEquals("WIB", indonesianZoneLabel("Asia/Jakarta"))
        assertEquals("WIB", indonesianZoneLabel("Asia/Pontianak"))
        assertEquals("WITA", indonesianZoneLabel("Asia/Makassar"))
        assertEquals("WIT", indonesianZoneLabel("Asia/Jayapura"))
        assertEquals("W.S", indonesianZoneLabel("Asia/Other"))
        assertEquals("WIB", prayerZoneBadge(NativeStandard.LocalCivil, "Asia/Jakarta"))
        assertEquals("WIS", prayerZoneBadge(NativeStandard.Istiwak, "Asia/Jakarta"))
        assertEquals("Ghurubiyah", prayerZoneBadge(NativeStandard.Ghurubiyah, "Asia/Makassar"))
    }

    @Test
    fun exactTimeRetainsSecondsInBothClockFormats() {
        assertEquals("6:05:57 PM", formatDisplayTime("18:05:57", PrayerTimeFormat.Clock12))
        assertEquals("00:00:01", formatDisplayTime("00:00:01", PrayerTimeFormat.Clock24))
    }
}
