package id.far.diqot.app

import id.far.diqot.core.common.ObligatoryPrayerKeys
import id.far.diqot.core.music.MusicBackup
import id.far.diqot.core.music.MusicCodec
import id.far.diqot.core.preferences.AppearanceSettings
import id.far.diqot.core.preferences.CardSize
import id.far.diqot.core.preferences.DataSettings
import id.far.diqot.core.preferences.EffectFlags
import id.far.diqot.core.preferences.GeneralSettings
import id.far.diqot.core.preferences.GaugeStyle
import id.far.diqot.core.preferences.HeroBackdropStyle
import id.far.diqot.core.preferences.HeroStyle
import id.far.diqot.core.preferences.InsertPosition
import id.far.diqot.core.preferences.LocationSettings
import id.far.diqot.core.preferences.NotifiablePrayer
import id.far.diqot.core.preferences.PerformanceMode
import id.far.diqot.core.preferences.PerformanceSettings
import id.far.diqot.core.preferences.PrayerCalculationSettings
import id.far.diqot.core.preferences.forOlderProfile
import id.far.diqot.core.preferences.PrayerIhtiyatiSettings
import id.far.diqot.core.preferences.PrayerNotificationSettings
import id.far.diqot.core.preferences.PrayerTimeFormat
import id.far.diqot.core.preferences.PrayerTimeStandard
import id.far.diqot.core.preferences.RenderQuality
import id.far.diqot.core.preferences.TabLabelMode
import id.far.diqot.core.preferences.ThemeMode
import id.far.diqot.core.preferences.UserSettings
import id.far.diqot.core.preferences.isLegacyVibrateAlertMode
import id.far.diqot.core.preferences.parsePrayerAlertMode
import id.far.diqot.core.sholawat.SholawatUserDataCodec
import id.far.diqot.core.sholawat.SholawatUserState
import id.far.diqot.core.tasbih.TasbihCodec
import id.far.diqot.core.tasbih.TasbihState
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

internal data class BackupPayload(
    val settings: UserSettings,
    val sholawat: SholawatUserState,
    val tracker: Map<String, Set<String>> = emptyMap(),
    val tasbih: TasbihState = TasbihState(),
    val music: MusicBackup = MusicBackup(),
)

/**
 * Codec cadangan lokal diqot (JSON):
 * - seluruh pengaturan (lokasi, hisab, notifikasi, tampilan, umum, performa, data);
 * - seluruh data pengguna Buku Sholawat lewat [SholawatUserDataCodec] (favorit, bookmark, riwayat, preferensi baca,
 *   kumpulan, tag pribadi, catatan, konten kustom, alias judul);
 * - catatan sholat harian (peta tanggal ISO → nama waktu sholat yang selesai);
 * - Tasbih Digital (dzikir, hitungan berjalan, target, riwayat sesi);
 * - Modul Alhan (pengaturan, favorit, riwayat pencarian; tanpa unduhan/file audio & status modul).
 */
internal object BackupCodec {
    private const val APP_TAG = "diqot"
    private const val FORMAT_VERSION = 1
    internal const val MAX_BACKUP_CHARS = 512_000
    internal const val MAX_TRACKER_DATES = 370

    fun encode(
        settings: UserSettings,
        sholawat: SholawatUserState,
        tracker: Map<String, Set<String>> = emptyMap(),
        tasbih: TasbihState = TasbihState(),
        music: MusicBackup = MusicBackup(),
        exportedAtMs: Long = System.currentTimeMillis(),
    ): String {
        return JSONObject().apply {
            put("app", APP_TAG)
            put("format", FORMAT_VERSION)
            put("exportedAtMs", exportedAtMs)
            put("settings", encodeSettings(settings))
            put("sholawat", SholawatUserDataCodec.encodeUserState(sholawat))
            put("tracker", encodeTracker(tracker))
            put("tasbih", JSONObject(TasbihCodec.encodeState(tasbih)))
            put("music", JSONObject(MusicCodec.encodeBackup(music)))
        }.toString(2)
    }

    fun decode(raw: String): Result<BackupPayload> = runCatching {
        require(raw.length <= MAX_BACKUP_CHARS) { "File cadangan terlalu besar." }
        val root = JSONObject(raw)
        require(root.optString("app") == APP_TAG) { "Bukan file cadangan Diqot." }
        val format = root.optInt("format", 0)
        require(format in 1..FORMAT_VERSION) { "Versi cadangan tidak didukung ($format)." }
        val settingsJson = root.optJSONObject("settings") ?: JSONObject()
        val sholawatJson = root.optJSONObject("sholawat") ?: JSONObject()
        BackupPayload(
            settings = decodeSettings(settingsJson),
            sholawat = SholawatUserDataCodec.decodeUserState(sholawatJson),
            tracker = decodeTracker(root.optJSONObject("tracker")),
            tasbih = TasbihCodec.decodeState(root.optJSONObject("tasbih")?.toString()),
            music = MusicCodec.decodeBackup(root.optJSONObject("music")?.toString()),
        )
    }

