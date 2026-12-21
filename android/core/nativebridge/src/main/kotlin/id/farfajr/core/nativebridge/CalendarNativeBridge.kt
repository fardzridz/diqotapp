package id.farfajr.core.nativebridge

import uniffi.far_fajr_core.CalendarEventKind as UniEventKind
import uniffi.far_fajr_core.CalendarMonthMode as UniMonthMode
import uniffi.far_fajr_core.CalendarPasaran as UniPasaran
import uniffi.far_fajr_core.CalendarWeekday as UniWeekday
import uniffi.far_fajr_core.FarFajrException
import uniffi.far_fajr_core.calendarBuildMonth
import uniffi.far_fajr_core.calendarDayInfo
import uniffi.far_fajr_core.calendarGregorianToHijri
import uniffi.far_fajr_core.calendarHijriToGregorian
import uniffi.far_fajr_core.uniffiEnsureInitialized

data class CalendarGregorianDate(
    val year: Int,
    val month: Int,
    val day: Int,
)

data class CalendarHijriDate(
    val year: Int,
    val month: Int,
    val day: Int,
)

enum class CalendarPasaran(val label: String) {
    Legi("Legi"),
    Pahing("Pahing"),
    Pon("Pon"),
    Wage("Wage"),
    Kliwon("Kliwon"),
}

enum class CalendarWeekday(val label: String, val shortLabel: String) {
    Sunday("Ahad", "Ahad"),
    Monday("Senin", "Sen"),
    Tuesday("Selasa", "Sel"),
    Wednesday("Rabu", "Rab"),
    Thursday("Kamis", "Kam"),
    Friday("Jumat", "Jum"),
    Saturday("Sabtu", "Sab"),
}

enum class CalendarMonthMode(val label: String) {
    Hijri("Hijriah"),
    Gregorian("Masehi"),
}

enum class CalendarEventKind {
    Holiday,
    Observance,
}

data class CalendarEvent(
    val id: String,
    val title: String,
    val description: String,
    val source: String,
    val kind: CalendarEventKind,
)

data class CalendarDayInfo(
    val gregorian: CalendarGregorianDate,
    val hijri: CalendarHijriDate,
    val weekday: CalendarWeekday,
    val pasaran: CalendarPasaran,
    val events: List<CalendarEvent>,
)

data class CalendarMonthGrid(
    val mode: CalendarMonthMode,
    val year: Int,
    val month: Int,
    val leadingBlanks: Int,
    val days: List<CalendarDayInfo>,
)

class InvalidCalendarDateException(message: String) : NativeBridgeException(message)

/**
 * Wrapper tipis di atas generated UniFFI bindings untuk kalender Hijriah (Umm al-Qura),
 * Masehi, pasaran Jawa, dan hari besar. Fitur/UI tidak boleh mengimpor package `uniffi.*`.
 */
object CalendarNativeBridge {
    @Volatile
    private var initialized = false

    @Synchronized
    private fun ensureInitialized() {
        if (!initialized) {
            uniffiEnsureInitialized()
            initialized = true
        }
    }

    private inline fun <T> call(block: () -> T): Result<T> {
        return try {
            ensureInitialized()
            Result.success(block())
        } catch (e: FarFajrException) {
            val readable = when (e) {
                is FarFajrException.InvalidInput -> e.reason
                is FarFajrException.Unsupported -> e.reason
                is FarFajrException.InvalidContent -> e.reason
            }.ifBlank { "Tanggal kalender tidak valid." }
            when (e) {
                is FarFajrException.InvalidInput -> Result.failure(InvalidCalendarDateException(readable))
                else -> Result.failure(NativeBridgeException(readable))
            }
        } catch (t: Throwable) {
            Result.failure(
                NativeBridgeException(
                    t.message?.takeIf { it.isNotBlank() }
                        ?: "Gagal memuat atau memanggil far-fajr native core untuk kalender."
                )
            )
        }
    }

    fun dayInfo(date: CalendarGregorianDate): Result<CalendarDayInfo> = call {
        calendarDayInfo(date.year, date.month.toUByte(), date.day.toUByte()).toBridge()
    }

    fun gregorianToHijri(date: CalendarGregorianDate): Result<CalendarHijriDate> = call {
        calendarGregorianToHijri(date.year, date.month.toUByte(), date.day.toUByte()).toBridge()
    }

