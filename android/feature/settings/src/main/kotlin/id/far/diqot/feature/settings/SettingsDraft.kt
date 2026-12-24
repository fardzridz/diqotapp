package id.far.diqot.feature.settings

import id.far.diqot.core.preferences.PrayerCalculationSettings
import id.far.diqot.core.preferences.PrayerIhtiyatiSettings
import id.far.diqot.core.preferences.PrayerTimeFormat
import id.far.diqot.core.preferences.PrayerTimeStandard

internal data class PrayerDraft(
    val methodId: String,
    val sunriseAngle: String,
    val dhuhaAngle: String,
    val dhuhrExtraSeconds: String,
    val falakDip: Boolean,
    val falakTable: Boolean,
    val imsakFromBase: Boolean,
    val dhuhaByAngle: Boolean,
    val fajrAngle: String,
    val ishaAngle: String,
    val maghribAngle: String,
    val asrShadowFactor: String,
    val imsakMinutes: String,
    val dhuhaMinutes: String,
    val ihtiyatiImsak: String,
    val ihtiyatiFajr: String,
    val ihtiyatiSunrise: String,
    val ihtiyatiDhuha: String,
    val ihtiyatiDhuhr: String,
    val ihtiyatiAsr: String,
    val ihtiyatiMaghrib: String,
    val ihtiyatiIsha: String,
    val altitudeCorrection: Boolean,
    val timeFormat: PrayerTimeFormat,
    val timeStandard: PrayerTimeStandard,
)

internal data class PrayerDraftParseResult(
    val settings: PrayerCalculationSettings?,
    val error: String?,
)

internal fun PrayerCalculationSettings.toDraft(): PrayerDraft = PrayerDraft(
    methodId = methodId,
    sunriseAngle = formatNumber(sunriseAngle),
    dhuhaAngle = formatNumber(dhuhaAngle),
    dhuhrExtraSeconds = dhuhrExtraSeconds.toString(),
    falakDip = falakDip,
    falakTable = falakTable,
    imsakFromBase = imsakFromBase,
    dhuhaByAngle = dhuhaByAngle,
    fajrAngle = formatNumber(fajrAngle),
    ishaAngle = formatNumber(ishaAngle),
    maghribAngle = formatNumber(maghribAngle),
    asrShadowFactor = formatNumber(asrShadowFactor),
    imsakMinutes = imsakMinutesBeforeFajr.toString(),
    dhuhaMinutes = dhuhaMinutesAfterSunrise.toString(),
    ihtiyatiImsak = ihtiyati.imsak.toString(),
    ihtiyatiFajr = ihtiyati.fajr.toString(),
    ihtiyatiSunrise = ihtiyati.sunrise.toString(),
    ihtiyatiDhuha = ihtiyati.dhuha.toString(),
    ihtiyatiDhuhr = ihtiyati.dhuhr.toString(),
    ihtiyatiAsr = ihtiyati.asr.toString(),
    ihtiyatiMaghrib = ihtiyati.maghrib.toString(),
    ihtiyatiIsha = ihtiyati.isha.toString(),
    altitudeCorrection = altitudeCorrection,
    timeFormat = timeFormat,
    timeStandard = timeStandard,
)