    private fun encodeSettings(s: UserSettings): JSONObject = JSONObject().apply {
        put("location", JSONObject().apply {
            put("name", s.location.name)
            put("latitude", s.location.latitude)
            put("longitude", s.location.longitude)
            put("elevationKnown", s.location.elevationKnown)
            put("elevationM", s.location.elevationM)
            put("timezone", s.location.timezone)
            put("updatedAtEpochMs", s.location.updatedAtEpochMs)
            put("accuracyM", s.location.accuracyM)
            put("source", s.location.source)
        })
        put("prayer", JSONObject().apply {
            put("methodId", s.prayer.methodId)
            put("sunriseAngle", s.prayer.sunriseAngle)
            put("dhuhaAngle", s.prayer.dhuhaAngle)
            put("dhuhrExtraSeconds", s.prayer.dhuhrExtraSeconds)
            put("falakDip", s.prayer.falakDip)
            put("falakTable", s.prayer.falakTable)
            put("imsakFromBase", s.prayer.imsakFromBase)
            put("dhuhaByAngle", s.prayer.dhuhaByAngle)
            put("fajrAngle", s.prayer.fajrAngle)
            put("ishaAngle", s.prayer.ishaAngle)
            put("maghribAngle", s.prayer.maghribAngle)
            put("asrShadowFactor", s.prayer.asrShadowFactor)
            put("imsakMinutesBeforeFajr", s.prayer.imsakMinutesBeforeFajr)
            put("dhuhaMinutesAfterSunrise", s.prayer.dhuhaMinutesAfterSunrise)
            put("altitudeCorrection", s.prayer.altitudeCorrection)
            put("timeFormat", s.prayer.timeFormat.name)
            put("timeStandard", s.prayer.timeStandard.name)
            put("ihtiyati", JSONObject().apply {
                put("imsak", s.prayer.ihtiyati.imsak)
                put("fajr", s.prayer.ihtiyati.fajr)
                put("sunrise", s.prayer.ihtiyati.sunrise)
                put("dhuha", s.prayer.ihtiyati.dhuha)
                put("dhuhr", s.prayer.ihtiyati.dhuhr)
                put("asr", s.prayer.ihtiyati.asr)
                put("maghrib", s.prayer.ihtiyati.maghrib)
                put("isha", s.prayer.ihtiyati.isha)
            })
        })
        put("notifications", JSONObject().apply {
            NotifiablePrayer.entries.forEach { prayer ->
                put(prayer.name, s.notifications.modeFor(prayer).name)
            }
            put("vibrateEnabled", s.notifications.vibrateEnabled)
            put("chimeId", s.notifications.chimeId)
            put("adhanSubuhId", s.notifications.adhanSubuhId)
            put("adhanRegulerId", s.notifications.adhanRegulerId)
            put("chimeVolume", s.notifications.chimeVolume)
            put("adhanVolume", s.notifications.adhanVolume)
        })
        put("appearance", JSONObject().apply {
            put("themeMode", s.appearance.themeMode.name)
            put("heroStyle", s.appearance.heroStyle.name)
            put("gaugeStyle", s.appearance.gaugeStyle.name)
            put("swipeDays", s.appearance.swipeDays)
            put("heroBackdrop", s.appearance.heroBackdrop.name)
            put("keepScreenOn", s.appearance.keepScreenOn)
            put("markNextPrayer", s.appearance.markNextPrayer)
            put("tabLabelMode", s.appearance.tabLabelMode.name)
            put("resumeLastTab", s.appearance.resumeLastTab)
            put("showImsakDhuha", s.appearance.showImsakDhuha)
            put("cardSize", s.appearance.cardSize.name)
            put("lastTabOrdinal", s.appearance.lastTabOrdinal)
        })
        put("general", JSONObject().apply {
            put("dateFollowsPhoneZone", s.general.dateFollowsPhoneZone)
            put("preAdhanReminder", s.general.preAdhanReminder)
            put("preAdhanMinutes", s.general.preAdhanMinutes)
            put("insertPosition", s.general.insertPosition.name)
        })
        put("performance", JSONObject().apply {
            put("mode", s.performance.mode.name)
            put("renderQuality", s.performance.renderQuality.name)
            put("customEffects", JSONObject().apply {
                put("blur", s.performance.customEffects.blur)
                put("lens", s.performance.customEffects.lens)
                put("chromatic", s.performance.customEffects.chromatic)
                put("highlight", s.performance.customEffects.highlight)
                put("tab", s.performance.customEffects.tab)
                put("marquee", s.performance.customEffects.marquee)
                put("haptic", s.performance.customEffects.haptic)
                put("preload", s.performance.customEffects.preload)
            })
        })
        put("data", JSONObject().apply {
            put("saveReadingHistory", s.data.saveReadingHistory)
        })
    }

