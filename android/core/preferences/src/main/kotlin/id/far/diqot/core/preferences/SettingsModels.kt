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

enum class PrayerNotificationMode(val label: String) {
    Off("Mati"),
    Silent("Senyap"),
    Vibrate("Getar"),
    Sound("Suara");

    fun next(): PrayerNotificationMode = entries[(ordinal + 1) % entries.size]
}

enum class NotifiablePrayer(val label: String) {
    Imsak("Imsak"),
    Fajr("Subuh"),
    Dhuhr("Dzuhur"),
    Asr("Ashar"),
    Maghrib("Maghrib"),
    Isha("Isya"),
}

data class PrayerNotificationSettings(
    val imsak: PrayerNotificationMode = PrayerNotificationMode.Off,
    val fajr: PrayerNotificationMode = PrayerNotificationMode.Sound,
    val dhuhr: PrayerNotificationMode = PrayerNotificationMode.Sound,
    val asr: PrayerNotificationMode = PrayerNotificationMode.Sound,
    val maghrib: PrayerNotificationMode = PrayerNotificationMode.Sound,
    val isha: PrayerNotificationMode = PrayerNotificationMode.Sound,
) {
    fun modeFor(prayer: NotifiablePrayer): PrayerNotificationMode = when (prayer) {
        NotifiablePrayer.Imsak -> imsak
        NotifiablePrayer.Fajr -> fajr
        NotifiablePrayer.Dhuhr -> dhuhr
        NotifiablePrayer.Asr -> asr
        NotifiablePrayer.Maghrib -> maghrib
        NotifiablePrayer.Isha -> isha
    }

    fun withMode(prayer: NotifiablePrayer, mode: PrayerNotificationMode): PrayerNotificationSettings = when (prayer) {
        NotifiablePrayer.Imsak -> copy(imsak = mode)
        NotifiablePrayer.Fajr -> copy(fajr = mode)
        NotifiablePrayer.Dhuhr -> copy(dhuhr = mode)
        NotifiablePrayer.Asr -> copy(asr = mode)
        NotifiablePrayer.Maghrib -> copy(maghrib = mode)
        NotifiablePrayer.Isha -> copy(isha = mode)
    }

    fun activeCount(): Int = NotifiablePrayer.entries.count { modeFor(it) != PrayerNotificationMode.Off }
}

/** Profil kustom lama memakai interval Dhuha dan acuan Subuh sebelum ihtiyati. */
fun PrayerCalculationSettings.forOlderProfile(id: String) = copy(
    dhuhaByAngle = id == "indonesia-20-18",
    imsakFromBase = id == "custom",
    falakTable = id == "falak-19.8-17.8",
)
