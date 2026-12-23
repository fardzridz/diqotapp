package id.far.diqot.core.tasbih

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

class TasbihLogicTest {
    @Test
    fun normalizeDzikirTrimsWhitespaceAndFallsBack() {
        assertEquals("Subhanallah", normalizeTasbihDzikir("  Subhanallah  "))
        assertEquals("La ilaha illallah", normalizeTasbihDzikir("La   ilaha\tillallah"))
        assertEquals(TasbihDefaults.DZIKIR, normalizeTasbihDzikir("   "))
        assertEquals("x".repeat(TasbihDefaults.MAX_DZIKIR_LENGTH), normalizeTasbihDzikir("x".repeat(80)))
    }

    @Test
    fun incrementAndDecrementRespectBounds() {
        val start = TasbihState(count = 0)
        assertEquals(1, start.incremented().count)
        assertEquals(0, start.decremented().count)

        val max = TasbihState(count = TasbihDefaults.MAX_COUNT)
        assertEquals(TasbihDefaults.MAX_COUNT, max.incremented().count)
    }

    @Test
    fun targetReachedAndRoundProgressCycleAtMultiples() {
        assertFalse(isTasbihTargetReached(0, 33))
        assertFalse(isTasbihTargetReached(32, 33))
        assertTrue(isTasbihTargetReached(33, 33))
        assertTrue(isTasbihTargetReached(66, 33))
        assertFalse(isTasbihTargetReached(34, 33))

        assertEquals(0f, tasbihRoundProgress(0, 33), 0.0001f)
        assertEquals(1f / 33f, tasbihRoundProgress(1, 33), 0.0001f)
        assertEquals(1f, tasbihRoundProgress(33, 33), 0.0001f)
        assertEquals(1f / 33f, tasbihRoundProgress(34, 33), 0.0001f)
        assertEquals(2, completedTasbihRounds(66, 33))
    }

    @Test
    fun counterCaptionReflectsState() {
        assertEquals("Target 33", tasbihCounterCaption(0, 33))
        assertEquals("Sisa 3 · target 33", tasbihCounterCaption(30, 33))
        assertEquals("Target tercapai", tasbihCounterCaption(33, 33))
        assertEquals("Sisa 2 · target 99", tasbihCounterCaption(97, 99))
        assertEquals("Target 999", tasbihCounterCaption(0, 5000))
    }

    @Test
    fun sanitizeStateClampsAndCleansHistory() {
        val sessions = (0 until 60).map { index ->
            TasbihSession(
                id = "s$index",
                dzikir = "  Dzikir   $index ",
                count = if (index == 0) 0 else index,
                target = if (index == 1) 5000 else 33,
                completedAtEpochMs = if (index == 1) 100_000L else index.toLong(),
            )
        } + TasbihSession(id = "s10", dzikir = "Duplikat", count = 5, target = 33, completedAtEpochMs = 999L)
        val sanitized = sanitizeTasbihState(
            TasbihState(
                dzikir = " ",
                count = -5,
                target = 0,
                history = sessions,
            ),
        )
        assertEquals(TasbihDefaults.DZIKIR, sanitized.dzikir)
        assertEquals(0, sanitized.count)
        assertEquals(1, sanitized.target)
        assertEquals(TasbihDefaults.MAX_HISTORY, sanitized.history.size)
        assertTrue(sanitized.history.none { it.count <= 0 })
        assertTrue(sanitized.history.zipWithNext().all { (a, b) -> a.completedAtEpochMs >= b.completedAtEpochMs })
        assertEquals(1, sanitized.history.count { it.id == "s10" })
        val targetClamped = sanitized.history.firstOrNull { it.id == "s1" }
        assertEquals(TasbihDefaults.MAX_TARGET, targetClamped?.target)
    }

    @Test
    fun timestampFormattedInIndonesian() {
        val zone = ZoneId.of("Asia/Jakarta")
        val millis = ZonedDateTime.of(2026, 12, 22, 9, 5, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals("22 Des 2026, 09:05", formatTasbihTimestamp(millis, zone, Locale("id", "ID")))
        assertEquals("—", formatTasbihTimestamp(0L, zone))
    }
}
