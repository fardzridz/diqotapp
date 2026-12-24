package id.far.diqot.core.common

import id.far.diqot.core.nativebridge.PrayerSlotKey
import id.far.diqot.core.nativebridge.PrayerTimeStandard as NativeStandard
import id.far.diqot.core.preferences.LocationSettings
import id.far.diqot.core.preferences.PrayerCalculationSettings
import id.far.diqot.core.preferences.PrayerIhtiyatiSettings
import id.far.diqot.core.preferences.PrayerTimeFormat
import id.far.diqot.core.preferences.PrayerTimeStandard as SettingsStandard
import id.far.diqot.core.preferences.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PrayerMappingTest {
    private val settings = UserSettings(
        location = LocationSettings(
            name = "Kecamatan Bugul Kidul, Kota Pasuruan",
            latitude = -7.6434,
            longitude = 112.9075,
            elevationM = 12.5,
            timezone = "Asia/Jakarta",
        ),
        prayer = PrayerCalculationSettings(
            methodId = "custom",
            fajrAngle = 19.5,
            ishaAngle = 17.5,
            maghribAngle = 0.9,
            asrShadowFactor = 1.5,
            imsakMinutesBeforeFajr = 12,
            dhuhaMinutesAfterSunrise = 20,
            ihtiyati = PrayerIhtiyatiSettings(
                imsak = 1, fajr = 2, sunrise = 3, dhuha = 4, dhuhr = 5, asr = 6, maghrib = 7, isha = 8,
            ),
            altitudeCorrection = false,
            timeFormat = PrayerTimeFormat.Clock12,
            timeStandard = SettingsStandard.Istiwak,
        ),
    )

    @Test
    fun locationMapsAllFields() {
        val location = settings.location.toPrayerLocation()
        assertEquals(settings.location.name, location.name)
        assertEquals(-7.6434, location.latitude, 0.0)
        assertEquals(112.9075, location.longitude, 0.0)
        assertEquals(12.5, location.elevationM, 0.0)
        assertEquals("Asia/Jakarta", location.timezone)
        assertEquals(location, settings.toPrayerLocation())
    }

    @Test
    fun calculationConfigMapsAllPrayerFieldsAndIhtiyati() {
        val config = settings.prayer.toCalculationConfig()
        assertEquals("custom", config.methodId)
        assertEquals(19.5, config.fajrAngle, 0.0)
        assertEquals(17.5, config.ishaAngle, 0.0)
        assertEquals(0.9, config.maghribAngle, 0.0)
        assertEquals(1.5, config.asrShadowFactor, 0.0)
        assertEquals(12, config.imsakMinutesBeforeFajr)
        assertEquals(20, config.dhuhaMinutesAfterSunrise)
        assertFalse(config.altitudeCorrection)
        assertEquals(1, config.ihtiyati.imsak)
        assertEquals(2, config.ihtiyati.fajr)
        assertEquals(3, config.ihtiyati.sunrise)
        assertEquals(4, config.ihtiyati.dhuha)
        assertEquals(5, config.ihtiyati.dhuhr)
        assertEquals(6, config.ihtiyati.asr)
        assertEquals(7, config.ihtiyati.maghrib)
        assertEquals(8, config.ihtiyati.isha)
        assertEquals(config, settings.toCalculationConfig())
    }

    @Test
    fun timeStandardMapsToNativeEnum() {
        assertEquals(NativeStandard.LocalCivil, SettingsStandard.LocalCivil.toNativeStandard())
        assertEquals(NativeStandard.Istiwak, SettingsStandard.Istiwak.toNativeStandard())
        assertEquals(NativeStandard.Ghurubiyah, SettingsStandard.Ghurubiyah.toNativeStandard())
        assertEquals(NativeStandard.Istiwak, settings.prayer.timeStandard.toNativeStandard())
    }

    @Test
    fun obligatoryPrayerKeysAreFiveObligatoryPrayers() {
        assertEquals(
            listOf(
                PrayerSlotKey.Fajr,
                PrayerSlotKey.Dhuhr,
                PrayerSlotKey.Asr,
                PrayerSlotKey.Maghrib,
                PrayerSlotKey.Isha,
            ),
            ObligatoryPrayerKeys,
        )
    }

    @Test
    fun defaultsMatchNativeDefaults() {
        val config = UserSettings().toCalculationConfig()
        assertEquals("indonesia-20-18", config.methodId)
        assertEquals(20.0, config.fajrAngle, 0.0)
        assertEquals(18.0, config.ishaAngle, 0.0)
        assertEquals(0.833, config.maghribAngle, 0.0)
        assertEquals(1.0, config.asrShadowFactor, 0.0)
        assertEquals(2, config.ihtiyati.fajr)
    }

    @Test
    fun advancedOptionsAndDisplayPreferencesSurviveMapping() {
        val advanced = settings.prayer.copy(
            sunriseAngle = 0.808, dhuhaAngle = 4.7, falakDip = true, falakTable = true,
            dhuhrExtraSeconds = 30, imsakFromBase = true,
        )
        val mapped = advanced.toCalculationConfig()
        assertEquals(advanced, mapped.toSettings(settings.prayer))
        assertEquals(null, advanced.copy(dhuhaByAngle = false).toCalculationConfig().dhuhaAngle)
        assertEquals(0.0, settings.location.copy(elevationKnown = false).toPrayerLocation().elevationM, 0.0)
    }

    @Test
    fun hiddenExtrasNeverBecomeCountdownTargets() {
        assertEquals(PrayerSlotKey.Fajr, PrayerSlotKey.entries.first { it.visibleOnSchedule(false) })
        assertEquals(PrayerSlotKey.Imsak, PrayerSlotKey.entries.first { it.visibleOnSchedule(true) })
        assertFalse(PrayerSlotKey.Dhuha.visibleOnSchedule(false))
    }
}
