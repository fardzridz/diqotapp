package id.farfajr.core.common

import id.farfajr.core.nativebridge.PrayerCalculationConfig
import id.farfajr.core.nativebridge.PrayerIhtiyatiConfig
import id.farfajr.core.nativebridge.PrayerLocation
import id.farfajr.core.nativebridge.PrayerSlotKey
import id.farfajr.core.nativebridge.PrayerTimeStandard as NativePrayerTimeStandard
import id.farfajr.core.preferences.LocationSettings
import id.farfajr.core.preferences.PrayerCalculationSettings
import id.farfajr.core.preferences.PrayerIhtiyatiSettings
import id.farfajr.core.preferences.PrayerTimeStandard as SettingsPrayerTimeStandard
import id.farfajr.core.preferences.UserSettings

/** Lima waktu sholat wajib yang ditampilkan di Beranda, tracker, dan widget. */
val ObligatoryPrayerKeys: List<PrayerSlotKey> = listOf(
    PrayerSlotKey.Fajr,
    PrayerSlotKey.Dhuhr,
    PrayerSlotKey.Asr,
    PrayerSlotKey.Maghrib,
    PrayerSlotKey.Isha,
)

/** Pemetaan tunggal pengaturan tersimpan → input native `prayer-engine`. */
fun LocationSettings.toPrayerLocation(): PrayerLocation = PrayerLocation(
    name = name,
    latitude = latitude,
    longitude = longitude,
    elevationM = elevationM,
    timezone = timezone,
)

fun UserSettings.toPrayerLocation(): PrayerLocation = location.toPrayerLocation()

fun PrayerIhtiyatiSettings.toNativeConfig(): PrayerIhtiyatiConfig = PrayerIhtiyatiConfig(
    imsak = imsak,
    fajr = fajr,
    sunrise = sunrise,
    dhuha = dhuha,
    dhuhr = dhuhr,
    asr = asr,
    maghrib = maghrib,
    isha = isha,
)

fun PrayerCalculationSettings.toCalculationConfig(): PrayerCalculationConfig = PrayerCalculationConfig(
    methodId = methodId,
    fajrAngle = fajrAngle,
    ishaAngle = ishaAngle,
    maghribAngle = maghribAngle,
    asrShadowFactor = asrShadowFactor,
    imsakMinutesBeforeFajr = imsakMinutesBeforeFajr,
    dhuhaMinutesAfterSunrise = dhuhaMinutesAfterSunrise,
    ihtiyati = ihtiyati.toNativeConfig(),
    altitudeCorrection = altitudeCorrection,
)

fun UserSettings.toCalculationConfig(): PrayerCalculationConfig = prayer.toCalculationConfig()

fun SettingsPrayerTimeStandard.toNativeStandard(): NativePrayerTimeStandard = when (this) {
    SettingsPrayerTimeStandard.LocalCivil -> NativePrayerTimeStandard.LocalCivil
    SettingsPrayerTimeStandard.Istiwak -> NativePrayerTimeStandard.Istiwak
    SettingsPrayerTimeStandard.Ghurubiyah -> NativePrayerTimeStandard.Ghurubiyah
}
