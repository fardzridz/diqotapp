package id.far.diqot.core.common

import id.far.diqot.core.nativebridge.PrayerCalculationConfig
import id.far.diqot.core.nativebridge.PrayerIhtiyatiConfig
import id.far.diqot.core.nativebridge.PrayerLocation
import id.far.diqot.core.nativebridge.PrayerNativeBridge
import id.far.diqot.core.nativebridge.PrayerSlotKey
import id.far.diqot.core.nativebridge.PrayerTimeStandard as NativePrayerTimeStandard
import id.far.diqot.core.preferences.LocationSettings
import id.far.diqot.core.preferences.PrayerCalculationSettings
import id.far.diqot.core.preferences.PrayerIhtiyatiSettings
import id.far.diqot.core.preferences.PrayerTimeStandard as SettingsPrayerTimeStandard
import id.far.diqot.core.preferences.UserSettings
import id.far.diqot.core.preferences.timezoneOrSystem
import java.time.LocalDate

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
    elevationM = if (elevationKnown) elevationM else 0.0,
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
    sunriseAngle = sunriseAngle,
    dhuhaAngle = dhuhaAngle.takeIf { dhuhaByAngle },
    dhuhrExtraSeconds = dhuhrExtraSeconds,
    falakDip = falakDip,
    falakTable = falakTable,
    imsakFromBase = imsakFromBase,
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

fun PrayerCalculationConfig.toSettings(current: PrayerCalculationSettings) = current.copy(
    methodId = methodId,
    fajrAngle = fajrAngle,
    ishaAngle = ishaAngle,
    sunriseAngle = sunriseAngle,
    maghribAngle = maghribAngle,
    dhuhaByAngle = dhuhaAngle != null,
    dhuhaAngle = dhuhaAngle ?: PrayerCalculationSettings().dhuhaAngle,
    asrShadowFactor = asrShadowFactor,
    imsakMinutesBeforeFajr = imsakMinutesBeforeFajr,
    dhuhaMinutesAfterSunrise = dhuhaMinutesAfterSunrise,
    dhuhrExtraSeconds = dhuhrExtraSeconds,
    falakDip = falakDip,
    falakTable = falakTable,
    imsakFromBase = imsakFromBase,
    altitudeCorrection = altitudeCorrection,
    ihtiyati = PrayerIhtiyatiSettings(
        imsak = ihtiyati.imsak, fajr = ihtiyati.fajr, sunrise = ihtiyati.sunrise, dhuha = ihtiyati.dhuha,
        dhuhr = ihtiyati.dhuhr, asr = ihtiyati.asr, maghrib = ihtiyati.maghrib, isha = ihtiyati.isha,
    ),
)

fun UserSettings.validatePrayerSchedule(): Result<Unit> = runCatching {
    val today = LocalDate.now(timezoneOrSystem(location.timezone))
    val geo = toPrayerLocation()
    val params = toCalculationConfig()
    for (date in listOf(today, today.plusDays(1))) {
        PrayerNativeBridge.computeDay(geo, date.toString(), params).getOrThrow()
    }
}

fun PrayerSlotKey.visibleOnSchedule(showExtras: Boolean): Boolean =
    showExtras || (this != PrayerSlotKey.Imsak && this != PrayerSlotKey.Dhuha)
