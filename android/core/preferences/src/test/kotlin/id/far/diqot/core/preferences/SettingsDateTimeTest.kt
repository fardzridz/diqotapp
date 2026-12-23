package id.far.diqot.core.preferences

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class SettingsDateTimeTest {
    @Test
    fun genericLocationNamesAreRecognized() {
        assertTrue("".isGenericLocationName())
        assertTrue("   ".isGenericLocationName())
        assertTrue("Lokasi saat ini".isGenericLocationName())
        assertTrue("lokasi gps".isGenericLocationName())
        assertTrue("  Lokasi GPS  ".isGenericLocationName())
        assertFalse("Kecamatan Bugul Kidul, Kota Pasuruan".isGenericLocationName())
        assertFalse("Lokasi saat ini 2".isGenericLocationName())
    }

    @Test
    fun timezoneOrSystemUsesValidIanaOrFallsBackToSystem() {
        assertEquals(ZoneId.of("Asia/Jakarta"), timezoneOrSystem("Asia/Jakarta"))
        assertEquals(ZoneId.of("Asia/Makassar"), timezoneOrSystem("Asia/Makassar"))
        assertEquals(ZoneId.systemDefault(), timezoneOrSystem("Bukan/Zona"))
        assertEquals(ZoneId.systemDefault(), timezoneOrSystem(""))
    }

    @Test
    fun dateZoneFollowsPhoneZoneSetting() {
        assertEquals(ZoneId.systemDefault(), UserSettings().dateZone())
        val fixedZone = UserSettings(
            location = LocationSettings(timezone = "Asia/Makassar"),
            general = GeneralSettings(dateFollowsPhoneZone = false),
        )
        assertEquals(ZoneId.of("Asia/Makassar"), fixedZone.dateZone())
        val invalidZone = UserSettings(
            location = LocationSettings(timezone = "Bukan/Zona"),
            general = GeneralSettings(dateFollowsPhoneZone = false),
        )
        assertEquals(ZoneId.systemDefault(), invalidZone.dateZone())
    }

    @Test
    fun sanitizeTrackerEntriesDropsInvalidDatesBlankKeysAndEmptySets() {
        val raw = mapOf(
            "2026-12-21" to setOf("Fajr", " ", "Asr"),
            "bukan-tanggal" to setOf("Fajr"),
            "2026-12-20" to emptySet(),
            "2026-12-19" to setOf("   "),
        )
        val result = sanitizeTrackerEntries(raw)
        assertEquals(mapOf("2026-12-21" to setOf("Fajr", "Asr")), result)
    }
}
