package id.far.diqot.core.sholawat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SholawatBaitTest {
    @Test
    fun splitsOrnamentSeparatorIntoShadrAndAjuz() {
        val lines = splitArabicHemistichs(
            "  مَوْلَايَ صَلِّ وَسَلِّمْ دَائِمًا أَبَدًا ۞ عَلَى حَبِيبِكَ خَيْرِ الْخَلْقِ كُلِّهِمِ  ",
        )
        assertEquals(
            listOf(
                SholawatBaitLine(
                    shadr = "مَوْلَايَ صَلِّ وَسَلِّمْ دَائِمًا أَبَدًا",
                    ajuz = "عَلَى حَبِيبِكَ خَيْرِ الْخَلْقِ كُلِّهِمِ",
                ),
            ),
            lines,
        )
        assertTrue(lines.single().isPaired)
    }

    @Test
    fun supportsStarAndPipeSeparators() {
        assertEquals(
            listOf(SholawatBaitLine("شطر أول", "شطر ثاني")),
            splitArabicHemistichs("شطر أول * شطر ثاني"),
        )
        assertEquals(
            listOf(SholawatBaitLine("kanan", "kiri")),
            splitArabicHemistichs("kanan | kiri"),
        )
    }

    @Test
    fun splitsMultipleLinesAndKeepsSingleLines() {
        val raw = """
            baris pembuka
            شطر أول ۞ شطر ثاني
            شطر ثالث * شطر رابع
        """.trimIndent()
        val lines = splitArabicHemistichs(raw)
        assertEquals(3, lines.size)
        assertEquals(SholawatBaitLine("baris pembuka", ""), lines[0])
        assertFalse(lines[0].isPaired)
        assertEquals(SholawatBaitLine("شطر أول", "شطر ثاني"), lines[1])
        assertEquals(SholawatBaitLine("شطر ثالث", "شطر رابع"), lines[2])
    }

    @Test
    fun proseWithoutSeparatorReturnsEmptyList() {
        assertTrue(splitArabicHemistichs("إِنَّ اللَّهَ وَمَلَائِكَتَهُ يُصَلُّونَ عَلَى النَّبِيِّ").isEmpty())
        assertTrue(splitArabicHemistichs("   ").isEmpty())
        assertTrue(splitArabicHemistichs("").isEmpty())
    }

    @Test
    fun separatorWithoutBothHemistichsIsNotBait() {
        assertTrue(splitArabicHemistichs("۞ hanya satu sisi").isEmpty())
        assertTrue(splitArabicHemistichs("hanya satu sisi ۞").isEmpty())
        assertTrue(splitArabicHemistichs("۞ ۞").isEmpty())
    }
}