    private fun decodeSettings(json: JSONObject): UserSettings {
        val defaults = UserSettings()
        val locationJson = json.optJSONObject("location") ?: JSONObject()
        val rawName = locationJson.optString("name", defaults.location.name).trim().take(200)
        val rawTimezone = locationJson.optString("timezone", defaults.location.timezone)
        val location = LocationSettings(
            name = rawName.ifBlank { defaults.location.name },
            latitude = locationJson.optDouble("latitude", defaults.location.latitude)
                .takeIf { it.isFinite() && it in -90.0..90.0 } ?: defaults.location.latitude,
            longitude = locationJson.optDouble("longitude", defaults.location.longitude)
                .takeIf { it.isFinite() && it in -180.0..180.0 } ?: defaults.location.longitude,
            elevationKnown = locationJson.optBoolean("elevationKnown", true),
            elevationM = locationJson.optDouble("elevationM", defaults.location.elevationM)
                .takeIf { it.isFinite() && it in -500.0..9000.0 } ?: defaults.location.elevationM,
            timezone = rawTimezone.takeIf { it.isNotBlank() && runCatching { ZoneId.of(it) }.isSuccess }
                ?: defaults.location.timezone,
            updatedAtEpochMs = locationJson.optLong("updatedAtEpochMs", 0L)
                .takeIf { it in 0L..4_102_444_800_000L } ?: 0L,
            accuracyM = locationJson.optDouble("accuracyM", -1.0)
                .takeIf { it.isFinite() && it in -1.0..100_000.0 } ?: -1.0,
            source = locationJson.optString("source", "").trim().take(16),
        )
        val prayerJson = json.optJSONObject("prayer") ?: JSONObject()
        val ihtiyatiJson = prayerJson.optJSONObject("ihtiyati") ?: JSONObject()
        val defaultPrayer = defaults.prayer
        val defaultIhtiyati = defaultPrayer.ihtiyati
        val methodId = prayerJson.optString("methodId", defaultPrayer.methodId).trim().take(64)
            .ifBlank { defaultPrayer.methodId }
        val legacy = defaultPrayer.forOlderProfile(methodId)
        val prayer = PrayerCalculationSettings(
            methodId = methodId,
            sunriseAngle = prayerJson.optDouble("sunriseAngle", legacy.sunriseAngle),
            dhuhaAngle = prayerJson.optDouble("dhuhaAngle", legacy.dhuhaAngle),
            dhuhrExtraSeconds = prayerJson.optInt("dhuhrExtraSeconds", legacy.dhuhrExtraSeconds),
            falakDip = prayerJson.optBoolean("falakDip", legacy.falakDip),
            falakTable = prayerJson.optBoolean("falakTable", legacy.falakTable),
            imsakFromBase = prayerJson.optBoolean("imsakFromBase", legacy.imsakFromBase),
            dhuhaByAngle = prayerJson.optBoolean("dhuhaByAngle", legacy.dhuhaByAngle),
            fajrAngle = prayerJson.optDouble("fajrAngle", defaultPrayer.fajrAngle)
                .takeIf { it.isFinite() && it in 0.5..30.0 } ?: defaultPrayer.fajrAngle,
            ishaAngle = prayerJson.optDouble("ishaAngle", defaultPrayer.ishaAngle)
                .takeIf { it.isFinite() && it in 0.5..30.0 } ?: defaultPrayer.ishaAngle,
            maghribAngle = prayerJson.optDouble("maghribAngle", defaultPrayer.maghribAngle)
                .takeIf { it.isFinite() && it in 0.0..30.0 } ?: defaultPrayer.maghribAngle,
            asrShadowFactor = prayerJson.optDouble("asrShadowFactor", defaultPrayer.asrShadowFactor)
                .takeIf { it.isFinite() && it in 0.5..5.0 } ?: defaultPrayer.asrShadowFactor,
            imsakMinutesBeforeFajr = prayerJson.optInt("imsakMinutesBeforeFajr", defaultPrayer.imsakMinutesBeforeFajr)
                .coerceIn(0, 60),
            dhuhaMinutesAfterSunrise = prayerJson.optInt("dhuhaMinutesAfterSunrise", defaultPrayer.dhuhaMinutesAfterSunrise)
                .coerceIn(0, 120),
            ihtiyati = PrayerIhtiyatiSettings(
                imsak = ihtiyatiJson.optInt("imsak", defaultIhtiyati.imsak).coerceIn(-30, 30),
                fajr = ihtiyatiJson.optInt("fajr", defaultIhtiyati.fajr).coerceIn(-30, 30),
                sunrise = ihtiyatiJson.optInt("sunrise", defaultIhtiyati.sunrise).coerceIn(-30, 30),
                dhuha = ihtiyatiJson.optInt("dhuha", defaultIhtiyati.dhuha).coerceIn(-30, 30),
                dhuhr = ihtiyatiJson.optInt("dhuhr", defaultIhtiyati.dhuhr).coerceIn(-30, 30),
                asr = ihtiyatiJson.optInt("asr", defaultIhtiyati.asr).coerceIn(-30, 30),
                maghrib = ihtiyatiJson.optInt("maghrib", defaultIhtiyati.maghrib).coerceIn(-30, 30),
                isha = ihtiyatiJson.optInt("isha", defaultIhtiyati.isha).coerceIn(-30, 30),
            ),
            altitudeCorrection = prayerJson.optBoolean("altitudeCorrection", defaultPrayer.altitudeCorrection),
            timeFormat = prayerJson.enumOr("timeFormat", defaultPrayer.timeFormat, PrayerTimeFormat.entries),
            timeStandard = prayerJson.enumOr("timeStandard", defaultPrayer.timeStandard, PrayerTimeStandard.entries),
        )
        val notificationsJson = json.optJSONObject("notifications") ?: JSONObject()
        val defaultNotifications = defaults.notifications
        val legacyVibrate = NotifiablePrayer.entries.any { prayerEntry ->
            isLegacyVibrateAlertMode(notificationsJson.optString(prayerEntry.name, ""))
        }
        val explicitVibrate = if (
            notificationsJson.has("vibrateEnabled") && !notificationsJson.isNull("vibrateEnabled")
        ) {
            notificationsJson.optBoolean("vibrateEnabled", defaultNotifications.vibrateEnabled)
        } else {
            null
        }
        val chimeId = if (notificationsJson.isNull("chimeId")) {
            defaultNotifications.chimeId
        } else {
            notificationsJson.optString("chimeId", defaultNotifications.chimeId)
        }
        val adhanSubuhId = if (notificationsJson.isNull("adhanSubuhId")) {
            defaultNotifications.adhanSubuhId
        } else {
            notificationsJson.optString("adhanSubuhId", defaultNotifications.adhanSubuhId)
        }
        val adhanRegulerId = if (notificationsJson.isNull("adhanRegulerId")) {
            defaultNotifications.adhanRegulerId
        } else {
            notificationsJson.optString("adhanRegulerId", defaultNotifications.adhanRegulerId)
        }
        var notifications = PrayerNotificationSettings(
            vibrateEnabled = explicitVibrate ?: legacyVibrate,
            chimeId = chimeId,
            adhanSubuhId = adhanSubuhId,
            adhanRegulerId = adhanRegulerId,
            chimeVolume = notificationsJson.optInt("chimeVolume", defaultNotifications.chimeVolume),
            adhanVolume = notificationsJson.optInt("adhanVolume", defaultNotifications.adhanVolume),
        )
        NotifiablePrayer.entries.forEach { prayerEntry ->
            val fallback = defaultNotifications.modeFor(prayerEntry)
            val raw = notificationsJson.optString(prayerEntry.name, "")
            val mode = parsePrayerAlertMode(raw, fallback)
            notifications = notifications.withMode(prayerEntry, mode)
        }
        notifications = notifications.sanitized()
        val appearanceJson = json.optJSONObject("appearance") ?: JSONObject()
        val defaultAppearance = defaults.appearance
        val appearance = AppearanceSettings(
            themeMode = appearanceJson.enumOr("themeMode", defaultAppearance.themeMode, ThemeMode.entries),
            heroStyle = appearanceJson.enumOr("heroStyle", defaultAppearance.heroStyle, HeroStyle.entries),
            gaugeStyle = appearanceJson.enumOr("gaugeStyle", defaultAppearance.gaugeStyle, GaugeStyle.entries),
            swipeDays = appearanceJson.optBoolean("swipeDays", defaultAppearance.swipeDays),
            heroBackdrop = appearanceJson.enumOr("heroBackdrop", defaultAppearance.heroBackdrop, HeroBackdropStyle.entries),
            keepScreenOn = appearanceJson.optBoolean("keepScreenOn", defaultAppearance.keepScreenOn),
            markNextPrayer = appearanceJson.optBoolean("markNextPrayer", defaultAppearance.markNextPrayer),
            tabLabelMode = appearanceJson.enumOr("tabLabelMode", defaultAppearance.tabLabelMode, TabLabelMode.entries),
            resumeLastTab = appearanceJson.optBoolean("resumeLastTab", defaultAppearance.resumeLastTab),
            showImsakDhuha = appearanceJson.optBoolean("showImsakDhuha", defaultAppearance.showImsakDhuha),
            cardSize = appearanceJson.enumOr("cardSize", defaultAppearance.cardSize, CardSize.entries),
            lastTabOrdinal = appearanceJson.optInt("lastTabOrdinal", defaultAppearance.lastTabOrdinal).coerceIn(0, 2),
        )
        val generalJson = json.optJSONObject("general") ?: JSONObject()
        val defaultGeneral = defaults.general
        val general = GeneralSettings(
            dateFollowsPhoneZone = generalJson.optBoolean("dateFollowsPhoneZone", defaultGeneral.dateFollowsPhoneZone),
            preAdhanReminder = generalJson.optBoolean("preAdhanReminder", defaultGeneral.preAdhanReminder),
            preAdhanMinutes = generalJson.optInt("preAdhanMinutes", defaultGeneral.preAdhanMinutes).coerceIn(1, 60),
            insertPosition = generalJson.enumOr("insertPosition", defaultGeneral.insertPosition, InsertPosition.entries),
        )
        val performanceJson = json.optJSONObject("performance") ?: JSONObject()
        val fxJson = performanceJson.optJSONObject("customEffects") ?: JSONObject()
        val defaultPerformance = defaults.performance
        val defaultFx = defaultPerformance.customEffects
        val performance = PerformanceSettings(
            mode = performanceJson.enumOr("mode", defaultPerformance.mode, PerformanceMode.entries),
            renderQuality = performanceJson.enumOr(
                "renderQuality", defaultPerformance.renderQuality, RenderQuality.entries,
            ),
            customEffects = EffectFlags(
                blur = fxJson.optBoolean("blur", defaultFx.blur),
                lens = fxJson.optBoolean("lens", defaultFx.lens),
                chromatic = fxJson.optBoolean("chromatic", defaultFx.chromatic),
                highlight = fxJson.optBoolean("highlight", defaultFx.highlight),
                tab = fxJson.optBoolean("tab", defaultFx.tab),
                marquee = fxJson.optBoolean("marquee", defaultFx.marquee),
                haptic = fxJson.optBoolean("haptic", defaultFx.haptic),
                preload = fxJson.optBoolean("preload", defaultFx.preload),
            ),
        )
        val dataJson = json.optJSONObject("data") ?: JSONObject()
        val data = DataSettings(
            saveReadingHistory = dataJson.optBoolean("saveReadingHistory", defaults.data.saveReadingHistory),
        )
        return UserSettings(
            location = location,
            prayer = prayer,
            notifications = notifications,
            appearance = appearance,
            general = general,
            performance = performance,
            data = data,
        )
    }

