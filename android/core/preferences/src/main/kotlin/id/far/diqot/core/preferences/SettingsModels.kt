package id.far.diqot.core.preferences

enum class PrayerTimeFormat(val label: String) {
    Clock24("24 jam"),
    Clock12("12 jam"),
}

enum class PrayerTimeStandard(val label: String, val description: String) {
    LocalCivil("Waktu Setempat", "WIB / WITA / WIT sesuai zona perangkat."),
    Istiwak("Istiwak (WIS)", "Zawal pukul 12.00 atau 00.00 jika memakai tabel Falak."),
    Ghurubiyah("Ghurubiyah", "Matahari terbenam pukul 12.00 atau 00.00 jika memakai tabel Falak."),
}

data class LocationSettings(
    val name: String = "Jakarta, Indonesia",
    val latitude: Double = -6.2088,
    val longitude: Double = 106.8456,
    val elevationM: Double = 8.0,
    val elevationKnown: Boolean = true,
    val timezone: String = "Asia/Jakarta",
    /** Waktu (epoch ms) lokasi terakhir diperbarui dari perangkat; 0 = belum tercatat. */
    val updatedAtEpochMs: Long = 0L,
    /** Akurasi horizontal dalam meter; nilai negatif = tidak diketahui. */
    val accuracyM: Double = -1.0,
    /** Penyedia fix terakhir: "gps", "network", "passive", atau kosong. */
    val source: String = "",
)

data class PrayerIhtiyatiSettings(
    val imsak: Int = 0,
    val fajr: Int = 2,
    val sunrise: Int = 0,
    val dhuha: Int = 0,
    val dhuhr: Int = 2,
    val asr: Int = 2,
    val maghrib: Int = 2,
    val isha: Int = 2,
)

data class PrayerCalculationSettings(
    val methodId: String = "indonesia-20-18",
    val fajrAngle: Double = 20.0,
    val ishaAngle: Double = 18.0,
    val sunriseAngle: Double = 0.833,
    val dhuhaAngle: Double = 4.5,
    val dhuhrExtraSeconds: Int = 0,
    val falakDip: Boolean = false,
    val falakTable: Boolean = false,
    val imsakFromBase: Boolean = false,
    val dhuhaByAngle: Boolean = true,
    val maghribAngle: Double = 0.833,
    val asrShadowFactor: Double = 1.0,
    val imsakMinutesBeforeFajr: Int = 10,
    val dhuhaMinutesAfterSunrise: Int = 15,
    val ihtiyati: PrayerIhtiyatiSettings = PrayerIhtiyatiSettings(),
    val altitudeCorrection: Boolean = true,
    val timeFormat: PrayerTimeFormat = PrayerTimeFormat.Clock24,
    val timeStandard: PrayerTimeStandard = PrayerTimeStandard.LocalCivil,
)

data class UserSettings(
    val location: LocationSettings = LocationSettings(),
    val prayer: PrayerCalculationSettings = PrayerCalculationSettings(),
    val notifications: PrayerNotificationSettings = PrayerNotificationSettings(),
    val appearance: AppearanceSettings = AppearanceSettings(),
    val general: GeneralSettings = GeneralSettings(),
    val performance: PerformanceSettings = PerformanceSettings(),
    val data: DataSettings = DataSettings(),
)

/** Mode perilaku notifikasi per waktu sholat. */
enum class PrayerAlertMode(val label: String) {
    /** Tidak ada alarm/notifikasi. */
    OFF("Mati"),

    /** Hanya banner notifikasi tanpa suara/getar. */
    VISUAL("Hening"),

    /** Notifikasi singkat + chime lembut dari notif/audio. */
    CHIME("Notif singkat"),

    /** Notifikasi ongoing + pemutaran azan penuh (Subuh/Reguler). */
    ADHAN("Azan penuh"),
}

/** Nilai default & batas konfigurasi audio peringatan sholat. */
object PrayerAlertDefaults {
    const val CHIME_ID = "notif_chime_040"
    const val ADHAN_SUBUH_ID = "adhan_subuh_afasy"
    const val ADHAN_REGULER_ID = "adhan_reguler_hamathani"
    const val CHIME_VOLUME = 70
    const val ADHAN_VOLUME = 90
    const val MIN_VOLUME = 0
    const val MAX_VOLUME = 100
}

enum class NotifiablePrayer(val label: String) {
    Imsak("Imsak"),
    Fajr("Subuh"),
    Dhuhr("Dzuhur"),
    Asr("Ashar"),
    Maghrib("Maghrib"),
    Isha("Isya"),
}

