package id.farfajr.app

import id.farfajr.core.preferences.AppearanceSettings
import id.farfajr.core.preferences.CardSize
import id.farfajr.core.preferences.DataSettings
import id.farfajr.core.preferences.EffectFlags
import id.farfajr.core.preferences.GeneralSettings
import id.farfajr.core.preferences.GaugeStyle
import id.farfajr.core.preferences.HeroBackdropStyle
import id.farfajr.core.preferences.HeroStyle
import id.farfajr.core.preferences.InsertPosition
import id.farfajr.core.preferences.LocationSettings
import id.farfajr.core.preferences.NotifiablePrayer
import id.farfajr.core.preferences.PerformanceMode
import id.farfajr.core.preferences.PerformanceSettings
import id.farfajr.core.preferences.PrayerCalculationSettings
import id.farfajr.core.preferences.PrayerIhtiyatiSettings
import id.farfajr.core.preferences.PrayerNotificationMode
import id.farfajr.core.preferences.PrayerNotificationSettings
import id.farfajr.core.preferences.PrayerTimeFormat
import id.farfajr.core.preferences.PrayerTimeStandard
import id.farfajr.core.preferences.RenderQuality
import id.farfajr.core.preferences.ShortcutCardStyle
import id.farfajr.core.preferences.ShortcutTheme
import id.farfajr.core.preferences.TabLabelMode
import id.farfajr.core.preferences.ThemeMode
import id.farfajr.core.preferences.UserSettings
import id.farfajr.core.sholawat.MajelisList
import id.farfajr.core.sholawat.ReaderDisplayMode
import id.farfajr.core.sholawat.ReaderPreferences
import id.farfajr.core.sholawat.SholawatBookmark
import id.farfajr.core.sholawat.SholawatHistoryEntry
import id.farfajr.core.sholawat.SholawatUserState
import org.json.JSONArray
import org.json.JSONObject

internal data class BackupPayload(
    val settings: UserSettings,
    val sholawat: SholawatUserState,
)

/**
 * Codec cadangan lokal far-fajr (JSON):
 * - seluruh pengaturan (lokasi, hisab, notifikasi, tampilan, umum, performa, data);
 * - seluruh data pengguna Buku Sholawat (favorit, bookmark, riwayat, preferensi baca, majelis).
 */
internal object BackupCodec {
    private const val APP_TAG = "far-fajr"
    private const val FORMAT_VERSION = 1

    fun encode(
        settings: UserSettings,
        sholawat: SholawatUserState,
        exportedAtMs: Long = System.currentTimeMillis(),
    ): String {
        return JSONObject().apply {
            put("app", APP_TAG)
            put("format", FORMAT_VERSION)
            put("exportedAtMs", exportedAtMs)
            put("settings", encodeSettings(settings))
            put("sholawat", encodeSholawat(sholawat))
        }.toString(2)
    }

    fun decode(raw: String): Result<BackupPayload> = runCatching {
        val root = JSONObject(raw)
        require(root.optString("app") == APP_TAG) { "Bukan file cadangan far-fajr." }
        val format = root.optInt("format", 0)
        require(format in 1..FORMAT_VERSION) { "Versi cadangan tidak didukung ($format)." }
        val settingsJson = root.optJSONObject("settings") ?: JSONObject()
        val sholawatJson = root.optJSONObject("sholawat") ?: JSONObject()
        BackupPayload(
            settings = decodeSettings(settingsJson),
            sholawat = decodeSholawat(sholawatJson),
        )
    }

