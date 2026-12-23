package id.far.diqot.core.common

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PrayerTrackerSummaryTest {
    private val today = LocalDate.of(2026, 12, 21)

    @Test
    fun emptyEntriesProduceSevenZeroDaysEndingToday() {
        val summary = summarizeTrackerWeek(emptyMap(), today)
        assertEquals(7, summary.days.size)
        assertEquals(LocalDate.of(2026, 12, 15), summary.days.first().date)
        assertEquals(today, summary.days.last().date)
        assertEquals(listOf(0, 0, 0, 0, 0, 0, 0), summary.days.map { it.completedCount })
        assertEquals(0, summary.totalCompleted)
        assertEquals(35, summary.targetTotal)
        assertEquals(0, summary.todayCount)
    }

    @Test
    fun countsOnlyValidObligatoryPrayerKeysPerDay() {
        val entries = mapOf(
            today.toString() to setOf("Fajr", "Asr", "Dhuha", "Isha", "TidakAda"),
            today.minusDays(1).toString() to setOf("Maghrib"),
            today.minusDays(6).toString() to setOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"),
        )
        val summary = summarizeTrackerWeek(entries, today)
        assertEquals(5, summary.days.first().completedCount)
        assertEquals(1, summary.days[5].completedCount)
        assertEquals(0, summary.days[2].completedCount)
        assertEquals(3, summary.todayCount)
        assertEquals(9, summary.totalCompleted)
        assertEquals(35, summary.targetTotal)
    }

    @Test
    fun windowCrossesMonthAndYearBoundary() {
        val summary = summarizeTrackerWeek(emptyMap(), LocalDate.of(2027, 1, 3))
        assertEquals(LocalDate.of(2026, 12, 28), summary.days.first().date)
        assertEquals(LocalDate.of(2027, 1, 3), summary.days.last().date)
    }

    @Test
    fun customDayCountIsCoercedToAtLeastOne() {
        val day = LocalDate.of(2026, 12, 21)
        val entries = mapOf(day.toString() to setOf("Fajr"))
        val single = summarizeTrackerWeek(entries, day, dayCount = 1)
        assertEquals(1, single.days.size)
        assertEquals(5, single.targetTotal)
        assertEquals(1, single.todayCount)
        assertEquals(1, single.totalCompleted)

        val coerced = summarizeTrackerWeek(entries, day, dayCount = 0)
        assertEquals(1, coerced.days.size)
        assertEquals(5, coerced.targetTotal)
    }
}
