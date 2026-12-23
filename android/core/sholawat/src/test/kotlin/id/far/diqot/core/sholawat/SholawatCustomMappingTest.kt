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
        val bait = detail.sections.single().bait.single()
        assertEquals(1, bait.number)
        assertEquals(custom.primaryText, bait.shadr)
        assertEquals("", bait.ajuz)
        assertEquals(custom.latin, bait.latin)
        assertEquals(custom.translation, bait.translation)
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
            val bait = detail.sections.single().bait.single()
            assertEquals("", bait.shadr)
            assertEquals("", bait.ajuz)
            assertEquals("Teks lirik utama", bait.latin)
            assertEquals("Arti singkat", bait.translation)
            assertTrue(detail.isCustomReading)
        }
    }

    @Test
    fun customIdPrefixIsDetected() {
        assertTrue(isCustomReadingId("custom-1700000000000-1234"))
        assertFalse(isCustomReadingId("sholawat-ibrahimiyah"))
    }
}