    fun hijriToGregorian(date: CalendarHijriDate): Result<CalendarGregorianDate> = call {
        calendarHijriToGregorian(date.year, date.month.toUByte(), date.day.toUByte()).toBridge()
    }

    fun buildMonth(
        mode: CalendarMonthMode,
        year: Int,
        month: Int,
        weekStart: CalendarWeekday = CalendarWeekday.Sunday,
    ): Result<CalendarMonthGrid> = call {
        calendarBuildMonth(
            mode = mode.toUniFfi(),
            year = year,
            month = month.toUByte(),
            weekStart = weekStart.toUniFfi(),
        ).toBridge()
    }
}

private fun UniMonthMode.toBridge(): CalendarMonthMode = when (this) {
    UniMonthMode.HIJRI -> CalendarMonthMode.Hijri
    UniMonthMode.GREGORIAN -> CalendarMonthMode.Gregorian
}

private fun CalendarMonthMode.toUniFfi(): UniMonthMode = when (this) {
    CalendarMonthMode.Hijri -> UniMonthMode.HIJRI
    CalendarMonthMode.Gregorian -> UniMonthMode.GREGORIAN
}

private fun UniWeekday.toBridge(): CalendarWeekday = when (this) {
    UniWeekday.SUNDAY -> CalendarWeekday.Sunday
    UniWeekday.MONDAY -> CalendarWeekday.Monday
    UniWeekday.TUESDAY -> CalendarWeekday.Tuesday
    UniWeekday.WEDNESDAY -> CalendarWeekday.Wednesday
    UniWeekday.THURSDAY -> CalendarWeekday.Thursday
    UniWeekday.FRIDAY -> CalendarWeekday.Friday
    UniWeekday.SATURDAY -> CalendarWeekday.Saturday
}

private fun CalendarWeekday.toUniFfi(): UniWeekday = when (this) {
    CalendarWeekday.Sunday -> UniWeekday.SUNDAY
    CalendarWeekday.Monday -> UniWeekday.MONDAY
    CalendarWeekday.Tuesday -> UniWeekday.TUESDAY
    CalendarWeekday.Wednesday -> UniWeekday.WEDNESDAY
    CalendarWeekday.Thursday -> UniWeekday.THURSDAY
    CalendarWeekday.Friday -> UniWeekday.FRIDAY
    CalendarWeekday.Saturday -> UniWeekday.SATURDAY
}

private fun UniPasaran.toBridge(): CalendarPasaran = when (this) {
    UniPasaran.LEGI -> CalendarPasaran.Legi
    UniPasaran.PAHING -> CalendarPasaran.Pahing
    UniPasaran.PON -> CalendarPasaran.Pon
    UniPasaran.WAGE -> CalendarPasaran.Wage
    UniPasaran.KLIWON -> CalendarPasaran.Kliwon
}

private fun UniEventKind.toBridge(): CalendarEventKind = when (this) {
    UniEventKind.HOLIDAY -> CalendarEventKind.Holiday
    UniEventKind.OBSERVANCE -> CalendarEventKind.Observance
}

private fun uniffi.far_fajr_core.CalendarGregorianDate.toBridge() = CalendarGregorianDate(
    year = year,
    month = month.toInt(),
    day = day.toInt(),
)

private fun uniffi.far_fajr_core.CalendarHijriDate.toBridge() = CalendarHijriDate(
    year = year,
    month = month.toInt(),
    day = day.toInt(),
)

private fun uniffi.far_fajr_core.CalendarEvent.toBridge() = CalendarEvent(
    id = id,
    title = title,
    description = description,
    source = source,
    kind = kind.toBridge(),
)

private fun uniffi.far_fajr_core.CalendarDayInfo.toBridge() = CalendarDayInfo(
    gregorian = gregorian.toBridge(),
    hijri = hijri.toBridge(),
    weekday = weekday.toBridge(),
    pasaran = pasaran.toBridge(),
    events = events.map { it.toBridge() },
)

private fun uniffi.far_fajr_core.CalendarMonthGrid.toBridge() = CalendarMonthGrid(
    mode = mode.toBridge(),
    year = year,
    month = month.toInt(),
    leadingBlanks = leadingBlanks.toInt(),
    days = days.map { it.toBridge() },
)
