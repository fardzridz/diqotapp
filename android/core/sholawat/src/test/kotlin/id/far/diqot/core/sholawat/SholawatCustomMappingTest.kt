package id.far.diqot.core.sholawat

import id.far.diqot.core.nativebridge.SholawatJenis
import id.far.diqot.core.nativebridge.SholawatVerification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SholawatCustomMappingTest {
    @Test
    fun arabCustomReadingMapsPrimaryTextToArabicBlock() {
        val custom = SholawatCustomReading(
            id = "custom-1",
            title = "Sholawat Kustom",
            jenis = SholawatJenis.Arab,
            primaryText = "اَللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ",
            latin = "Allahumma shalli 'ala Muhammad",
            translation = "Ya Allah, berilah sholawat kepada Nabi Muhammad.",
        )
        val detail = custom.toReaderDetail()
        assertTrue(detail.isCustomReading)
        assertEquals(SholawatJenis.Arab, detail.jenis)
        assertEquals(SholawatVerification.Draft, detail.verification)
        assertEquals("Konten pribadi", detail.author)
        assertEquals(1, detail.sectionCount)
        val passage = detail.sections.single().passages.single()
        assertEquals(custom.primaryText, passage.arabic)
        assertEquals(custom.latin, passage.latin)
        assertEquals(custom.translation, passage.translation)
    }

    @Test
    fun lokalAndSulukCustomReadingsMapPrimaryTextToLatinBlock() {
        for (jenis in listOf(SholawatJenis.Lokal, SholawatJenis.Suluk)) {
            val custom = SholawatCustomReading(
                id = "custom-$jenis",
                title = "Lirik $jenis",
                jenis = jenis,
                primaryText = "Teks lirik utama",
                translation = "Arti singkat",
            )
            val detail = custom.toReaderDetail()
            val passage = detail.sections.single().passages.single()
            assertEquals("", passage.arabic)
            assertEquals("Teks lirik utama", passage.latin)
            assertEquals("Arti singkat", passage.translation)
            assertTrue(detail.isCustomReading)
        }
    }

    @Test
    fun customIdPrefixIsDetected() {
        assertTrue(isCustomReadingId("custom-1700000000000-1234"))
        assertFalse(isCustomReadingId("sholawat-ibrahimiyah"))
    }
}
