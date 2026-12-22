package id.farfajr.core.nativebridge

import uniffi.far_fajr_core.FarFajrException
import uniffi.far_fajr_core.GeoPoint
import uniffi.far_fajr_core.PrayerIhtiyati
import uniffi.far_fajr_core.PrayerKey
import uniffi.far_fajr_core.PrayerParams
import uniffi.far_fajr_core.TimeStandard as UniTimeStandard
import uniffi.far_fajr_core.computePrayerScheduleWithStandard
import uniffi.far_fajr_core.defaultPrayerParams
import uniffi.far_fajr_core.uniffiEnsureInitialized

/** Lokasi input untuk perhitungan core. */
data class PrayerLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val elevationM: Double,
    val timezone: String,
)

enum class PrayerSlotKey(val label: String) {
    Imsak("Imsak"),
    Fajr("Subuh"),
    Sunrise("Terbit"),
    Dhuha("Dhuha"),
    Dhuhr("Dzuhur"),
    Asr("Ashar"),
    Maghrib("Maghrib"),
    Isha("Isya"),
}

data class PrayerIhtiyatiConfig(
    val imsak: Int = 0,
    val fajr: Int = 2,
    val sunrise: Int = 0,
    val dhuha: Int = 0,
    val dhuhr: Int = 2,
    val asr: Int = 2,
    val maghrib: Int = 2,
    val isha: Int = 2,
)

data class PrayerCalculationConfig(
    val methodId: String = "indonesia-20-18",
    val fajrAngle: Double = 20.0,
    val ishaAngle: Double = 18.0,
    val maghribAngle: Double = 0.833,
    val asrShadowFactor: Double = 1.0,
    val imsakMinutesBeforeFajr: Int = 10,
    val dhuhaMinutesAfterSunrise: Int = 15,
    val ihtiyati: PrayerIhtiyatiConfig = PrayerIhtiyatiConfig(),
    val altitudeCorrection: Boolean = true,
)

enum class PrayerTimeStandard(val label: String) {
    LocalCivil("Waktu Setempat"),
    Istiwak("Istiwak (WIS)"),
    Ghurubiyah("Ghurubiyah"),
}

data class PrayerSlot(
    val key: PrayerSlotKey,
    val label: String,
    val localHhmm: String,
    val localHhmmss: String,
    val displayHhmm: String,
    val displayHhmmss: String,
    val epochSeconds: Long,
)

data class PrayerDay(
    val dateLocal: String,
    val slots: List<PrayerSlot>,
    val methodSummary: String,
    val timeStandard: PrayerTimeStandard,
    val displayOffsetSeconds: Long,
)

open class NativeBridgeException(message: String) : Exception(message)
class InvalidPrayerInputException(message: String) : NativeBridgeException(message)
class UnsupportedPrayerCalculationException(message: String) : NativeBridgeException(message)

/**
 * Wrapper tipis di atas generated UniFFI bindings.
 * Fitur/UI tidak boleh mengimpor package `uniffi.*` secara langsung.
 */
object PrayerNativeBridge {
    @Volatile
    private var initialized = false

    @Synchronized
    private fun ensureInitialized() {
        if (!initialized) {
            uniffiEnsureInitialized()
            initialized = true
        }
    }

    /** Parameter default dari Rust, dipetakan ke tipe wrapper (tidak membocorkan tipe UniFFI). */
    fun defaultParams(): PrayerCalculationConfig {
        ensureInitialized()
        val params = defaultPrayerParams()
        return PrayerCalculationConfig(
            methodId = params.methodId,
            fajrAngle = params.fajrAngle,
            ishaAngle = params.ishaAngle,
            maghribAngle = params.maghribAngle,
            asrShadowFactor = params.asrShadowFactor,
            imsakMinutesBeforeFajr = params.imsakMinutesBeforeFajr,
            dhuhaMinutesAfterSunrise = params.dhuhaMinutesAfterSunrise,
            ihtiyati = PrayerIhtiyatiConfig(
                imsak = params.ihtiyati.imsak,
                fajr = params.ihtiyati.fajr,
                sunrise = params.ihtiyati.sunrise,
                dhuha = params.ihtiyati.dhuha,
                dhuhr = params.ihtiyati.dhuhr,
                asr = params.ihtiyati.asr,
                maghrib = params.ihtiyati.maghrib,
                isha = params.ihtiyati.isha,
            ),
            altitudeCorrection = params.altitudeCorrection,
        )
    }

