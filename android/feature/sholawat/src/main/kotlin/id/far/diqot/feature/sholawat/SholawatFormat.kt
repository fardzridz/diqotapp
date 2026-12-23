package id.far.diqot.feature.sholawat

import id.far.diqot.core.nativebridge.SholawatReadingDetail
import id.far.diqot.core.nativebridge.SholawatReadingSummary
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun formatRelativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (timestampMs <= 0L) return "Belum pernah dibuka"
    val diff = nowMs - timestampMs
    if (diff < 60_000L) return "Baru saja"
    val minutes = diff / 60_000L
    if (minutes < 60L) return "$minutes menit lalu"
    val hours = minutes / 60L
    if (hours < 24L) return "$hours jam lalu"
    val days = hours / 24L
    if (days == 1L) return "Kemarin"
    if (days < 7L) return "$days hari lalu"
    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("id", "ID"))
    return Instant.ofEpochMilli(timestampMs).atZone(ZoneId.systemDefault()).format(formatter)
}

/** Label jenis teks (Arab/Lokal/Suluk) atau label kind untuk kind non-sholawat. */
internal fun SholawatReadingSummary.typeLabel(): String = jenis?.label ?: kind.label

internal fun SholawatReadingDetail.typeLabel(): String = jenis?.label ?: kind.label

internal fun truncatePreview(text: String, maxLength: Int = 90): String {
    val clean = text.replace(Regex("\\s+"), " ").trim()
    return if (clean.length <= maxLength) clean else clean.take(maxLength).trimEnd() + "..."
}

internal fun Throwable.sholawatUserMessage(): String {
    return message?.takeIf { it.isNotBlank() }
        ?: "Terjadi kendala saat memuat Buku Sholawat."
}
