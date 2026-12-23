package id.far.diqot.core.preferences

enum class PrayerTimeFormat(val label: String) {
    Clock24("24 jam"),
    Clock12("12 jam"),
}

enum class PrayerTimeStandard(val label: String, val description: String) {
    LocalCivil("Waktu Setempat", "WIB / WITA / WIT sesuai zona waktu perangkat."),
    Istiwak("Istiwak (WIS)", "Waktu matahari hakiki; zawal/solar noon = 12:00."),
    Ghurubiyah("Ghurubiyah", "Berbasis Maghrib; sunset dasar = 12:00."),
}

data class LocationSettings(
    val name: String = "Jakarta, Indonesia",
    val latitude: Double = -6.2088,
    val longitude: Double = 106.8456,
    val elevationM: Double = 8.0,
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

data class PrayerMethodPreset(
    val id: String,
    val label: String,
    val description: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val maghribAngle: Double = 0.833,
    val asrShadowFactor: Double = 1.0,
    val imsakMinutesBeforeFajr: Int = 10,
    val dhuhaMinutesAfterSunrise: Int = 15,
    val ihtiyati: PrayerIhtiyatiSettings = PrayerIhtiyatiSettings(),
    val altitudeCorrection: Boolean = true,
)

object PrayerMethodPresets {
    const val CUSTOM_ID = "custom"

    val indonesia20_18 = PrayerMethodPreset(
        id = "indonesia-20-18",
        label = "Indonesia 20°/18° (umum)",
        description = "Acuan umum Fajr 20°, Isya 18°, ihtiyati 2 menit. Bukan klaim metode resmi.",
        fajrAngle = 20.0,
        ishaAngle = 18.0,
    )
    val mwl18_17 = PrayerMethodPreset(
        id = "mwl-18-17",
        label = "MWL 18°/17°",
        description = "Muslim World League: Fajr 18°, Isya 17°.",
        fajrAngle = 18.0,
        ishaAngle = 17.0,
        ihtiyati = PrayerIhtiyatiSettings(imsak = 0, fajr = 0, sunrise = 0, dhuha = 0, dhuhr = 0, asr = 0, maghrib = 0, isha = 0),
    )
    val isna15_15 = PrayerMethodPreset(
        id = "isna-15-15",
        label = "ISNA 15°/15°",
        description = "ISNA: Fajr 15°, Isya 15°.",
        fajrAngle = 15.0,
        ishaAngle = 15.0,
        ihtiyati = PrayerIhtiyatiSettings(imsak = 0, fajr = 0, sunrise = 0, dhuha = 0, dhuhr = 0, asr = 0, maghrib = 0, isha = 0),
    )
    val egypt19_5_17_5 = PrayerMethodPreset(
        id = "egypt-19.5-17.5",
        label = "Mesir 19,5°/17,5°",
        description = "Egyptian General Authority: Fajr 19,5°, Isya 17,5°.",
        fajrAngle = 19.5,
        ishaAngle = 17.5,
        ihtiyati = PrayerIhtiyatiSettings(imsak = 0, fajr = 0, sunrise = 0, dhuha = 0, dhuhr = 0, asr = 0, maghrib = 0, isha = 0),
    )
    val karachi18_18 = PrayerMethodPreset(
        id = "karachi-18-18",
        label = "Karachi 18°/18°",
        description = "University of Islamic Sciences Karachi: Fajr 18°, Isya 18°.",
        fajrAngle = 18.0,
        ishaAngle = 18.0,
        ihtiyati = PrayerIhtiyatiSettings(imsak = 0, fajr = 0, sunrise = 0, dhuha = 0, dhuhr = 0, asr = 0, maghrib = 0, isha = 0),
    )

    val all: List<PrayerMethodPreset> = listOf(
        indonesia20_18,
        mwl18_17,
        isna15_15,
        egypt19_5_17_5,
        karachi18_18,
    )

    fun find(id: String): PrayerMethodPreset? = all.firstOrNull { it.id == id }
}

fun PrayerCalculationSettings.applyingPreset(preset: PrayerMethodPreset): PrayerCalculationSettings {
    return copy(
        methodId = preset.id,
        fajrAngle = preset.fajrAngle,
        ishaAngle = preset.ishaAngle,
        maghribAngle = preset.maghribAngle,
        asrShadowFactor = preset.asrShadowFactor,
        imsakMinutesBeforeFajr = preset.imsakMinutesBeforeFajr,
        dhuhaMinutesAfterSunrise = preset.dhuhaMinutesAfterSunrise,
        ihtiyati = preset.ihtiyati,
        altitudeCorrection = preset.altitudeCorrection,
    )
}