/** Konfigurasi notifikasi & audio peringatan sholat: mode per waktu + pengaturan audio global. */
data class PrayerNotificationSettings(
    val imsak: PrayerAlertMode = PrayerAlertMode.OFF,
    val fajr: PrayerAlertMode = PrayerAlertMode.CHIME,
    val dhuhr: PrayerAlertMode = PrayerAlertMode.CHIME,
    val asr: PrayerAlertMode = PrayerAlertMode.CHIME,
    val maghrib: PrayerAlertMode = PrayerAlertMode.CHIME,
    val isha: PrayerAlertMode = PrayerAlertMode.CHIME,
    val vibrateEnabled: Boolean = false,
    val chimeId: String = PrayerAlertDefaults.CHIME_ID,
    val adhanSubuhId: String = PrayerAlertDefaults.ADHAN_SUBUH_ID,
    val adhanRegulerId: String = PrayerAlertDefaults.ADHAN_REGULER_ID,
    val chimeVolume: Int = PrayerAlertDefaults.CHIME_VOLUME,
    val adhanVolume: Int = PrayerAlertDefaults.ADHAN_VOLUME,
) {
    fun modeFor(prayer: NotifiablePrayer): PrayerAlertMode = when (prayer) {
        NotifiablePrayer.Imsak -> imsak
        NotifiablePrayer.Fajr -> fajr
        NotifiablePrayer.Dhuhr -> dhuhr
        NotifiablePrayer.Asr -> asr
        NotifiablePrayer.Maghrib -> maghrib
        NotifiablePrayer.Isha -> isha
    }

    fun withMode(prayer: NotifiablePrayer, mode: PrayerAlertMode): PrayerNotificationSettings = when (prayer) {
        NotifiablePrayer.Imsak -> copy(imsak = mode)
        NotifiablePrayer.Fajr -> copy(fajr = mode)
        NotifiablePrayer.Dhuhr -> copy(dhuhr = mode)
        NotifiablePrayer.Asr -> copy(asr = mode)
        NotifiablePrayer.Maghrib -> copy(maghrib = mode)
        NotifiablePrayer.Isha -> copy(isha = mode)
    }

    /**
     * Mode efektif saat alarm berbunyi. Imsak dan pengingat pra-adzan dibatasi maksimal
     * [PrayerAlertMode.CHIME]: [PrayerAlertMode.ADHAN] diturunkan menjadi CHIME.
     */
    fun effectiveModeFor(prayer: NotifiablePrayer, preAdhan: Boolean = false): PrayerAlertMode {
        val mode = modeFor(prayer)
        return if (mode == PrayerAlertMode.ADHAN && (preAdhan || prayer == NotifiablePrayer.Imsak)) {
            PrayerAlertMode.CHIME
        } else {
            mode
        }
    }

    fun activeCount(): Int = NotifiablePrayer.entries.count { modeFor(it) != PrayerAlertMode.OFF }

    /** Clamp volume, validasi ID audio, dan batasi Imsak agar tidak memakai azan penuh. */
    fun sanitized(): PrayerNotificationSettings = copy(
        imsak = if (imsak == PrayerAlertMode.ADHAN) PrayerAlertMode.CHIME else imsak,
        chimeId = sanitizeAlertAudioId(chimeId, PrayerAlertDefaults.CHIME_ID),
        adhanSubuhId = sanitizeAlertAudioId(adhanSubuhId, PrayerAlertDefaults.ADHAN_SUBUH_ID),
        adhanRegulerId = sanitizeAlertAudioId(adhanRegulerId, PrayerAlertDefaults.ADHAN_REGULER_ID),
        chimeVolume = chimeVolume.coerceIn(PrayerAlertDefaults.MIN_VOLUME, PrayerAlertDefaults.MAX_VOLUME),
        adhanVolume = adhanVolume.coerceIn(PrayerAlertDefaults.MIN_VOLUME, PrayerAlertDefaults.MAX_VOLUME),
    )
}

private val ALERT_AUDIO_ID_REGEX = Regex("^[a-z0-9_]{1,64}$")

private fun sanitizeAlertAudioId(raw: String, default: String): String {
    val trimmed = raw.trim()
    return if (ALERT_AUDIO_ID_REGEX.matches(trimmed)) trimmed else default
}

/**
 * Parse nama mode dari DataStore/cadangan. Menerima nama baru ([PrayerAlertMode]) dan nama
 * lama (`Off`, `Silent`, `Vibrate`, `Sound`) untuk migrasi aman.
 */
fun parsePrayerAlertMode(raw: String?, default: PrayerAlertMode): PrayerAlertMode {
    val normalized = raw?.trim()?.lowercase() ?: return default
    return when (normalized) {
        "off" -> PrayerAlertMode.OFF
        "visual", "silent" -> PrayerAlertMode.VISUAL
        "vibrate" -> PrayerAlertMode.VISUAL
        "chime", "sound" -> PrayerAlertMode.CHIME
        "adhan" -> PrayerAlertMode.ADHAN
        else -> default
    }
}

/** True untuk nilai lama `Vibrate` yang perlu menyalakan `vibrateEnabled` saat migrasi. */
fun isLegacyVibrateAlertMode(raw: String?): Boolean =
    raw?.trim()?.equals("vibrate", ignoreCase = true) == true

/** Profil kustom lama memakai interval Dhuha dan acuan Subuh sebelum ihtiyati. */
fun PrayerCalculationSettings.forOlderProfile(id: String) = copy(
    dhuhaByAngle = id == "indonesia-20-18",
    imsakFromBase = id == "custom",
    falakTable = id == "falak-19.8-17.8",
)
