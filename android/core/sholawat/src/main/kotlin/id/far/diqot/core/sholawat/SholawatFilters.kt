package id.far.diqot.core.sholawat

import id.far.diqot.core.nativebridge.SholawatCustomReadingInput
import id.far.diqot.core.nativebridge.SholawatJenis
import id.far.diqot.core.nativebridge.SholawatKind
import id.far.diqot.core.nativebridge.SholawatNativeBridge
import id.far.diqot.core.nativebridge.SholawatReadingSummary
import java.util.Locale
import kotlin.random.Random

/** Entri ringan daftar Sholawat Lengkap (gabungan katalog Rust + konten kustom lokal). */
data class SholawatListEntry(
    val id: String,
    val title: String,
    val kind: SholawatKind,
    val jenis: SholawatJenis?,
    val isCustom: Boolean = false,
)

/** Id stabil untuk entitas buatan pengguna (tag, catatan, kumpulan, konten kustom). */
fun newSholawatEntityId(
    prefix: String,
    epochMs: Long = System.currentTimeMillis(),
    suffix: Int = Random.nextInt(1000, 10_000),
): String = "$prefix-$epochMs-$suffix"

/** Judul tampilan: alias pribadi kalau ada, kalau tidak judul asli konten. */
fun displayTitle(
    originalTitle: String,
    readingId: String,
    editedTitles: Map<String, String>,
): String {
    val alias = editedTitles[readingId]?.trim()
    return if (alias.isNullOrEmpty()) originalTitle else alias
}

/** Nama tag untuk ditampilkan, selalu diawali `#`. */
fun tagDisplayName(name: String): String {
    val clean = name.trim().removePrefix("#").trim()
    return if (clean.isEmpty()) "" else "#$clean"
}

fun catalogSummaryToEntry(summary: SholawatReadingSummary): SholawatListEntry = SholawatListEntry(
    id = summary.id,
    title = summary.title,
    kind = summary.kind,
    jenis = summary.jenis,
    isCustom = false,
)

fun customReadingToEntry(reading: SholawatCustomReading): SholawatListEntry = SholawatListEntry(
    id = reading.id,
    title = reading.title,
    kind = SholawatKind.Sholawat,
    jenis = reading.jenis,
    isCustom = true,
)

/** Bentuk isian native untuk validasi/pencarian bacaan kustom di Rust. */
internal fun SholawatCustomReading.toNativeInput(): SholawatCustomReadingInput =
    SholawatCustomReadingInput(
        title = title,
        jenis = jenis,
        primaryText = primaryText,
        latin = latin,
        translation = translation,
    )

/**
 * Pencarian konten kustom didelegasikan ke Rust (`sholawat-engine`): normalisasi Latin/Arab
 * dan sinonim yang sama dengan katalog.
 */
fun customReadingMatchesQuery(reading: SholawatCustomReading, query: String): Boolean =
    SholawatNativeBridge.customReadingMatches(query, reading.toNativeInput())

/**
 * Susun daftar Sholawat Lengkap:
 * - katalog (kind=sholawat) dicari lewat [catalogSearch] (Rust) bila query tidak kosong;
 * - konten kustom difilter lewat [customSearch] (di aplikasi memakai Rust);
 * - filter jenis + kombinasi tag (AND), lalu urut alfabetis judul tampilan.
 */
fun buildSholawatList(
    catalogAllSholawat: List<SholawatReadingSummary>,
    customReadings: List<SholawatCustomReading>,
    query: String,
    catalogSearch: (String) -> List<SholawatReadingSummary>,
    customSearch: (SholawatCustomReading, String) -> Boolean,
    jenis: SholawatJenis? = null,
    selectedTagIds: Set<String> = emptySet(),
    readingTags: Map<String, Set<String>> = emptyMap(),
    editedTitles: Map<String, String> = emptyMap(),
): List<SholawatListEntry> {
    val trimmed = query.trim()
    val catalogHits = if (trimmed.isEmpty()) catalogAllSholawat else catalogSearch(trimmed)
    val merged = buildList {
        catalogHits
            .filter { it.kind == SholawatKind.Sholawat }
            .forEach { add(catalogSummaryToEntry(it)) }
        customReadings.forEach { reading ->
            if (trimmed.isEmpty() || customSearch(reading, trimmed)) {
                add(customReadingToEntry(reading))
            }
        }
    }
    val filtered = merged.filter { entry ->
        (jenis == null || entry.jenis == jenis) &&
            (selectedTagIds.isEmpty() || selectedTagIds.all { tagId -> tagId in readingTags[entry.id].orEmpty() })
    }
    return filtered.sortedWith(
        compareBy<SholawatListEntry> {
            displayTitle(it.title, it.id, editedTitles).lowercase(Locale.ROOT)
        }.thenBy { it.id }
    )
}

/**
 * Rekomendasi "Berikutnya untukmu":
 * 1. item setelah [currentId] di [queueIds] (tanpa memutar);
 * 2. bila kurang, isi dari [fallbackOrderedIds] (mis. satu kind/jenis);
 * 3. tanpa duplikat dan tanpa [currentId] sendiri.
 */
fun nextReadingIds(
    currentId: String,
    queueIds: List<String>,
    fallbackOrderedIds: List<String>,
    limit: Int = 3,
): List<String> {
    if (limit <= 0) return emptyList()
    val result = ArrayList<String>(limit)
    val currentIndex = queueIds.indexOf(currentId)
    if (currentIndex >= 0) {
        for (index in currentIndex + 1 until queueIds.size) {
            val candidate = queueIds[index]
            if (candidate.isNotBlank() && candidate != currentId && candidate !in result) {
                result += candidate
                if (result.size >= limit) return result
            }
        }
    }
    for (candidate in fallbackOrderedIds) {
        if (candidate.isBlank() || candidate == currentId || candidate in result) continue
        result += candidate
        if (result.size >= limit) break
    }
    return result
}

/** Teks siap salin untuk sebuah kumpulan (dipakai tombol "Salin daftar"). */
fun formatKumpulanShareText(
    name: String,
    readingTitles: List<String>,
    note: String = "",
): String {
    val lines = ArrayList<String>()
    lines += name.trim()
    val titles = readingTitles.map { it.trim() }.filter { it.isNotEmpty() }
    titles.forEachIndexed { index, title -> lines += "${index + 1}. $title" }
    val cleanNote = note.trim()
    if (cleanNote.isNotEmpty()) lines += "Catatan: $cleanNote"
    lines += "Diqot · Buku Sholawat"
    return lines.joinToString("\n")
}
