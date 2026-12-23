package id.far.diqot.feature.music

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Format tanggal-waktu Indonesia untuk metadata modul, mis. "23 Des 2026, 09:05". */
internal fun formatMusicTimestamp(
    epochMs: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale("id", "ID"),
): String {
    if (epochMs <= 0L) return "—"
    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", locale)
    return Instant.ofEpochMilli(epochMs).atZone(zone).format(formatter)
}