    fun computeDay(
        location: PrayerLocation,
        dateLocal: String,
        config: PrayerCalculationConfig? = null,
        standard: PrayerTimeStandard = PrayerTimeStandard.LocalCivil,
    ): Result<PrayerDay> {
        return try {
            ensureInitialized()
            val params = config?.toUniFfiParams() ?: defaultPrayerParams()
            val schedule = computePrayerScheduleWithStandard(
                location = GeoPoint(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    elevationM = location.elevationM,
                    timezone = location.timezone,
                ),
                dateLocal = dateLocal,
                params = params,
                standard = standard.toUniFfiStandard(),
            )
            Result.success(schedule.toPrayerDay())
        } catch (e: FarFajrException) {
            Result.failure(e.toBridgeException())
        } catch (t: Throwable) {
            Result.failure(
                NativeBridgeException(
                    t.message?.takeIf { it.isNotBlank() }
                        ?: "Gagal memuat atau memanggil far-fajr native core."
                )
            )
        }
    }
}

private fun PrayerCalculationConfig.toUniFfiParams(): PrayerParams {
    return PrayerParams(
        methodId = methodId,
        fajrAngle = fajrAngle,
        ishaAngle = ishaAngle,
        maghribAngle = maghribAngle,
        asrShadowFactor = asrShadowFactor,
        imsakMinutesBeforeFajr = imsakMinutesBeforeFajr,
        dhuhaMinutesAfterSunrise = dhuhaMinutesAfterSunrise,
        ihtiyati = PrayerIhtiyati(
            imsak = ihtiyati.imsak,
            fajr = ihtiyati.fajr,
            sunrise = ihtiyati.sunrise,
            dhuha = ihtiyati.dhuha,
            dhuhr = ihtiyati.dhuhr,
            asr = ihtiyati.asr,
            maghrib = ihtiyati.maghrib,
            isha = ihtiyati.isha,
        ),
        altitudeCorrection = altitudeCorrection,
    )
}

private fun PrayerTimeStandard.toUniFfiStandard(): UniTimeStandard = when (this) {
    PrayerTimeStandard.LocalCivil -> UniTimeStandard.LOCAL_CIVIL
    PrayerTimeStandard.Istiwak -> UniTimeStandard.ISTIWAK
    PrayerTimeStandard.Ghurubiyah -> UniTimeStandard.GHURUBIYAH
}

private fun UniTimeStandard.toBridgeStandard(): PrayerTimeStandard = when (this) {
    UniTimeStandard.LOCAL_CIVIL -> PrayerTimeStandard.LocalCivil
    UniTimeStandard.ISTIWAK -> PrayerTimeStandard.Istiwak
    UniTimeStandard.GHURUBIYAH -> PrayerTimeStandard.Ghurubiyah
}

private fun uniffi.far_fajr_core.PrayerSchedule.toPrayerDay(): PrayerDay {
    return PrayerDay(
        dateLocal = dateLocal,
        slots = times.map { time ->
            val slotKey = time.key.toSlotKey()
            PrayerSlot(
                key = slotKey,
                label = slotKey.label,
                localHhmm = time.localHhmm,
                localHhmmss = time.localHhmmss,
                displayHhmm = time.displayHhmm,
                displayHhmmss = time.displayHhmmss,
                epochSeconds = time.epochSeconds,
            )
        },
        methodSummary = methodSummary,
        timeStandard = timeStandard.toBridgeStandard(),
        displayOffsetSeconds = displayOffsetSeconds,
    )
}

private fun PrayerKey.toSlotKey(): PrayerSlotKey = when (this) {
    PrayerKey.IMSAK -> PrayerSlotKey.Imsak
    PrayerKey.FAJR -> PrayerSlotKey.Fajr
    PrayerKey.SUNRISE -> PrayerSlotKey.Sunrise
    PrayerKey.DHUHA -> PrayerSlotKey.Dhuha
    PrayerKey.DHUHR -> PrayerSlotKey.Dhuhr
    PrayerKey.ASR -> PrayerSlotKey.Asr
    PrayerKey.MAGHRIB -> PrayerSlotKey.Maghrib
    PrayerKey.ISHA -> PrayerSlotKey.Isha
}

private fun FarFajrException.toBridgeException(): NativeBridgeException {
    val readable = when (this) {
        is FarFajrException.InvalidInput -> reason
        is FarFajrException.Unsupported -> reason
        is FarFajrException.InvalidContent -> reason
    }.ifBlank { "Terjadi kesalahan pada core." }
    return when (this) {
        is FarFajrException.InvalidInput -> InvalidPrayerInputException(readable)
        is FarFajrException.Unsupported -> UnsupportedPrayerCalculationException(readable)
        is FarFajrException.InvalidContent -> NativeBridgeException(readable)
    }
}
