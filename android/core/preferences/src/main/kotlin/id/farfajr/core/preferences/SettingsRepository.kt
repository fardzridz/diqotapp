package id.farfajr.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.farFajrDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "far_fajr_settings",
)

class SettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.farFajrDataStore

    val settingsFlow: Flow<UserSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> preferences.toUserSettings() }

    suspend fun update(transform: (UserSettings) -> UserSettings) {
        dataStore.edit { preferences ->
            val updated = transform(preferences.toUserSettings())
            preferences.write(updated)
        }
    }

    suspend fun reset() {
        dataStore.edit { preferences -> preferences.clear() }
    }
}

private object Keys {
    val locationName = stringPreferencesKey("location_name")
    val locationLatitude = doublePreferencesKey("location_latitude")
    val locationLongitude = doublePreferencesKey("location_longitude")
    val locationElevation = doublePreferencesKey("location_elevation")
    val locationTimezone = stringPreferencesKey("location_timezone")

    val methodId = stringPreferencesKey("prayer_method_id")
    val fajrAngle = doublePreferencesKey("prayer_fajr_angle")
    val ishaAngle = doublePreferencesKey("prayer_isha_angle")
    val maghribAngle = doublePreferencesKey("prayer_maghrib_angle")
    val asrShadowFactor = doublePreferencesKey("prayer_asr_factor")
    val imsakMinutes = intPreferencesKey("prayer_imsak_minutes")
    val dhuhaMinutes = intPreferencesKey("prayer_dhuha_minutes")
    val altitudeCorrection = booleanPreferencesKey("prayer_altitude_correction")
    val timeFormat = stringPreferencesKey("prayer_time_format")
    val timeStandard = stringPreferencesKey("prayer_time_standard")

    val ihtiyatiImsak = intPreferencesKey("ihtiyati_imsak")
    val ihtiyatiFajr = intPreferencesKey("ihtiyati_fajr")
    val ihtiyatiSunrise = intPreferencesKey("ihtiyati_sunrise")
    val ihtiyatiDhuha = intPreferencesKey("ihtiyati_dhuha")
    val ihtiyatiDhuhr = intPreferencesKey("ihtiyati_dhuhr")
    val ihtiyatiAsr = intPreferencesKey("ihtiyati_asr")
    val ihtiyatiMaghrib = intPreferencesKey("ihtiyati_maghrib")
    val ihtiyatiIsha = intPreferencesKey("ihtiyati_isha")

    val notifImsak = stringPreferencesKey("notif_imsak")
    val notifFajr = stringPreferencesKey("notif_fajr")
    val notifDhuhr = stringPreferencesKey("notif_dhuhr")
    val notifAsr = stringPreferencesKey("notif_asr")
    val notifMaghrib = stringPreferencesKey("notif_maghrib")
    val notifIsha = stringPreferencesKey("notif_isha")
}

