package id.far.diqot.feature.settings

import id.far.diqot.core.preferences.PrayerCalculationSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsDraftTest {
    @Test
    fun defaultSettingsRoundTripDraft() {
        val original = PrayerCalculationSettings()
        val result = original.toDraft().parse()
        assertNull(result.error)
        assertEquals(original, result.settings)
    }

    @Test
    fun commaDecimalInputIsAccepted() {
        val draft = PrayerCalculationSettings().toDraft().copy(
            fajrAngle = "19,5",
            ishaAngle = "17,5",
            maghribAngle = "0,9",
            asrShadowFactor = "1,25",
        )
        val result = draft.parse()
        assertNull(result.error)
        val parsed = result.settings
        assertNotNull(parsed)
        assertEquals(19.5, parsed!!.fajrAngle, 0.0)
        assertEquals(17.5, parsed.ishaAngle, 0.0)
        assertEquals(0.9, parsed.maghribAngle, 0.0)
        assertEquals(1.25, parsed.asrShadowFactor, 0.0)
    }

    @Test
    fun outOfRangeAnglesAndFactorsAreRejected() {
        val base = PrayerCalculationSettings().toDraft()
        assertError(base.copy(fajrAngle = "31").parse(), "Sudut Fajr harus 0,5–30°.")
        assertError(base.copy(fajrAngle = "0,4").parse(), "Sudut Fajr harus 0,5–30°.")
        assertError(base.copy(ishaAngle = "31").parse(), "Sudut Isya harus 0,5–30°.")
        assertError(base.copy(maghribAngle = "31").parse(), "Sudut Maghrib harus 0–30°.")
        assertError(base.copy(asrShadowFactor = "0,4").parse(), "Faktor Ashar harus 0,5–5.")
        assertError(base.copy(imsakMinutes = "61").parse(), "Imsak sebelum Subuh harus 0–60 menit.")
        assertError(base.copy(dhuhaMinutes = "-1").parse(), "Dhuha setelah Terbit harus 0–120 menit.")
    }

    @Test
    fun nonNumericInputsUseHelpfulMessages() {
        val base = PrayerCalculationSettings().toDraft()
        assertError(base.copy(fajrAngle = "abc").parse(), "Sudut Fajr tidak valid.")
        assertError(base.copy(imsakMinutes = "1,5").parse(), "Imsak sebelum Subuh harus berupa angka bulat.")
        assertError(base.copy(ihtiyatiAsr = "x").parse(), "Ihtiyati Ashar harus berupa angka bulat.")
    }

    @Test
    fun ihtiyatiValuesAreClampedToMinusThirtyThroughThirty() {
        val base = PrayerCalculationSettings().toDraft()
        assertError(base.copy(ihtiyatiFajr = "31").parse(), "Ihtiyati Subuh harus -30–30 menit.")
        assertError(base.copy(ihtiyatiIsha = "-31").parse(), "Ihtiyati Isya harus -30–30 menit.")
        val parsed = base.copy(ihtiyatiFajr = "-30", ihtiyatiIsha = "30").parse()
        assertNull(parsed.error)
        assertEquals(-30, parsed.settings!!.ihtiyati.fajr)
        assertEquals(30, parsed.settings.ihtiyati.isha)
    }

    @Test
    fun blankMethodIdFallsBackToCustom() {
        val result = PrayerCalculationSettings().toDraft().copy(methodId = "   ").parse()
        assertNull(result.error)
        assertEquals("custom", result.settings!!.methodId)
    }

    @Test
    fun formatNumberDropsTrailingZeroForWholeNumbers() {
        assertEquals("20", formatNumber(20.0))
        assertEquals("19.5", formatNumber(19.5))
        assertEquals("0", formatNumber(0.0))
    }

    private fun assertError(result: PrayerDraftParseResult, expected: String) {
        assertNull(result.settings)
        assertEquals(expected, result.error)
    }

    @Test
    fun falakSettingsKeepTheirSecondsAndAngles() {
        val original = PrayerCalculationSettings(
            methodId = "falak-19.8-17.8", sunriseAngle = 0.808, maghribAngle = 0.808,
            dhuhrExtraSeconds = 30, falakDip = true, falakTable = true, altitudeCorrection = false,
        )
        assertEquals(original, original.toDraft().parse().settings)
        val draft = original.toDraft().copy(dhuhaAngle = "4,75", dhuhrExtraSeconds = "15")
        assertEquals(4.75, draft.parse().settings!!.dhuhaAngle, 0.0)
        assertEquals(15, draft.parse().settings!!.dhuhrExtraSeconds)
    }
}
