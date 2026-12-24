package id.far.diqot.feature.music

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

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

/** Label codec ringkas dari MIME audio (Opus, AAC, MP3, FLAC, dst.). */
internal fun audioCodecLabel(mimeType: String?): String? {
    val lower = mimeType?.lowercase(Locale.US).orEmpty()
    if (lower.isBlank()) return null
    return when {
        lower.contains("opus") -> "Opus"
        lower.contains("webm") -> "WebM"
        lower.contains("mp4a") || lower.contains("audio/mp4") || lower.contains("m4a") -> "AAC"
        lower.contains("mpeg") || lower.contains("mp3") -> "MP3"
        lower.contains("flac") -> "FLAC"
        lower.contains("ogg") || lower.contains("vorbis") -> "Ogg"
        lower.contains("wav") -> "WAV"
        else -> mimeType?.substringAfter('/')?.substringBefore(';')?.trim()?.uppercase(Locale.US)?.ifBlank { null }
    }
}

internal fun audioBitrateKbps(bitrateBps: Int?): Int? =
    bitrateBps?.takeIf { it > 0 }?.let { (it / 1000f).roundToInt() }

internal fun audioBadgeText(mimeType: String?, bitrateBps: Int?): String? {
    val codec = audioCodecLabel(mimeType)
    val kbps = audioBitrateKbps(bitrateBps)?.let { "$it kbps" }
    return listOfNotNull(codec, kbps).joinToString(" · ").takeIf { it.isNotBlank() }
}

internal fun formatSampleRate(hz: Int?): String {
    val value = hz?.takeIf { it > 0 } ?: return "—"
    return if (value % 1000 == 0) {
        "${value / 1000} kHz"
    } else {
        String.format(Locale.US, "%.1f kHz", value / 1000f)
    }
}

internal fun formatAudioChannels(channels: Int?): String = when (channels) {
    null, 0 -> "—"
    1 -> "Mono"
    2 -> "Stereo"
    else -> "$channels kanal"
}

/** Waktu pemutaran `m:ss` atau `h:mm:ss`; 0 tetap tampil `0:00` (bukan tanda strip). */
internal fun formatPlaybackTime(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val secs = safe % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, secs)
    }
}