internal fun PrayerDraft.parse(): PrayerDraftParseResult {
    val sunrise = sunriseAngle.parseFlexibleDouble()
        ?: return PrayerDraftParseResult(null, "Sudut terbit tidak valid.")
    val dhuhaDegrees = dhuhaAngle.parseFlexibleDouble()
        ?: return PrayerDraftParseResult(null, "Sudut Dhuha tidak valid.")
    val extraSeconds = dhuhrExtraSeconds.toIntOrNull()
        ?: return PrayerDraftParseResult(null, "Koreksi detik Dzuhur harus berupa bilangan bulat.")
    val fajr = fajrAngle.parseFlexibleDouble()
        ?: return PrayerDraftParseResult(null, "Sudut Fajr tidak valid.")
    val isha = ishaAngle.parseFlexibleDouble()
        ?: return PrayerDraftParseResult(null, "Sudut Isya tidak valid.")
    val maghrib = maghribAngle.parseFlexibleDouble()
        ?: return PrayerDraftParseResult(null, "Sudut Maghrib tidak valid.")
    val asr = asrShadowFactor.parseFlexibleDouble()
        ?: return PrayerDraftParseResult(null, "Faktor Ashar tidak valid.")
    val imsak = imsakMinutes.toIntOrNull()
        ?: return PrayerDraftParseResult(null, "Imsak sebelum Subuh harus berupa angka bulat.")
    val dhuha = dhuhaMinutes.toIntOrNull()
        ?: return PrayerDraftParseResult(null, "Dhuha setelah Terbit harus berupa angka bulat.")

    if (fajr !in 0.5..30.0) return PrayerDraftParseResult(null, "Sudut Fajr harus 0,5–30°.")
    if (isha !in 0.5..30.0) return PrayerDraftParseResult(null, "Sudut Isya harus 0,5–30°.")
    if (maghrib !in 0.0..30.0) return PrayerDraftParseResult(null, "Sudut Maghrib harus 0–30°.")
    if (asr !in 0.5..5.0) return PrayerDraftParseResult(null, "Faktor Ashar harus 0,5–5.")
    if (imsak !in 0..60) return PrayerDraftParseResult(null, "Imsak sebelum Subuh harus 0–60 menit.")
    if (dhuha !in 0..120) return PrayerDraftParseResult(null, "Dhuha setelah Terbit harus 0–120 menit.")

    val ihtiyatiFields = listOf(
        "Ihtiyati Imsak" to ihtiyatiImsak,
        "Ihtiyati Subuh" to ihtiyatiFajr,
        "Ihtiyati Terbit" to ihtiyatiSunrise,
        "Ihtiyati Dhuha" to ihtiyatiDhuha,
        "Ihtiyati Dzuhur" to ihtiyatiDhuhr,
        "Ihtiyati Ashar" to ihtiyatiAsr,
        "Ihtiyati Maghrib" to ihtiyatiMaghrib,
        "Ihtiyati Isya" to ihtiyatiIsha,
    )
    val ihtiyatiValues = mutableListOf<Int>()
    for ((label, raw) in ihtiyatiFields) {
        val value = raw.toIntOrNull()
            ?: return PrayerDraftParseResult(null, "$label harus berupa angka bulat.")
        if (value !in -30..30) {
            return PrayerDraftParseResult(null, "$label harus -30–30 menit.")
        }
        ihtiyatiValues += value
    }

    return PrayerDraftParseResult(
        settings = PrayerCalculationSettings(
            methodId = methodId.ifBlank { "custom" },
            sunriseAngle = sunrise,
            dhuhaAngle = dhuhaDegrees,
            dhuhaByAngle = dhuhaByAngle,
            dhuhrExtraSeconds = extraSeconds,
            falakDip = falakDip,
            falakTable = falakTable,
            imsakFromBase = imsakFromBase,
            fajrAngle = fajr,
            ishaAngle = isha,
            maghribAngle = maghrib,
            asrShadowFactor = asr,
            imsakMinutesBeforeFajr = imsak,
            dhuhaMinutesAfterSunrise = dhuha,
            ihtiyati = PrayerIhtiyatiSettings(
                imsak = ihtiyatiValues[0],
                fajr = ihtiyatiValues[1],
                sunrise = ihtiyatiValues[2],
                dhuha = ihtiyatiValues[3],
                dhuhr = ihtiyatiValues[4],
                asr = ihtiyatiValues[5],
                maghrib = ihtiyatiValues[6],
                isha = ihtiyatiValues[7],
            ),
            altitudeCorrection = altitudeCorrection,
            timeFormat = timeFormat,
            timeStandard = timeStandard,
        ),
        error = null,
    )
}

internal fun formatNumber(value: Double): String {
    return if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
}

private fun String.parseFlexibleDouble(): Double? {
    return trim().replace(',', '.').toDoubleOrNull()
}
