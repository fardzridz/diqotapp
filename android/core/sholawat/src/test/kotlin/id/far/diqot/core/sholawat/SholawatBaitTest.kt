package id.far.diqot.core.sholawat

import id.far.diqot.core.nativebridge.SholawatBait
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SholawatBaitTest {
    @Test
    fun pairedBaitMapsToShadrAndAjuz() {
        val lines = SholawatBait(
            number = 1,
            shadr = "  مَوْلَايَ صَلِّ وَسَلِّمْ دَائِمًا أَبَدًا  ",
            ajuz = "  عَلَى حَبِيبِكَ خَيْرِ الْخَلْقِ كُلِّهِمِ  ",
        ).toBaitLines()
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
    fun proseOrSingleLineBaitReturnsEmptyList() {
        val prose = SholawatBait(number = 1, shadr = "إِنَّ اللَّهَ وَمَلَائِكَتَهُ يُصَلُّونَ عَلَى النَّبِيِّ")
        assertTrue(prose.toBaitLines().isEmpty())
        assertTrue(SholawatBait(number = 1, shadr = "   ").toBaitLines().isEmpty())
        assertTrue(SholawatBait(number = 1, shadr = "", ajuz = "kiri saja").toBaitLines().isEmpty())
        assertFalse(SholawatBaitLine("shadr").isPaired)
    }
}
