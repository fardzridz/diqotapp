package id.far.diqot.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.diqotDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "diqot_settings",
)

class SettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.diqotDataStore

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

    suspend fun current(): UserSettings = settingsFlow.first()

    /** Status onboarding/intro first-install; disimpan terpisah dari [UserSettings] agar tidak ikut cadangan. */
    val onboardingDoneFlow: Flow<Boolean> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> preferences[Keys.onboardingDone] ?: false }

    suspend fun setOnboardingDone(done: Boolean = true) {
        dataStore.edit { preferences -> preferences[Keys.onboardingDone] = done }
    }

    suspend fun reset() {
        dataStore.edit { preferences -> preferences.clear() }
    }
}

private object Keys {
    val onboardingDone = booleanPreferencesKey("onboarding_done")
    val locationName = stringPreferencesKey("location_name")
    val locationLatitude = doublePreferencesKey("location_latitude")
    val locationLongitude = doublePreferencesKey("location_longitude")
    val locationElevation = doublePreferencesKey("location_elevation")
    val elevationKnown = booleanPreferencesKey("location_elevation_known")
    val locationTimezone = stringPreferencesKey("location_timezone")
    val locationUpdatedAt = longPreferencesKey("location_updated_at_ms")
    val locationAccuracy = doublePreferencesKey("location_accuracy_m")
    val locationSource = stringPreferencesKey("location_source")

    val methodId = stringPreferencesKey("prayer_method_id")
    val fajrAngle = doublePreferencesKey("prayer_fajr_angle")
    val ishaAngle = doublePreferencesKey("prayer_isha_angle")
    val maghribAngle = doublePreferencesKey("prayer_maghrib_angle")
    val sunriseAngle = doublePreferencesKey("prayer_sunrise_angle")
    val dhuhaAngle = doublePreferencesKey("prayer_dhuha_angle")
    val dhuhrExtraSeconds = intPreferencesKey("prayer_dhuhr_extra_seconds")
    val falakDip = booleanPreferencesKey("prayer_falak_dip")
    val falakTable = booleanPreferencesKey("prayer_falak_table")
    val imsakFromBase = booleanPreferencesKey("prayer_imsak_from_base")
    val dhuhaByAngle = booleanPreferencesKey("prayer_dhuha_by_angle")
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
    val notifVibrateEnabled = booleanPreferencesKey("notif_vibrate_enabled")
    val notifChimeId = stringPreferencesKey("notif_chime_id")
    val notifAdhanSubuhId = stringPreferencesKey("notif_adhan_subuh_id")
    val notifAdhanRegulerId = stringPreferencesKey("notif_adhan_reguler_id")
    val notifChimeVolume = intPreferencesKey("notif_chime_volume")
    val notifAdhanVolume = intPreferencesKey("notif_adhan_volume")

    // Tampilan
    val themeMode = stringPreferencesKey("appearance_theme_mode")
    val heroStyle = stringPreferencesKey("appearance_hero_style")
    val gaugeStyle = stringPreferencesKey("appearance_gauge_style")
    val swipeDays = booleanPreferencesKey("appearance_swipe_days")
    val heroBackdrop = stringPreferencesKey("appearance_hero_backdrop")
    val keepScreenOn = booleanPreferencesKey("appearance_keep_screen_on")
    val markNextPrayer = booleanPreferencesKey("appearance_mark_next_prayer")
    val tabLabelMode = stringPreferencesKey("appearance_tab_label_mode")
    val resumeLastTab = booleanPreferencesKey("appearance_resume_last_tab")
    val showImsakDhuha = booleanPreferencesKey("appearance_show_imsak_dhuha")
    val cardSize = stringPreferencesKey("appearance_card_size")
    val lastTabOrdinal = intPreferencesKey("appearance_last_tab_ordinal")

    // Umum
    val dateFollowsPhoneZone = booleanPreferencesKey("general_date_follows_phone_zone")
    val preAdhanReminder = booleanPreferencesKey("general_pre_adhan_reminder")
    val preAdhanMinutes = intPreferencesKey("general_pre_adhan_minutes")
    val insertPosition = stringPreferencesKey("general_insert_position")

