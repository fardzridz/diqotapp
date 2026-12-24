package id.far.diqot.core.preferences

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerAlertSettingsTest {
    private val obligatoryPrayers = listOf(
        NotifiablePrayer.Fajr,
        NotifiablePrayer.Dhuhr,
        NotifiablePrayer.Asr,
        NotifiablePrayer.Maghrib,
        NotifiablePrayer.Isha,
    )

    @Test
    fun defaultsUseChimeForObligatoryPrayersAndOffForImsak() {
        val settings = PrayerNotificationSettings()
        assertEquals(PrayerAlertMode.OFF, settings.imsak)
        obligatoryPrayers.forEach { prayer ->
            assertEquals(prayer.name, PrayerAlertMode.CHIME, settings.modeFor(prayer))
        }
        assertFalse(settings.vibrateEnabled)
        assertEquals("notif_chime_040", settings.chimeId)
        assertEquals("adhan_subuh_afasy", settings.adhanSubuhId)
        assertEquals("adhan_reguler_hamathani", settings.adhanRegulerId)
        assertEquals(70, settings.chimeVolume)
        assertEquals(90, settings.adhanVolume)
        assertEquals(5, settings.activeCount())
    }

    @Test
    fun withModeUpdatesOnlyTargetPrayer() {
        val modified = PrayerNotificationSettings()
            .withMode(NotifiablePrayer.Imsak, PrayerAlertMode.VISUAL)
            .withMode(NotifiablePrayer.Fajr, PrayerAlertMode.ADHAN)
            .withMode(NotifiablePrayer.Dhuhr, PrayerAlertMode.OFF)

        assertEquals(PrayerAlertMode.VISUAL, modified.imsak)
        assertEquals(PrayerAlertMode.ADHAN, modified.fajr)
        assertEquals(PrayerAlertMode.OFF, modified.dhuhr)
        assertEquals(PrayerAlertMode.CHIME, modified.asr)
        assertEquals(PrayerAlertMode.CHIME, modified.maghrib)
        assertEquals(PrayerAlertMode.CHIME, modified.isha)
        assertEquals(5, modified.activeCount())
    }

    @Test
    fun effectiveModeCapsImsakAndPreAdhanAtChime() {
        val settings = PrayerNotificationSettings()
            .withMode(NotifiablePrayer.Fajr, PrayerAlertMode.ADHAN)
            .withMode(NotifiablePrayer.Dhuhr, PrayerAlertMode.ADHAN)
            .withMode(NotifiablePrayer.Asr, PrayerAlertMode.VISUAL)
            .withMode(NotifiablePrayer.Maghrib, PrayerAlertMode.OFF)
            .withMode(NotifiablePrayer.Isha, PrayerAlertMode.CHIME)

        assertEquals(PrayerAlertMode.ADHAN, settings.effectiveModeFor(NotifiablePrayer.Fajr))
        assertEquals(PrayerAlertMode.CHIME, settings.effectiveModeFor(NotifiablePrayer.Fajr, preAdhan = true))
        assertEquals(PrayerAlertMode.ADHAN, settings.effectiveModeFor(NotifiablePrayer.Dhuhr))
        assertEquals(PrayerAlertMode.CHIME, settings.effectiveModeFor(NotifiablePrayer.Dhuhr, preAdhan = true))
        assertEquals(PrayerAlertMode.VISUAL, settings.effectiveModeFor(NotifiablePrayer.Asr, preAdhan = true))
        assertEquals(PrayerAlertMode.OFF, settings.effectiveModeFor(NotifiablePrayer.Maghrib))
        assertEquals(PrayerAlertMode.CHIME, settings.effectiveModeFor(NotifiablePrayer.Isha))

        val imsakAdhan = settings.withMode(NotifiablePrayer.Imsak, PrayerAlertMode.ADHAN)
        assertEquals(PrayerAlertMode.CHIME, imsakAdhan.effectiveModeFor(NotifiablePrayer.Imsak))
        assertEquals(PrayerAlertMode.CHIME, imsakAdhan.sanitized().imsak)
    }

    @Test
    fun sanitizedClampsVolumesAndAudioIds() {
        val dirty = PrayerNotificationSettings(
            imsak = PrayerAlertMode.ADHAN,
            vibrateEnabled = true,
            chimeId = "  bad-id  ",
            adhanSubuhId = "",
            adhanRegulerId = "adhan_reguler_custom_01",
            chimeVolume = -12,
            adhanVolume = 250,
        )
        val clean = dirty.sanitized()
        assertEquals(PrayerAlertMode.CHIME, clean.imsak)
        assertTrue(clean.vibrateEnabled)
        assertEquals(PrayerAlertDefaults.CHIME_ID, clean.chimeId)
        assertEquals(PrayerAlertDefaults.ADHAN_SUBUH_ID, clean.adhanSubuhId)
        assertEquals("adhan_reguler_custom_01", clean.adhanRegulerId)
        assertEquals(0, clean.chimeVolume)
        assertEquals(100, clean.adhanVolume)
    }

    @Test
    fun legacyModesMigrateSafely() {
        assertEquals(PrayerAlertMode.OFF, parsePrayerAlertMode("Off", PrayerAlertMode.CHIME))
        assertEquals(PrayerAlertMode.VISUAL, parsePrayerAlertMode("Silent", PrayerAlertMode.CHIME))
        assertEquals(PrayerAlertMode.VISUAL, parsePrayerAlertMode("Vibrate", PrayerAlertMode.CHIME))
        assertEquals(PrayerAlertMode.CHIME, parsePrayerAlertMode("Sound", PrayerAlertMode.VISUAL))

        assertEquals(PrayerAlertMode.CHIME, parsePrayerAlertMode("CHIME", PrayerAlertMode.OFF))
        assertEquals(PrayerAlertMode.VISUAL, parsePrayerAlertMode(" visual ", PrayerAlertMode.OFF))
        assertEquals(PrayerAlertMode.ADHAN, parsePrayerAlertMode("ADHAN", PrayerAlertMode.OFF))
        assertEquals(PrayerAlertMode.OFF, parsePrayerAlertMode("OFF", PrayerAlertMode.CHIME))

        assertEquals(PrayerAlertMode.CHIME, parsePrayerAlertMode("tidak-dikenal", PrayerAlertMode.CHIME))
        assertEquals(PrayerAlertMode.VISUAL, parsePrayerAlertMode(null, PrayerAlertMode.VISUAL))

        assertTrue(isLegacyVibrateAlertMode("Vibrate"))
        assertTrue(isLegacyVibrateAlertMode(" vibrate "))
        assertFalse(isLegacyVibrateAlertMode("Sound"))
        assertFalse(isLegacyVibrateAlertMode(null))
    }
}