    private fun encodeTracker(entries: Map<String, Set<String>>): JSONObject = JSONObject().apply {
        entries.toSortedMap().forEach { (date, keys) ->
            put(date, JSONArray().apply { keys.sorted().forEach { put(it) } })
        }
    }

    private fun decodeTracker(json: JSONObject?): Map<String, Set<String>> {
        if (json == null) return emptyMap()
        val validKeys = ObligatoryPrayerKeys.map { it.name }.toSet()
        val result = sortedMapOf<String, Set<String>>()
        val names = json.keys()
        while (names.hasNext()) {
            val date = names.next()
            if (runCatching { LocalDate.parse(date) }.isFailure) continue
            val array = json.optJSONArray(date) ?: continue
            val keys = buildSet {
                for (index in 0 until array.length()) {
                    val key = array.optString(index)
                    if (key in validKeys) add(key)
                }
            }
            if (keys.isNotEmpty()) result[date] = keys
        }
        return result.entries
            .sortedByDescending { it.key }
            .take(MAX_TRACKER_DATES)
            .associate { it.key to it.value }
            .toSortedMap()
    }

    private fun <T : Enum<T>> JSONObject.enumOr(key: String, default: T, entries: List<T>): T {
        val raw = optString(key)
        return entries.firstOrNull { it.name == raw } ?: default
    }
}
