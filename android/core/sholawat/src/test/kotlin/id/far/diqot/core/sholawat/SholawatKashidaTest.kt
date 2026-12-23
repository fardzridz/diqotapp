package id.far.diqot.core.sholawat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SholawatKashidaTest {
    @Test
    fun dualJoiningLettersGetSlotsAfterEachCluster() {
        assertEquals(listOf(1, 2), kashidaSlotOffsets("بسم"))
    }

    @Test
    fun rightJoiningLettersAreNotStretchedToNextLetter() {
        // ك-ت (boleh), ت-ا (boleh), ا-ب (tidak, alif tidak menyambung ke kiri)
        assertEquals(listOf(1, 2), kashidaSlotOffsets("كتاب"))
        // س-ل (boleh), ل-ا dilewati (ligatur lam-alif), ا-م dilewati
        assertEquals(listOf(1), kashidaSlotOffsets("سلام"))
        // ش-ي (boleh), ي-ء dilewati (hamza tidak menerima sambungan)
        assertEquals(listOf(1), kashidaSlotOffsets("شيء"))
    }

    @Test
    fun slotsArePlacedAfterDiacriticsCluster() {
        val text = "صَلِّ"
        // ص + َ (index 0..1), ل + ِّ (index 2..4)
        assertEquals(listOf(2), kashidaSlotOffsets(text))
    }

    @Test
    fun lafazAllahIsNeverStretched() {
        assertTrue(kashidaSlotOffsets("الله").isEmpty())
        assertTrue(kashidaSlotOffsets("بِاللَّهِ").isEmpty())
        assertTrue(kashidaSlotOffsets("اللَّهُمَّ").isEmpty())
        // Kata lain di sebelahnya tetap boleh (ص-ل dan ل-ى).
        assertEquals(listOf(1, 2), kashidaSlotOffsets("صلى الله"))
    }

    @Test
    fun applyKashidaInsertsRequestedCountsAndKeepsOriginal() {
        val text = "بسم"
        val slots = kashidaSlotOffsets(text)
        assertEquals("بـسم", applyKashida(text, slots, intArrayOf(1, 0)))
        assertEquals("بــسـم", applyKashida(text, slots, intArrayOf(2, 1)))
        assertEquals(text, applyKashida(text, slots, intArrayOf(0, 0)))
        val vocalized = "صَلِّي"
        val vocalizedSlots = kashidaSlotOffsets(vocalized)
        assertEquals(listOf(2, 5), vocalizedSlots)
        assertEquals("صَـلِّي", applyKashida(vocalized, vocalizedSlots, intArrayOf(1, 0)))
        assertEquals("صَـلِّـي", applyKashida(vocalized, vocalizedSlots, intArrayOf(1, 1)))
    }

    @Test
    fun nonArabicAndBlankTextHaveNoSlots() {
        assertTrue(kashidaSlotOffsets("").isEmpty())
        assertTrue(kashidaSlotOffsets("   ").isEmpty())
        assertTrue(kashidaSlotOffsets("Subhanallah 123").isEmpty())
    }
}