private fun Preferences.toUserSettings(): UserSettings {
    val defaults = UserSettings()
    val location = defaults.location
    val prayer = defaults.prayer
    val ihtiyati = prayer.ihtiyati
    val notifications = defaults.notifications

    return UserSettings(
        location = LocationSettings(
            name = this[Keys.locationName] ?: location.name,
            latitude = this[Keys.locationLatitude] ?: location.latitude,
            longitude = this[Keys.locationLongitude] ?: location.longitude,
            elevationM = this[Keys.locationElevation] ?: location.elevationM,
            timezone = this[Keys.locationTimezone] ?: location.timezone,
        ),
        prayer = PrayerCalculationSettings(
            methodId = this[Keys.methodId] ?: prayer.methodId,
            fajrAngle = this[Keys.fajrAngle] ?: prayer.fajrAngle,
            ishaAngle = this[Keys.ishaAngle] ?: prayer.ishaAngle,
            maghribAngle = this[Keys.maghribAngle] ?: prayer.maghribAngle,
            asrShadowFactor = this[Keys.asrShadowFactor] ?: prayer.asrShadowFactor,
            imsakMinutesBeforeFajr = this[Keys.imsakMinutes] ?: prayer.imsakMinutesBeforeFajr,
            dhuhaMinutesAfterSunrise = this[Keys.dhuhaMinutes] ?: prayer.dhuhaMinutesAfterSunrise,
            ihtiyati = PrayerIhtiyatiSettings(
                imsak = this[Keys.ihtiyatiImsak] ?: ihtiyati.imsak,
                fajr = this[Keys.ihtiyatiFajr] ?: ihtiyati.fajr,
                sunrise = this[Keys.ihtiyatiSunrise] ?: ihtiyati.sunrise,
                dhuha = this[Keys.ihtiyatiDhuha] ?: ihtiyati.dhuha,
                dhuhr = this[Keys.ihtiyatiDhuhr] ?: ihtiyati.dhuhr,
                asr = this[Keys.ihtiyatiAsr] ?: ihtiyati.asr,
                maghrib = this[Keys.ihtiyatiMaghrib] ?: ihtiyati.maghrib,
                isha = this[Keys.ihtiyatiIsha] ?: ihtiyati.isha,
            ),
            altitudeCorrection = this[Keys.altitudeCorrection] ?: prayer.altitudeCorrection,
            timeFormat = parseEnum(
                value = this[Keys.timeFormat],
                default = prayer.timeFormat,
                entries = PrayerTimeFormat.entries,
            ),
            timeStandard = parseEnum(
                value = this[Keys.timeStandard],
                default = prayer.timeStandard,
                entries = PrayerTimeStandard.entries,
            ),
        ),
        notifications = PrayerNotificationSettings(
            imsak = parseEnum(this[Keys.notifImsak], notifications.imsak, PrayerNotificationMode.entries),
            fajr = parseEnum(this[Keys.notifFajr], notifications.fajr, PrayerNotificationMode.entries),
            dhuhr = parseEnum(this[Keys.notifDhuhr], notifications.dhuhr, PrayerNotificationMode.entries),
            asr = parseEnum(this[Keys.notifAsr], notifications.asr, PrayerNotificationMode.entries),
            maghrib = parseEnum(this[Keys.notifMaghrib], notifications.maghrib, PrayerNotificationMode.entries),
            isha = parseEnum(this[Keys.notifIsha], notifications.isha, PrayerNotificationMode.entries),
        ),
    )
}

private fun MutablePreferences.write(settings: UserSettings) {
    this[Keys.locationName] = settings.location.name
    this[Keys.locationLatitude] = settings.location.latitude
    this[Keys.locationLongitude] = settings.location.longitude
    this[Keys.locationElevation] = settings.location.elevationM
    this[Keys.locationTimezone] = settings.location.timezone

    this[Keys.methodId] = settings.prayer.methodId
    this[Keys.fajrAngle] = settings.prayer.fajrAngle
    this[Keys.ishaAngle] = settings.prayer.ishaAngle
    this[Keys.maghribAngle] = settings.prayer.maghribAngle
    this[Keys.asrShadowFactor] = settings.prayer.asrShadowFactor
    this[Keys.imsakMinutes] = settings.prayer.imsakMinutesBeforeFajr
    this[Keys.dhuhaMinutes] = settings.prayer.dhuhaMinutesAfterSunrise
    this[Keys.altitudeCorrection] = settings.prayer.altitudeCorrection
    this[Keys.timeFormat] = settings.prayer.timeFormat.name
    this[Keys.timeStandard] = settings.prayer.timeStandard.name

    this[Keys.ihtiyatiImsak] = settings.prayer.ihtiyati.imsak
    this[Keys.ihtiyatiFajr] = settings.prayer.ihtiyati.fajr
    this[Keys.ihtiyatiSunrise] = settings.prayer.ihtiyati.sunrise
    this[Keys.ihtiyatiDhuha] = settings.prayer.ihtiyati.dhuha
    this[Keys.ihtiyatiDhuhr] = settings.prayer.ihtiyati.dhuhr
    this[Keys.ihtiyatiAsr] = settings.prayer.ihtiyati.asr
    this[Keys.ihtiyatiMaghrib] = settings.prayer.ihtiyati.maghrib
    this[Keys.ihtiyatiIsha] = settings.prayer.ihtiyati.isha

    this[Keys.notifImsak] = settings.notifications.imsak.name
    this[Keys.notifFajr] = settings.notifications.fajr.name
    this[Keys.notifDhuhr] = settings.notifications.dhuhr.name
    this[Keys.notifAsr] = settings.notifications.asr.name
    this[Keys.notifMaghrib] = settings.notifications.maghrib.name
    this[Keys.notifIsha] = settings.notifications.isha.name
}

private fun <T : Enum<T>> parseEnum(value: String?, default: T, entries: List<T>): T {
    return entries.firstOrNull { it.name == value } ?: default
}
