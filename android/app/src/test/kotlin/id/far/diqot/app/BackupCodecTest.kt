package id.far.diqot.app

import id.far.diqot.core.preferences.AppearanceSettings
import id.far.diqot.core.preferences.DataSettings
import id.far.diqot.core.preferences.EffectFlags
import id.far.diqot.core.preferences.GeneralSettings
import id.far.diqot.core.preferences.HeroStyle
import id.far.diqot.core.preferences.InsertPosition
import id.far.diqot.core.preferences.LocationSettings
import id.far.diqot.core.preferences.NotifiablePrayer
import id.far.diqot.core.preferences.PerformanceMode
import id.far.diqot.core.preferences.PerformanceSettings
import id.far.diqot.core.preferences.PrayerCalculationSettings
import id.far.diqot.core.preferences.PrayerAlertDefaults
import id.far.diqot.core.preferences.PrayerAlertMode
import id.far.diqot.core.preferences.PrayerIhtiyatiSettings
import id.far.diqot.core.preferences.PrayerNotificationSettings
import id.far.diqot.core.preferences.PrayerTimeFormat
import id.far.diqot.core.preferences.PrayerTimeStandard
import id.far.diqot.core.preferences.RenderQuality
import id.far.diqot.core.music.MusicBackup
import id.far.diqot.core.music.MusicFavorite
import id.far.diqot.core.music.MusicSearchHistoryEntry
import id.far.diqot.core.music.MusicSettings
import id.far.diqot.core.nativebridge.MusicAudioTier
import id.far.diqot.core.preferences.ThemeMode
import id.far.diqot.core.preferences.UserSettings
import id.far.diqot.core.nativebridge.SholawatJenis
import id.far.diqot.core.sholawat.MajelisList
import id.far.diqot.core.sholawat.ReaderDisplayMode
import id.far.diqot.core.sholawat.ReaderPreferences
import id.far.diqot.core.sholawat.SholawatBookmark
import id.far.diqot.core.sholawat.SholawatCustomReading
import id.far.diqot.core.sholawat.SholawatHistoryEntry
import id.far.diqot.core.sholawat.SholawatNote
import id.far.diqot.core.sholawat.SholawatUserState
import id.far.diqot.core.sholawat.UserTag
import id.far.diqot.core.tasbih.TasbihSession
import id.far.diqot.core.tasbih.TasbihState
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupCodecTest {
    private fun sampleSettings() = UserSettings(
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
            sunriseAngle = 0.808,
            dhuhaByAngle = false,
            dhuhaAngle = 5.25,
            dhuhrExtraSeconds = 30,
            falakDip = true,
            falakTable = true,
            asrShadowFactor = 1.25,
            imsakMinutesBeforeFajr = 12,
            dhuhaMinutesAfterSunrise = 20,
            ihtiyati = PrayerIhtiyatiSettings(
                imsak = 1, fajr = 2, sunrise = 3, dhuha = 4, dhuhr = 5, asr = 6, maghrib = 7, isha = 8,
            ),
            altitudeCorrection = false,
            timeFormat = PrayerTimeFormat.Clock12,
            timeStandard = PrayerTimeStandard.Istiwak,
        ),
        notifications = PrayerNotificationSettings()
            .withMode(NotifiablePrayer.Imsak, PrayerAlertMode.VISUAL)
            .withMode(NotifiablePrayer.Fajr, PrayerAlertMode.ADHAN)
            .withMode(NotifiablePrayer.Isha, PrayerAlertMode.OFF)
            .copy(
                vibrateEnabled = true,
                chimeId = "notif_chime_060",
                chimeVolume = 55,
                adhanVolume = 85,
            ),
        appearance = AppearanceSettings(
            themeMode = ThemeMode.Dark,
            heroStyle = HeroStyle.Compact,
            swipeDays = false,
            resumeLastTab = true,
            lastTabOrdinal = 1,
        ),
        general = GeneralSettings(
            dateFollowsPhoneZone = false,
            preAdhanReminder = true,
            preAdhanMinutes = 15,
            insertPosition = InsertPosition.Top,
        ),
        performance = PerformanceSettings(
            mode = PerformanceMode.Custom,
            renderQuality = RenderQuality.Low,
            customEffects = EffectFlags(blur = false, lens = false, preload = false),
        ),
        data = DataSettings(saveReadingHistory = false),
    )

    private fun sampleSholawat() = SholawatUserState(
        favorites = setOf("ibrahimiyah", "burdah"),
        bookmarks = listOf(SholawatBookmark("ibrahimiyah", 1, "Bagian 1", "Ya Nabi...", 123L)),
        history = listOf(SholawatHistoryEntry("burdah", 456L)),
        readerPreferences = ReaderPreferences(
            displayMode = ReaderDisplayMode.ArabLatin,
            arabicSizeSp = 34,
            latinSizeSp = 18,
            keepScreenOn = true,
            boldArabic = true,
            boldLatin = true,
        ),
        majelisLists = listOf(MajelisList("m1", "Kumpulan", listOf("ibrahimiyah"), 789L, note = "Catatan kumpulan")),
        userTags = listOf(UserTag("tag-1", "sering-dibaca")),
        readingTags = mapOf("ibrahimiyah" to setOf("tag-1")),
        notes = listOf(SholawatNote("note-1", "Catatan", "Isi catatan", "m1", 1000L)),
        customReadings = listOf(
            SholawatCustomReading(
                id = "custom-1",
                title = "Sholawat Kustom",
                jenis = SholawatJenis.Arab,
                primaryText = "اَللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ",
                latin = "Allahumma shalli 'ala Muhammad",
                translation = "Ya Allah, berilah sholawat kepada Nabi Muhammad.",
                createdAtEpochMs = 100L,
                updatedAtEpochMs = 200L,
            ),
        ),
        editedTitles = mapOf("ibrahimiyah" to "Ibrahimiyah Pagi"),
    )

    @Test
    fun settingsSholawatAndTrackerRoundTrip() {
        val settings = sampleSettings()
        val sholawat = sampleSholawat()
        val tracker = mapOf(
            "2026-12-21" to setOf("Fajr", "Asr"),
            "2026-12-20" to setOf("Isha"),
        )
        val tasbih = TasbihState(
            dzikir = "Alhamdulillah",
            count = 12,
            target = 99,
            history = listOf(
                TasbihSession("s1", "Subhanallah", 33, 33, 1_700_000_000_000L),
            ),
        )
        val music = MusicBackup(
            settings = MusicSettings(
                quality = MusicAudioTier.Tinggi,
                wifiOnlyDownload = false,
                saveSearchHistory = true,
            ),
            favorites = listOf(
                MusicFavorite(
                    videoId = "vid-1",
                    title = "Lagu Satu",
                    artists = listOf("Artis A"),
                    durationSeconds = 215,
                    thumbnailUrl = "https://img.example/1.jpg",
                    addedAtEpochMs = 100L,
                ),
            ),
            searchHistory = listOf(MusicSearchHistoryEntry("Lagu Populer", 200L)),
        )
        val encoded = BackupCodec.encode(
            settings,
            sholawat,
            tracker,
            tasbih,
            music,
            exportedAtMs = 1_700_000_000_000L,
        )
        val root = JSONObject(encoded)
        assertEquals("diqot", root.getString("app"))
        assertEquals(1, root.getInt("format"))
        assertEquals(2, root.getJSONObject("tracker").length())
        assertEquals("Alhamdulillah", root.getJSONObject("tasbih").getString("dzikir"))
        assertEquals("Tinggi", root.getJSONObject("music").getJSONObject("settings").getString("quality"))
        val notificationsJson = root.getJSONObject("settings").getJSONObject("notifications")
        assertEquals("ADHAN", notificationsJson.getString("Fajr"))
        assertEquals("VISUAL", notificationsJson.getString("Imsak"))
        assertTrue(notificationsJson.getBoolean("vibrateEnabled"))
        assertEquals("notif_chime_060", notificationsJson.getString("chimeId"))
        assertEquals("adhan_subuh_afasy", notificationsJson.getString("adhanSubuhId"))
        assertEquals("adhan_reguler_hamathani", notificationsJson.getString("adhanRegulerId"))
        assertEquals(55, notificationsJson.getInt("chimeVolume"))
        assertEquals(85, notificationsJson.getInt("adhanVolume"))

        val payload = BackupCodec.decode(encoded).getOrThrow()
        assertEquals(settings, payload.settings)
        assertEquals(sholawat, payload.sholawat)
        assertEquals(tracker, payload.tracker)
        assertEquals(tasbih, payload.tasbih)
        assertEquals(music, payload.music)
    }

    @Test
    fun oldBackupWithoutSholawatOrTrackerDecodesToDefaults() {
        val raw = JSONObject().apply {
            put("app", "diqot")
            put("format", 1)
            put("settings", JSONObject())
        }.toString()
        val payload = BackupCodec.decode(raw).getOrThrow()
        assertEquals(UserSettings(), payload.settings)
        assertEquals(SholawatUserState(), payload.sholawat)
        assertTrue(payload.tracker.isEmpty())
        assertEquals(TasbihState(), payload.tasbih)
        assertEquals(MusicBackup(), payload.music)
    }

    @Test
    fun wrongAppTagOrUnsupportedFormatIsRejected() {
        val wrongApp = JSONObject().apply {
            put("app", "aplikasi-lain")
            put("format", 1)
        }.toString()
        assertTrue(BackupCodec.decode(wrongApp).isFailure)

        val futureFormat = JSONObject().apply {
            put("app", "diqot")
            put("format", 99)
        }.toString()
        val result = BackupCodec.decode(futureFormat)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("Versi cadangan tidak didukung"))
    }

    @Test
    fun oversizedBackupIsRejectedBeforeParsing() {
        val raw = "x".repeat(BackupCodec.MAX_BACKUP_CHARS + 1)
        val result = BackupCodec.decode(raw)
        assertTrue(result.isFailure)
        assertEquals("File cadangan terlalu besar.", result.exceptionOrNull()?.message)
    }

    @Test
    fun invalidLocationPrayerAndGeneralValuesAreSanitized() {
        val raw = JSONObject().apply {
            put("app", "diqot")
            put("format", 1)
            put(
                "settings",
                JSONObject().apply {
                    put(
                        "location",
                        JSONObject().apply {
                            put("name", "   ")
                            put("latitude", 999.0)
                            put("longitude", -999.0)
                            put("elevationM", 99_999.0)
                            put("timezone", "Mars/Phobos")
                        },
                    )
                    put(
                        "prayer",
                        JSONObject().apply {
                            put("methodId", "   ")
                            put("fajrAngle", 99.0)
                            put("ishaAngle", 0.0)
                            put("maghribAngle", 99.0)
                            put("asrShadowFactor", 99.0)
                            put("imsakMinutesBeforeFajr", 500)
                            put("dhuhaMinutesAfterSunrise", -5)
                            put(
                                "ihtiyati",
                                JSONObject().apply {
                                    put("fajr", 500)
                                    put("isha", -500)
                                },
                            )
                        },
                    )
                    put(
                        "general",
                        JSONObject().apply {
                            put("dateFollowsPhoneZone", false)
                            put("preAdhanMinutes", 500)
                        },
                    )
                },
            )
        }.toString()

        val payload = BackupCodec.decode(raw).getOrThrow()
        val defaults = UserSettings()
        val location = payload.settings.location
        assertEquals(defaults.location.name, location.name)
        assertEquals(defaults.location.latitude, location.latitude, 0.0)
        assertEquals(defaults.location.longitude, location.longitude, 0.0)
        assertEquals(defaults.location.elevationM, location.elevationM, 0.0)
        assertEquals(defaults.location.timezone, location.timezone)

        val prayer = payload.settings.prayer
        assertEquals(defaults.prayer.methodId, prayer.methodId)
        assertEquals(defaults.prayer.fajrAngle, prayer.fajrAngle, 0.0)
        assertEquals(defaults.prayer.ishaAngle, prayer.ishaAngle, 0.0)
        assertEquals(defaults.prayer.maghribAngle, prayer.maghribAngle, 0.0)
        assertEquals(defaults.prayer.asrShadowFactor, prayer.asrShadowFactor, 0.0)
        assertEquals(60, prayer.imsakMinutesBeforeFajr)
        assertEquals(0, prayer.dhuhaMinutesAfterSunrise)
        assertEquals(30, prayer.ihtiyati.fajr)
        assertEquals(-30, prayer.ihtiyati.isha)

        assertFalse(payload.settings.general.dateFollowsPhoneZone)
        assertEquals(60, payload.settings.general.preAdhanMinutes)
    }

    @Test
    fun trackerDecodeFiltersInvalidDatesAndSlotKeys() {
        val raw = JSONObject().apply {
            put("app", "diqot")
            put("format", 1)
            put(
                "tracker",
                JSONObject().apply {
                    put("2026-12-21", JSONArray().put("Fajr").put("Dhuha").put("Isha").put(""))
                    put("bukan-tanggal", JSONArray().put("Fajr"))
                    put("2026-12-20", JSONArray().put("Dhuha"))
                    put("2026-12-19", "bukan-array")
                },
            )
        }.toString()
        val tracker = BackupCodec.decode(raw).getOrThrow().tracker
        assertEquals(mapOf("2026-12-21" to setOf("Fajr", "Isha")), tracker)
    }

    @Test
    fun trackerDecodeCapsNumberOfDatesKeepingNewest() {
        val start = LocalDate.of(2025, 1, 1)
        val trackerJson = JSONObject()
        repeat(400) { offset ->
            trackerJson.put(start.plusDays(offset.toLong()).toString(), JSONArray().put("Fajr"))
        }
        val raw = JSONObject().apply {
            put("app", "diqot")
            put("format", 1)
            put("tracker", trackerJson)
        }.toString()
        val tracker = BackupCodec.decode(raw).getOrThrow().tracker
        assertEquals(BackupCodec.MAX_TRACKER_DATES, tracker.size)
        assertTrue(tracker.containsKey(start.plusDays(399).toString()))
        assertFalse(tracker.containsKey(start.toString()))
    }

    @Test
    fun oldCustomProfileKeepsLegacyAnchors() {
        val raw = """{"app":"diqot","format":1,"settings":{"prayer":{"methodId":"custom"}}}"""
        val prayer = BackupCodec.decode(raw).getOrThrow().settings.prayer
        assertTrue(prayer.imsakFromBase)
        assertFalse(prayer.dhuhaByAngle)
    }

    @Test
    fun oldFalakProfilesUseTheTableWhileCustomProfilesKeepTheirOwnEngine() {
        fun decode(id: String, explicit: String = ""): PrayerCalculationSettings {
            val raw = """{"app":"diqot","format":1,"settings":{"prayer":{"methodId":"$id"$explicit}}}"""
            return BackupCodec.decode(raw).getOrThrow().settings.prayer
        }
        assertTrue(decode("falak-19.8-17.8").falakTable)
        assertFalse(decode("custom").falakTable)
        assertFalse(decode("indonesia-20-18").falakTable)
        assertFalse(decode("falak-19.8-17.8", ""","falakTable":false""").falakTable)
    }

    @Test
    fun legacyBackupNotificationModesMigrateAndEnableVibration() {
        val raw = JSONObject().apply {
            put("app", "diqot")
            put("format", 1)
            put(
                "settings",
                JSONObject().apply {
                    put(
                        "notifications",
                        JSONObject().apply {
                            put("Imsak", "Silent")
                            put("Fajr", "Vibrate")
                            put("Dhuhr", "Sound")
                            put("Asr", "Off")
                            put("Maghrib", "Vibrate")
                            put("Isha", "Sound")
                        },
                    )
                },
            )
        }.toString()

        val notifications = BackupCodec.decode(raw).getOrThrow().settings.notifications
        assertEquals(PrayerAlertMode.VISUAL, notifications.imsak)
        assertEquals(PrayerAlertMode.VISUAL, notifications.fajr)
        assertEquals(PrayerAlertMode.CHIME, notifications.dhuhr)
        assertEquals(PrayerAlertMode.OFF, notifications.asr)
        assertEquals(PrayerAlertMode.VISUAL, notifications.maghrib)
        assertEquals(PrayerAlertMode.CHIME, notifications.isha)
        assertTrue(notifications.vibrateEnabled)
        assertEquals(PrayerAlertDefaults.CHIME_ID, notifications.chimeId)
        assertEquals(PrayerAlertDefaults.ADHAN_SUBUH_ID, notifications.adhanSubuhId)
        assertEquals(PrayerAlertDefaults.ADHAN_REGULER_ID, notifications.adhanRegulerId)
        assertEquals(PrayerAlertDefaults.CHIME_VOLUME, notifications.chimeVolume)
        assertEquals(PrayerAlertDefaults.ADHAN_VOLUME, notifications.adhanVolume)
    }

    @Test
    fun explicitNotificationVibrationWinsAndInvalidAudioFieldsAreSanitized() {
        val raw = JSONObject().apply {
            put("app", "diqot")
            put("format", 1)
            put(
                "settings",
                JSONObject().apply {
                    put(
                        "notifications",
                        JSONObject().apply {
                            put("Imsak", "ADHAN")
                            put("Fajr", "Vibrate")
                            put("vibrateEnabled", false)
                            put("chimeId", "bad id!")
                            put("adhanSubuhId", "Adhan-Subuh")
                            put("adhanRegulerId", "adhan_reguler_custom_01")
                            put("chimeVolume", -20)
                            put("adhanVolume", 250)
                        },
                    )
                },
            )
        }.toString()

        val notifications = BackupCodec.decode(raw).getOrThrow().settings.notifications
        assertEquals(PrayerAlertMode.CHIME, notifications.imsak)
        assertEquals(PrayerAlertMode.VISUAL, notifications.fajr)
        assertFalse(notifications.vibrateEnabled)
        assertEquals(PrayerAlertDefaults.CHIME_ID, notifications.chimeId)
        assertEquals(PrayerAlertDefaults.ADHAN_SUBUH_ID, notifications.adhanSubuhId)
        assertEquals("adhan_reguler_custom_01", notifications.adhanRegulerId)
        assertEquals(0, notifications.chimeVolume)
        assertEquals(100, notifications.adhanVolume)
    }

    @Test
    fun newBackupWithDisabledVibrationDoesNotReEnableIt() {
        val raw = JSONObject().apply {
            put("app", "diqot")
            put("format", 1)
            put(
                "settings",
                JSONObject().apply {
                    put(
                        "notifications",
                        JSONObject().apply {
                            put("Fajr", "ADHAN")
                            put("vibrateEnabled", false)
                        },
                    )
                },
            )
        }.toString()

        val notifications = BackupCodec.decode(raw).getOrThrow().settings.notifications
        assertEquals(PrayerAlertMode.ADHAN, notifications.fajr)
        assertFalse(notifications.vibrateEnabled)
        assertEquals(PrayerAlertMode.OFF, notifications.imsak)
        assertEquals(PrayerAlertMode.CHIME, notifications.dhuhr)
    }
}
