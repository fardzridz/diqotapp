package id.far.diqot.core.tasbih

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TasbihCodecTest {
    @Test
    fun stateRoundTripsThroughJson() {
        val state = TasbihState(
            dzikir = "Alhamdulillah",
            count = 12,
            target = 99,
            history = listOf(
                TasbihSession("s2", "Allahu Akbar", 33, 33, 2_000L),
                TasbihSession("s1", "Subhanallah", 100, 100, 1_000L),
            ),
        )
        assertEquals(state, TasbihCodec.decodeState(TasbihCodec.encodeState(state)))
    }

    @Test
    fun blankAndBrokenJsonFallsBackToDefaultState() {
        assertEquals(TasbihState(), TasbihCodec.decodeState(null))
        assertEquals(TasbihState(), TasbihCodec.decodeState("  "))
        assertEquals(TasbihState(), TasbihCodec.decodeState("{bukan json"))
    }

    @Test
    fun decodeSanitizesOutOfRangeValuesAndHistory() {
        val raw = """
            {
              "dzikir": "  La   ilaha illallah  ",
              "count": -7,
              "target": 5000,
              "history": [
                {"id": "a", "dzikir": "Subhanallah", "count": 33, "target": 33, "completedAtEpochMs": 100},
                {"id": "a", "dzikir": "Duplikat", "count": 1, "target": 33, "completedAtEpochMs": 200},
                {"id": "", "dzikir": "Tanpa id", "count": 5, "target": 33, "completedAtEpochMs": 300},
                {"id": "b", "dzikir": " ", "count": 0, "target": 0, "completedAtEpochMs": 400},
                {"id": "c", "dzikir": "   ", "count": 100000, "target": 99, "completedAtEpochMs": 50}
              ]
            }
        """.trimIndent()
        val decoded = TasbihCodec.decodeState(raw)
        assertEquals("La ilaha illallah", decoded.dzikir)
        assertEquals(0, decoded.count)
        assertEquals(TasbihDefaults.MAX_TARGET, decoded.target)
        assertEquals(listOf("a", "c"), decoded.history.map { it.id })
        assertEquals(TasbihDefaults.DZIKIR, decoded.history.first { it.id == "c" }.dzikir)
        assertEquals(TasbihDefaults.MAX_COUNT, decoded.history.first { it.id == "c" }.count)
        assertTrue(decoded.history.first().completedAtEpochMs >= decoded.history.last().completedAtEpochMs)
    }

    @Test
    fun encodeAppliesSanitization() {
        val encoded = TasbihCodec.encodeState(
            TasbihState(
                dzikir = "  ",
                count = 999_999,
                target = -4,
                history = List(60) { index ->
                    TasbihSession("s$index", "Subhanallah", index + 1, 33, index.toLong())
                },
            ),
        )
        val decoded = TasbihCodec.decodeState(encoded)
        assertEquals(TasbihDefaults.DZIKIR, decoded.dzikir)
        assertEquals(TasbihDefaults.MAX_COUNT, decoded.count)
        assertEquals(TasbihDefaults.MIN_TARGET, decoded.target)
        assertEquals(TasbihDefaults.MAX_HISTORY, decoded.history.size)
    }

    @Test
    fun generatedSessionIdHasPrefix() {
        val id = newTasbihSessionId(epochMs = 1234L, suffix = 5678)
        assertEquals("tasbih-1234-5678", id)
        assertTrue(newTasbihSessionId().startsWith("tasbih-"))
    }
}