    private fun encodeSettings(s: UserSettings): JSONObject = JSONObject().apply {
        put("location", JSONObject().apply {
            put("name", s.location.name)
            put("latitude", s.location.latitude)
            put("longitude", s.location.longitude)
            put("elevationM", s.location.elevationM)
            put("timezone", s.location.timezone)
        })
        put("prayer", JSONObject().apply {
            put("methodId", s.prayer.methodId)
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
        })
        put("appearance", JSONObject().apply {
            put("themeMode", s.appearance.themeMode.name)
            put("heroStyle", s.appearance.heroStyle.name)
            put("gaugeStyle", s.appearance.gaugeStyle.name)
            put("swipeDays", s.appearance.swipeDays)
            put("heroBackdrop", s.appearance.heroBackdrop.name)
            put("keepScreenOn", s.appearance.keepScreenOn)
            put("markNextPrayer", s.appearance.markNextPrayer)
            put("shortcutCardStyle", s.appearance.shortcutCardStyle.name)
            put("shortcutTheme", s.appearance.shortcutTheme.name)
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
        val location = LocationSettings(
            name = locationJson.optString("name", defaults.location.name),
            latitude = locationJson.optDouble("latitude", defaults.location.latitude),
            longitude = locationJson.optDouble("longitude", defaults.location.longitude),
            elevationM = locationJson.optDouble("elevationM", defaults.location.elevationM),
            timezone = locationJson.optString("timezone", defaults.location.timezone),
        )
        val prayerJson = json.optJSONObject("prayer") ?: JSONObject()
        val ihtiyatiJson = prayerJson.optJSONObject("ihtiyati") ?: JSONObject()
        val defaultPrayer = defaults.prayer
        val defaultIhtiyati = defaultPrayer.ihtiyati
        val prayer = PrayerCalculationSettings(
            methodId = prayerJson.optString("methodId", defaultPrayer.methodId),
            fajrAngle = prayerJson.optDouble("fajrAngle", defaultPrayer.fajrAngle),
            ishaAngle = prayerJson.optDouble("ishaAngle", defaultPrayer.ishaAngle),
            maghribAngle = prayerJson.optDouble("maghribAngle", defaultPrayer.maghribAngle),
            asrShadowFactor = prayerJson.optDouble("asrShadowFactor", defaultPrayer.asrShadowFactor),
            imsakMinutesBeforeFajr = prayerJson.optInt("imsakMinutesBeforeFajr", defaultPrayer.imsakMinutesBeforeFajr),
            dhuhaMinutesAfterSunrise = prayerJson.optInt("dhuhaMinutesAfterSunrise", defaultPrayer.dhuhaMinutesAfterSunrise),
            ihtiyati = PrayerIhtiyatiSettings(
                imsak = ihtiyatiJson.optInt("imsak", defaultIhtiyati.imsak),
                fajr = ihtiyatiJson.optInt("fajr", defaultIhtiyati.fajr),
                sunrise = ihtiyatiJson.optInt("sunrise", defaultIhtiyati.sunrise),
                dhuha = ihtiyatiJson.optInt("dhuha", defaultIhtiyati.dhuha),
                dhuhr = ihtiyatiJson.optInt("dhuhr", defaultIhtiyati.dhuhr),
                asr = ihtiyatiJson.optInt("asr", defaultIhtiyati.asr),
                maghrib = ihtiyatiJson.optInt("maghrib", defaultIhtiyati.maghrib),
                isha = ihtiyatiJson.optInt("isha", defaultIhtiyati.isha),
            ),
            altitudeCorrection = prayerJson.optBoolean("altitudeCorrection", defaultPrayer.altitudeCorrection),
            timeFormat = prayerJson.enumOr("timeFormat", defaultPrayer.timeFormat, PrayerTimeFormat.entries),
            timeStandard = prayerJson.enumOr("timeStandard", defaultPrayer.timeStandard, PrayerTimeStandard.entries),
        )
        val notificationsJson = json.optJSONObject("notifications") ?: JSONObject()
        val defaultNotifications = defaults.notifications
        var notifications = PrayerNotificationSettings()
        NotifiablePrayer.entries.forEach { prayerEntry ->
            val fallback = defaultNotifications.modeFor(prayerEntry)
            val mode = notificationsJson.enumOr(prayerEntry.name, fallback, PrayerNotificationMode.entries)
            notifications = notifications.withMode(prayerEntry, mode)
        }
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
            shortcutCardStyle = appearanceJson.enumOr(
                "shortcutCardStyle", defaultAppearance.shortcutCardStyle, ShortcutCardStyle.entries,
            ),
            shortcutTheme = appearanceJson.enumOr("shortcutTheme", defaultAppearance.shortcutTheme, ShortcutTheme.entries),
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

    private fun encodeSholawat(s: SholawatUserState): JSONObject = JSONObject().apply {
        put("favorites", JSONArray().apply { s.favorites.sorted().forEach { put(it) } })
        put("bookmarks", JSONArray().apply {
            s.bookmarks.forEach { bookmark ->
                put(JSONObject().apply {
                    put("readingId", bookmark.readingId)
                    put("passageIndex", bookmark.passageIndex)
                    put("sectionTitle", bookmark.sectionTitle)
                    put("preview", bookmark.preview)
                    put("createdAtEpochMs", bookmark.createdAtEpochMs)
                })
            }
        })
        put("history", JSONArray().apply {
            s.history.forEach { entry ->
                put(JSONObject().apply {
                    put("readingId", entry.readingId)
                    put("lastOpenedAtEpochMs", entry.lastOpenedAtEpochMs)
                })
            }
        })
        put("readerPreferences", JSONObject().apply {
            put("displayMode", s.readerPreferences.displayMode.name)
            put("arabicSizeSp", s.readerPreferences.arabicSizeSp)
            put("latinSizeSp", s.readerPreferences.latinSizeSp)
            put("autoScrollSpeed", s.readerPreferences.autoScrollSpeed.toDouble())
            put("keepScreenOn", s.readerPreferences.keepScreenOn)
        })
        put("majelisLists", JSONArray().apply {
            s.majelisLists.forEach { list ->
                put(JSONObject().apply {
                    put("id", list.id)
                    put("name", list.name)
                    put("readingIds", JSONArray().apply { list.readingIds.forEach { put(it) } })
                    put("updatedAtEpochMs", list.updatedAtEpochMs)
                })
            }
        })
    }

    private fun decodeSholawat(json: JSONObject): SholawatUserState {
        val favorites = buildSet {
            val array = json.optJSONArray("favorites") ?: JSONArray()
            for (index in 0 until array.length()) {
                val id = array.optString(index)
                if (id.isNotBlank()) add(id)
            }
        }
        val bookmarks = buildList {
            val array = json.optJSONArray("bookmarks") ?: JSONArray()
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val readingId = item.optString("readingId")
                val passageIndex = item.optInt("passageIndex", -1)
                if (readingId.isBlank() || passageIndex < 0) continue
                add(
                    SholawatBookmark(
                        readingId = readingId,
                        passageIndex = passageIndex,
                        sectionTitle = item.optString("sectionTitle"),
                        preview = item.optString("preview"),
                        createdAtEpochMs = item.optLong("createdAtEpochMs", 0L),
                    )
                )
            }
        }
        val history = buildList {
            val array = json.optJSONArray("history") ?: JSONArray()
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val readingId = item.optString("readingId")
                if (readingId.isBlank()) continue
                add(
                    SholawatHistoryEntry(
                        readingId = readingId,
                        lastOpenedAtEpochMs = item.optLong("lastOpenedAtEpochMs", 0L),
                    )
                )
            }
        }
        val prefsJson = json.optJSONObject("readerPreferences") ?: JSONObject()
        val defaultPrefs = ReaderPreferences()
        val readerPreferences = ReaderPreferences(
            displayMode = prefsJson.enumOr("displayMode", defaultPrefs.displayMode, ReaderDisplayMode.entries),
            arabicSizeSp = prefsJson.optInt("arabicSizeSp", defaultPrefs.arabicSizeSp),
            latinSizeSp = prefsJson.optInt("latinSizeSp", defaultPrefs.latinSizeSp),
            autoScrollSpeed = prefsJson.optDouble("autoScrollSpeed", defaultPrefs.autoScrollSpeed.toDouble()).toFloat(),
            keepScreenOn = prefsJson.optBoolean("keepScreenOn", defaultPrefs.keepScreenOn),
        ).normalized()
        val majelisLists = buildList {
            val array = json.optJSONArray("majelisLists") ?: JSONArray()
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optString("id")
                val name = item.optString("name")
                if (id.isBlank() || name.isBlank()) continue
                val idsArray = item.optJSONArray("readingIds") ?: JSONArray()
                val readingIds = buildList {
                    for (idIndex in 0 until idsArray.length()) {
                        val readingId = idsArray.optString(idIndex)
                        if (readingId.isNotBlank()) add(readingId)
                    }
                }
                add(
                    MajelisList(
                        id = id,
                        name = name,
                        readingIds = readingIds,
                        updatedAtEpochMs = item.optLong("updatedAtEpochMs", 0L),
                    )
                )
            }
        }
        return SholawatUserState(
            favorites = favorites,
            bookmarks = bookmarks,
            history = history,
            readerPreferences = readerPreferences,
            majelisLists = majelisLists,
        )
    }

    private fun <T : Enum<T>> JSONObject.enumOr(key: String, default: T, entries: List<T>): T {
        val raw = optString(key)
        return entries.firstOrNull { it.name == raw } ?: default
    }
}
