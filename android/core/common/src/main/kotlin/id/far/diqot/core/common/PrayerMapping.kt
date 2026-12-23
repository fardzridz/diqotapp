package id.far.diqot.core.common

import id.far.diqot.core.nativebridge.PrayerCalculationConfig
import id.far.diqot.core.nativebridge.PrayerIhtiyatiConfig
import id.far.diqot.core.nativebridge.PrayerLocation
import id.far.diqot.core.nativebridge.PrayerSlotKey
import id.far.diqot.core.nativebridge.PrayerTimeStandard as NativePrayerTimeStandard
import id.far.diqot.core.preferences.LocationSettings
import id.far.diqot.core.preferences.PrayerCalculationSettings
import id.far.diqot.core.preferences.PrayerIhtiyatiSettings
import id.far.diqot.core.preferences.PrayerTimeStandard as SettingsPrayerTimeStandard
import id.far.diqot.core.preferences.UserSettings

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
