package id.far.diqot.platform.location

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FreshFixTest {
    @Test
    fun rejectsMissingStaleAndFutureMeasurements() {
        val now = 1_000_000L
        assertTrue(isFreshFix(now - 300_000L, now, 300_000L))
        assertFalse(isFreshFix(now - 300_001L, now, 300_000L))
        assertFalse(isFreshFix(0, now, 300_000L))
        assertFalse(isFreshFix(now + 1, now, 300_000L))
    }
}
