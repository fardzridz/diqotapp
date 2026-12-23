package id.far.diqot.core.sholawat

import id.far.diqot.core.nativebridge.SholawatJenis
import id.far.diqot.core.nativebridge.SholawatKind
import id.far.diqot.core.nativebridge.SholawatReadingSummary
import java.util.Locale

/** Entri "Berikutnya untukmu" di akhir bacaan. */
data class SholawatSuggestion(
    val id: String,
    val title: String,
    val kind: SholawatKind,
    val jenis: SholawatJenis?,
    val isCustom: Boolean = false,
) {
    val typeLabel: String get() = jenis?.label ?: kind.label
}

private fun sortedCustomReadings(
    customReadings: List<SholawatCustomReading>,
    editedTitles: Map<String, String>,
): List<SholawatCustomReading> = customReadings.sortedWith(
    compareBy(
        { displayTitle(it.title, it.id, editedTitles).lowercase(Locale.ROOT) },
        { it.id },
    ),
)

private fun SholawatReadingSummary.inPreferredBucket(kind: SholawatKind, jenis: SholawatJenis?): Boolean =
    this.kind == kind && (kind != SholawatKind.Sholawat || jenis == null || this.jenis == jenis)

/**
 * Antrean "daftar jenis" untuk sebuah bacaan: katalog satu jenis (untuk sholawat) atau satu kind,
 * lalu konten kustom dengan jenis yang sama. Bacaan saat ini selalu disertakan.
 */
fun readerQueueIdsFor(
    kind: SholawatKind,
    jenis: SholawatJenis?,
    catalogSummaries: List<SholawatReadingSummary>,
    customReadings: List<SholawatCustomReading>,
    currentId: String,
    editedTitles: Map<String, String> = emptyMap(),
): List<String> {
    val preferred = buildList {
        catalogSummaries
            .filter { it.inPreferredBucket(kind, jenis) }
            .forEach { add(it.id) }
        if (kind == SholawatKind.Sholawat) {
            sortedCustomReadings(customReadings, editedTitles)
                .filter { jenis == null || it.jenis == jenis }
                .forEach { add(it.id) }
        }
    }.distinct()
    return if (currentId.isBlank() || currentId in preferred) {
        preferred
    } else {
        listOf(currentId) + preferred
    }
}

/**
 * Kandidat cadangan untuk rekomendasi: satu jenis/kind dulu, lalu sisa bacaan satu kind
 * (mis. jenis sholawat lain) agar rekomendasi tetap terisi saat jenis tersebut sedikit.
 */
fun readerFallbackIds(
    kind: SholawatKind,
    jenis: SholawatJenis?,
    catalogSummaries: List<SholawatReadingSummary>,
    customReadings: List<SholawatCustomReading>,
    editedTitles: Map<String, String> = emptyMap(),
): List<String> = buildList {
    addAll(readerQueueIdsFor(kind, jenis, catalogSummaries, customReadings, currentId = "", editedTitles))
    if (kind == SholawatKind.Sholawat) {
        catalogSummaries.filter { it.kind == kind }.forEach { add(it.id) }
        sortedCustomReadings(customReadings, editedTitles).forEach { add(it.id) }
    }
}.distinct()

/**
 * Susun maksimal [limit] rekomendasi "Berikutnya untukmu": item setelah bacaan saat ini di
 * [queueIds] (tanpa memutar), lalu dilengkapi dari [readerFallbackIds]. Tanpa duplikat dan
 * tanpa bacaan saat ini sendiri.
 */
fun readerSuggestions(
    currentId: String,
    currentKind: SholawatKind,
    currentJenis: SholawatJenis?,
    queueIds: List<String>,
    catalogSummaries: List<SholawatReadingSummary>,
    customReadings: List<SholawatCustomReading>,
    editedTitles: Map<String, String> = emptyMap(),
    limit: Int = 3,
    includeFallback: Boolean = true,
): List<SholawatSuggestion> {
    if (limit <= 0) return emptyList()
    val catalogById = catalogSummaries.associateBy { it.id }
    val customById = customReadings.associateBy { it.id }
    val fallback = if (includeFallback) {
        readerFallbackIds(currentKind, currentJenis, catalogSummaries, customReadings, editedTitles)
    } else {
        emptyList()
    }
    val ids = nextReadingIds(currentId, queueIds, fallback, limit)
    return ids.mapNotNull { id ->
        val summary = catalogById[id]
        if (summary != null) {
            SholawatSuggestion(
                id = summary.id,
                title = displayTitle(summary.title, summary.id, editedTitles),
                kind = summary.kind,
                jenis = summary.jenis,
                isCustom = false,
            )
        } else {
            val custom = customById[id] ?: return@mapNotNull null
            SholawatSuggestion(
                id = custom.id,
                title = displayTitle(custom.title, custom.id, editedTitles),
                kind = SholawatKind.Sholawat,
                jenis = custom.jenis,
                isCustom = true,
            )
        }
    }
}