    // Performa
    val perfMode = stringPreferencesKey("performance_mode")
    val perfRenderQuality = stringPreferencesKey("performance_render_quality")
    val fxBlur = booleanPreferencesKey("performance_fx_blur")
    val fxLens = booleanPreferencesKey("performance_fx_lens")
    val fxChromatic = booleanPreferencesKey("performance_fx_chromatic")
    val fxHighlight = booleanPreferencesKey("performance_fx_highlight")
    val fxTab = booleanPreferencesKey("performance_fx_tab")
    val fxMarquee = booleanPreferencesKey("performance_fx_marquee")
    val fxHaptic = booleanPreferencesKey("performance_fx_haptic")
    val fxPreload = booleanPreferencesKey("performance_fx_preload")
    val lastBenchmarkFps = intPreferencesKey("performance_benchmark_fps")
    val lastBenchmarkSummary = stringPreferencesKey("performance_benchmark_summary")
    val lastBenchmarkAtMs = longPreferencesKey("performance_benchmark_at_ms")

    // Data
    val saveReadingHistory = booleanPreferencesKey("data_save_reading_history")
}

private fun Preferences.toUserSettings(): UserSettings {
    val defaults = UserSettings()
    val location = defaults.location
    val prayer = defaults.prayer
    val methodId = this[Keys.methodId] ?: prayer.methodId
    val legacy = prayer.forOlderProfile(methodId)
    val ihtiyati = prayer.ihtiyati
    val notificationDefaults = defaults.notifications
    val rawNotifImsak = this[Keys.notifImsak]
    val rawNotifFajr = this[Keys.notifFajr]
    val rawNotifDhuhr = this[Keys.notifDhuhr]
    val rawNotifAsr = this[Keys.notifAsr]
    val rawNotifMaghrib = this[Keys.notifMaghrib]
    val rawNotifIsha = this[Keys.notifIsha]
    val legacyVibrate = listOf(
        rawNotifImsak,
        rawNotifFajr,
        rawNotifDhuhr,
        rawNotifAsr,
        rawNotifMaghrib,
        rawNotifIsha,
    ).any(::isLegacyVibrateAlertMode)
    val notifications = PrayerNotificationSettings(
        imsak = parsePrayerAlertMode(rawNotifImsak, notificationDefaults.imsak),
        fajr = parsePrayerAlertMode(rawNotifFajr, notificationDefaults.fajr),
        dhuhr = parsePrayerAlertMode(rawNotifDhuhr, notificationDefaults.dhuhr),
        asr = parsePrayerAlertMode(rawNotifAsr, notificationDefaults.asr),
        maghrib = parsePrayerAlertMode(rawNotifMaghrib, notificationDefaults.maghrib),
        isha = parsePrayerAlertMode(rawNotifIsha, notificationDefaults.isha),
        vibrateEnabled = this[Keys.notifVibrateEnabled] ?: legacyVibrate,
        chimeId = this[Keys.notifChimeId] ?: notificationDefaults.chimeId,
        adhanSubuhId = this[Keys.notifAdhanSubuhId] ?: notificationDefaults.adhanSubuhId,
        adhanRegulerId = this[Keys.notifAdhanRegulerId] ?: notificationDefaults.adhanRegulerId,
        chimeVolume = this[Keys.notifChimeVolume] ?: notificationDefaults.chimeVolume,
        adhanVolume = this[Keys.notifAdhanVolume] ?: notificationDefaults.adhanVolume,
    ).sanitized()
    val appearance = defaults.appearance
    val general = defaults.general
    val performance = defaults.performance
    val data = defaults.data
    val fx = performance.customEffects

    return UserSettings(
        location = LocationSettings(
            name = this[Keys.locationName] ?: location.name,
            latitude = this[Keys.locationLatitude] ?: location.latitude,
            longitude = this[Keys.locationLongitude] ?: location.longitude,
            elevationKnown = this[Keys.elevationKnown] ?: true,
            elevationM = this[Keys.locationElevation] ?: location.elevationM,
            timezone = this[Keys.locationTimezone] ?: location.timezone,
            updatedAtEpochMs = this[Keys.locationUpdatedAt] ?: location.updatedAtEpochMs,
            accuracyM = this[Keys.locationAccuracy] ?: location.accuracyM,
            source = this[Keys.locationSource] ?: location.source,
        ),
        prayer = PrayerCalculationSettings(
            methodId = methodId,
            sunriseAngle = this[Keys.sunriseAngle] ?: legacy.sunriseAngle,
            dhuhaAngle = this[Keys.dhuhaAngle] ?: legacy.dhuhaAngle,
            dhuhrExtraSeconds = this[Keys.dhuhrExtraSeconds] ?: legacy.dhuhrExtraSeconds,
            falakDip = this[Keys.falakDip] ?: legacy.falakDip,
            falakTable = this[Keys.falakTable] ?: legacy.falakTable,
            imsakFromBase = this[Keys.imsakFromBase] ?: legacy.imsakFromBase,
            dhuhaByAngle = this[Keys.dhuhaByAngle] ?: legacy.dhuhaByAngle,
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
        notifications = notifications,
        appearance = AppearanceSettings(
            themeMode = parseEnum(this[Keys.themeMode], appearance.themeMode, ThemeMode.entries),
            heroStyle = parseEnum(this[Keys.heroStyle], appearance.heroStyle, HeroStyle.entries),
            gaugeStyle = parseEnum(this[Keys.gaugeStyle], appearance.gaugeStyle, GaugeStyle.entries),
            swipeDays = this[Keys.swipeDays] ?: appearance.swipeDays,
            heroBackdrop = parseEnum(this[Keys.heroBackdrop], appearance.heroBackdrop, HeroBackdropStyle.entries),
            keepScreenOn = this[Keys.keepScreenOn] ?: appearance.keepScreenOn,
            markNextPrayer = this[Keys.markNextPrayer] ?: appearance.markNextPrayer,
            tabLabelMode = parseEnum(this[Keys.tabLabelMode], appearance.tabLabelMode, TabLabelMode.entries),
            resumeLastTab = this[Keys.resumeLastTab] ?: appearance.resumeLastTab,
            showImsakDhuha = this[Keys.showImsakDhuha] ?: appearance.showImsakDhuha,
            cardSize = parseEnum(this[Keys.cardSize], appearance.cardSize, CardSize.entries),
            lastTabOrdinal = (this[Keys.lastTabOrdinal] ?: appearance.lastTabOrdinal).coerceIn(0, 2),
        ),
        general = GeneralSettings(
            dateFollowsPhoneZone = this[Keys.dateFollowsPhoneZone] ?: general.dateFollowsPhoneZone,
            preAdhanReminder = this[Keys.preAdhanReminder] ?: general.preAdhanReminder,
            preAdhanMinutes = (this[Keys.preAdhanMinutes] ?: general.preAdhanMinutes)
                .coerceIn(1, 60),
            insertPosition = parseEnum(this[Keys.insertPosition], general.insertPosition, InsertPosition.entries),
        ),
        performance = PerformanceSettings(
            mode = parseEnum(this[Keys.perfMode], performance.mode, PerformanceMode.entries),
            renderQuality = parseEnum(this[Keys.perfRenderQuality], performance.renderQuality, RenderQuality.entries),
            customEffects = EffectFlags(
                blur = this[Keys.fxBlur] ?: fx.blur,
                lens = this[Keys.fxLens] ?: fx.lens,
                chromatic = this[Keys.fxChromatic] ?: fx.chromatic,
                highlight = this[Keys.fxHighlight] ?: fx.highlight,
                tab = this[Keys.fxTab] ?: fx.tab,
                marquee = this[Keys.fxMarquee] ?: fx.marquee,
                haptic = this[Keys.fxHaptic] ?: fx.haptic,
                preload = this[Keys.fxPreload] ?: fx.preload,
            ),
            lastBenchmarkFps = this[Keys.lastBenchmarkFps] ?: performance.lastBenchmarkFps,
            lastBenchmarkSummary = this[Keys.lastBenchmarkSummary] ?: performance.lastBenchmarkSummary,
            lastBenchmarkAtMs = this[Keys.lastBenchmarkAtMs] ?: performance.lastBenchmarkAtMs,
        ),
        data = DataSettings(
            saveReadingHistory = this[Keys.saveReadingHistory] ?: data.saveReadingHistory,
        ),
    )
}

private fun MutablePreferences.write(settings: UserSettings) {
    this[Keys.locationName] = settings.location.name
    this[Keys.locationLatitude] = settings.location.latitude
    this[Keys.locationLongitude] = settings.location.longitude
    this[Keys.elevationKnown] = settings.location.elevationKnown
    this[Keys.locationElevation] = settings.location.elevationM
    this[Keys.locationTimezone] = settings.location.timezone
    this[Keys.locationUpdatedAt] = settings.location.updatedAtEpochMs
    this[Keys.locationAccuracy] = settings.location.accuracyM
    this[Keys.locationSource] = settings.location.source

    this[Keys.methodId] = settings.prayer.methodId
    this[Keys.sunriseAngle] = settings.prayer.sunriseAngle
    this[Keys.dhuhaAngle] = settings.prayer.dhuhaAngle
    this[Keys.dhuhrExtraSeconds] = settings.prayer.dhuhrExtraSeconds
    this[Keys.falakDip] = settings.prayer.falakDip
    this[Keys.falakTable] = settings.prayer.falakTable
    this[Keys.imsakFromBase] = settings.prayer.imsakFromBase
    this[Keys.dhuhaByAngle] = settings.prayer.dhuhaByAngle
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

    val notifications = settings.notifications.sanitized()
    this[Keys.notifImsak] = notifications.imsak.name
    this[Keys.notifFajr] = notifications.fajr.name
    this[Keys.notifDhuhr] = notifications.dhuhr.name
    this[Keys.notifAsr] = notifications.asr.name
    this[Keys.notifMaghrib] = notifications.maghrib.name
    this[Keys.notifIsha] = notifications.isha.name
    this[Keys.notifVibrateEnabled] = notifications.vibrateEnabled
    this[Keys.notifChimeId] = notifications.chimeId
    this[Keys.notifAdhanSubuhId] = notifications.adhanSubuhId
    this[Keys.notifAdhanRegulerId] = notifications.adhanRegulerId
    this[Keys.notifChimeVolume] = notifications.chimeVolume
    this[Keys.notifAdhanVolume] = notifications.adhanVolume

    val appearance = settings.appearance
    this[Keys.themeMode] = appearance.themeMode.name
    this[Keys.heroStyle] = appearance.heroStyle.name
    this[Keys.gaugeStyle] = appearance.gaugeStyle.name
    this[Keys.swipeDays] = appearance.swipeDays
    this[Keys.heroBackdrop] = appearance.heroBackdrop.name
    this[Keys.keepScreenOn] = appearance.keepScreenOn
    this[Keys.markNextPrayer] = appearance.markNextPrayer
    this[Keys.tabLabelMode] = appearance.tabLabelMode.name
    this[Keys.resumeLastTab] = appearance.resumeLastTab
    this[Keys.showImsakDhuha] = appearance.showImsakDhuha
    this[Keys.cardSize] = appearance.cardSize.name
    this[Keys.lastTabOrdinal] = appearance.lastTabOrdinal

    val general = settings.general
    this[Keys.dateFollowsPhoneZone] = general.dateFollowsPhoneZone
    this[Keys.preAdhanReminder] = general.preAdhanReminder
    this[Keys.preAdhanMinutes] = general.preAdhanMinutes
    this[Keys.insertPosition] = general.insertPosition.name

    val performance = settings.performance
    val fx = performance.customEffects
    this[Keys.perfMode] = performance.mode.name
    this[Keys.perfRenderQuality] = performance.renderQuality.name
    this[Keys.fxBlur] = fx.blur
    this[Keys.fxLens] = fx.lens
    this[Keys.fxChromatic] = fx.chromatic
    this[Keys.fxHighlight] = fx.highlight
    this[Keys.fxTab] = fx.tab
    this[Keys.fxMarquee] = fx.marquee
    this[Keys.fxHaptic] = fx.haptic
    this[Keys.fxPreload] = fx.preload
    this[Keys.lastBenchmarkFps] = performance.lastBenchmarkFps
    this[Keys.lastBenchmarkSummary] = performance.lastBenchmarkSummary
    this[Keys.lastBenchmarkAtMs] = performance.lastBenchmarkAtMs

    this[Keys.saveReadingHistory] = settings.data.saveReadingHistory
}

private fun <T : Enum<T>> parseEnum(value: String?, default: T, entries: List<T>): T {
    return entries.firstOrNull { it.name == value } ?: default
}
