package id.far.diqot.core.common

import java.time.LocalDate

data class PrayerDaySummary(
    val date: LocalDate,
    val completedCount: Int,
)

data class PrayerWeekSummary(
    val days: List<PrayerDaySummary>,
    val totalCompleted: Int,
    val targetTotal: Int,
) {
    val todayCount: Int get() = days.lastOrNull()?.completedCount ?: 0
}

/**
 * Ringkas catatan sholat harian untuk [dayCount] hari terakhir (termasuk [today]),
 * dari peta tanggal ISO → nama waktu sholat. Hanya 5 waktu wajib yang dihitung.
 */
fun summarizeTrackerWeek(
    entries: Map<String, Set<String>>,
    today: LocalDate,
    dayCount: Int = 7,
): PrayerWeekSummary {
    val safeDayCount = dayCount.coerceAtLeast(1)
    val validKeys = ObligatoryPrayerKeys.map { it.name }.toSet()
    val days = (safeDayCount - 1 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        val completed = entries[date.toString()].orEmpty().count { it in validKeys }
        PrayerDaySummary(date = date, completedCount = completed)
    }
    return PrayerWeekSummary(
        days = days,
        totalCompleted = days.sumOf { it.completedCount },
        targetTotal = safeDayCount * ObligatoryPrayerKeys.size,
    )
}
