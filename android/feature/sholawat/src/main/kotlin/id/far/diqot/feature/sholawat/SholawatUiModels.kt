package id.far.diqot.feature.sholawat

import id.far.diqot.core.nativebridge.SholawatJenis
import id.far.diqot.core.nativebridge.SholawatKind
import id.far.diqot.core.nativebridge.SholawatReadingSummary
import id.far.diqot.core.nativebridge.SholawatVerification
import id.far.diqot.core.sholawat.MajelisList
import id.far.diqot.core.sholawat.SholawatCatalog
import id.far.diqot.core.sholawat.SholawatCustomReading
import id.far.diqot.core.sholawat.SholawatNote
import id.far.diqot.core.sholawat.SholawatUserState
import id.far.diqot.core.sholawat.UserTag
import id.far.diqot.core.sholawat.customReadingMatchesQuery
import id.far.diqot.core.sholawat.displayTitle
import java.util.Locale

/** Tab di layar Sholawat Lengkap. */
enum class SholawatLengkapTab {
    Semua,
    Kumpulan,
}

/** Aksi tulis data pengguna Sholawat yang dipakai layar Sholawat Lengkap & turunannya. */
class SholawatLibraryActions(
    val setEditedTitle: suspend (String, String?) -> Unit,
    val addUserTag: suspend (String) -> Result<UserTag>,
    val renameUserTag: suspend (String, String) -> Result<Unit>,
    val deleteUserTag: suspend (String) -> Unit,
    val setReadingTag: suspend (String, String, Boolean) -> Result<Unit>,
    val saveCustomReading: suspend (SholawatCustomReading) -> Result<SholawatCustomReading>,
    val deleteCustomReading: suspend (String) -> Unit,
    val saveKumpulan: (MajelisList) -> Unit,
    val deleteKumpulan: (String) -> Unit,
    val saveNote: suspend (SholawatNote) -> Result<SholawatNote>,
    val deleteNote: suspend (String) -> Unit,
)

/** Semua bacaan Sholawat Lengkap (katalog + konten kustom), terurut alfabetis judul tampilan. */
internal fun allSholawatItems(
    catalog: SholawatCatalog,
    userState: SholawatUserState,
): List<SholawatItemUi> {
    val catalogItems = catalog.readings(kind = SholawatKind.Sholawat)
        .map { it.toItemUi(userState.editedTitles) }
    val customItems = userState.customReadings.map { it.toItemUi(userState.editedTitles) }
    return (catalogItems + customItems).sortedWith(
        compareBy({ it.title.lowercase(Locale.ROOT) }, { it.id }),
    )
}

/**
 * Pencarian untuk picker/kumpulan: query kosong → semua bacaan; query terisi → katalog
 * lewat `catalog.search` (Rust) + konten kustom lewat `customReadingMatchesQuery` (Rust),
 * lalu digabung dan diurutkan alfabetis seperti [allSholawatItems].
 */
internal fun searchSholawatItems(
    catalog: SholawatCatalog,
    userState: SholawatUserState,
    query: String,
): List<SholawatItemUi> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return allSholawatItems(catalog, userState)
    val catalogHits = catalog.search(trimmed)
        .filter { it.kind == SholawatKind.Sholawat }
        .map { it.toItemUi(userState.editedTitles) }
    val customHits = userState.customReadings
        .filter { customReadingMatchesQuery(it, trimmed) }
        .map { it.toItemUi(userState.editedTitles) }
    return (catalogHits + customHits).sortedWith(
        compareBy({ it.title.lowercase(Locale.ROOT) }, { it.id }),
    )
}

/** Sesi antrean bacaan di reader (daftar katalog, favorit, daftar jenis, atau kumpulan). */
data class ReaderSession(
    val readingIds: List<String>,
    /** Terisi hanya untuk mode kumpulan (dulu "majelis"). */
    val listId: String? = null,
    val listName: String? = null,
) {
    val isKumpulan: Boolean get() = !listId.isNullOrBlank()
}

/** Model tampilan bacaan yang menyatukan katalog Rust dan konten kustom lokal. */
internal data class SholawatItemUi(
    val id: String,
    /** Judul tampilan (alias pribadi kalau ada). */
    val title: String,
    val arabicTitle: String,
    val summary: String,
    val author: String,
    val typeLabel: String,
    val kind: SholawatKind,
    val jenis: SholawatJenis?,
    val isCustom: Boolean,
    val verification: SholawatVerification?,
    val sectionCount: Int,
    val passageCount: Int,
)

internal fun SholawatReadingSummary.toItemUi(editedTitles: Map<String, String>): SholawatItemUi = SholawatItemUi(
    id = id,
    title = displayTitle(title, id, editedTitles),
    arabicTitle = arabicTitle,
    summary = summary,
    author = author,
    typeLabel = jenis?.label ?: kind.label,
    kind = kind,
    jenis = jenis,
    isCustom = false,
    verification = verification,
    sectionCount = sectionCount,
    passageCount = passageCount,
)

internal fun SholawatCustomReading.toItemUi(editedTitles: Map<String, String>): SholawatItemUi = SholawatItemUi(
    id = id,
    title = displayTitle(title, id, editedTitles),
    arabicTitle = "",
    summary = "",
    author = "Konten pribadi",
    typeLabel = jenis.label,
    kind = SholawatKind.Sholawat,
    jenis = jenis,
    isCustom = true,
    verification = null,
    sectionCount = 1,
    passageCount = 1,
)

/** Info statis per jenis koleksi untuk hub & daftar jenis. */
internal data class SholawatKindInfo(
    val title: String,
    val tagline: String,
    val unitLabel: String,
    val listSubtitle: String,
    val emptyTitle: String,
    val emptyDescription: String,
)

internal fun kindInfo(kind: SholawatKind): SholawatKindInfo = when (kind) {
    SholawatKind.Sholawat -> SholawatKindInfo(
        title = "Sholawat Lengkap",
        tagline = "Teks Hadroh · Arab, lokal, suluk",
        unitLabel = "teks",
        listSubtitle = "Teks sholawat, qasidah, dan hadroh.",
        emptyTitle = "Belum ada teks sholawat",
        emptyDescription = "Paket konten belum memuat teks sholawat yang bisa ditampilkan.",
    )
    SholawatKind.KitabMaulid -> SholawatKindInfo(
        title = "Kitab Maulid",
        tagline = "",
        unitLabel = "kitab",
        listSubtitle = "Kitab maulid lengkap dengan daftar bab.",
        emptyTitle = "Belum ada kitab maulid terverifikasi",
        emptyDescription = "Paket konten Kitab Maulid belum memuat bacaan. Coba cek pembaruan paket atau baca draf di Sholawat Lengkap.",
    )
    SholawatKind.MahallulQiyam -> SholawatKindInfo(
        title = "Mahallul Qiyam",
        tagline = "Diba'i & Simtudduror",
        unitLabel = "teks",
        listSubtitle = "Teks Mahallul Qiyam versi Diba'i dan Simtudduror.",
        emptyTitle = "Belum ada teks Mahallul Qiyam terverifikasi",
        emptyDescription = "Paket konten Mahallul Qiyam belum memuat bacaan. Coba cek pembaruan paket atau baca draf di Sholawat Lengkap.",
    )
    SholawatKind.Rotib -> SholawatKindInfo(
        title = "Rotib",
        tagline = "Haddad & Al-Attas",
        unitLabel = "teks",
        listSubtitle = "Rotibul Haddad dan Rotibul Attas.",
        emptyTitle = "Belum ada teks Rotib terverifikasi",
        emptyDescription = "Paket konten Rotib belum memuat bacaan. Coba cek pembaruan paket atau baca draf di Sholawat Lengkap.",
    )
    SholawatKind.YasinTahlil -> SholawatKindInfo(
        title = "Yasin & Tahlil",
        tagline = "Surat Yasin & Tahlil",
        unitLabel = "teks",
        listSubtitle = "Surat Yasin dan Tahlil.",
        emptyTitle = "Belum ada teks Yasin & Tahlil terverifikasi",
        emptyDescription = "Paket konten Yasin & Tahlil belum memuat bacaan. Coba cek pembaruan paket atau baca draf di Sholawat Lengkap.",
    )
}

internal const val KUSTOM_VERIFICATION_LABEL = "Kustom, belum diverifikasi"

internal fun verificationLabel(verification: SholawatVerification?): String = when (verification) {
    SholawatVerification.Draft -> "Draf, belum direview"
    SholawatVerification.Reviewed -> "Sudah ditinjau"
    SholawatVerification.Verified -> "Terverifikasi"
    null -> KUSTOM_VERIFICATION_LABEL
}

/** Keterangan ringkas untuk baris kartu bacaan. */
internal fun itemMeta(item: SholawatItemUi): String = when {
    item.isCustom -> "Konten pribadi"
    item.kind == SholawatKind.KitabMaulid -> "${item.sectionCount} bab · ${item.author}"
    else -> "${item.passageCount} potongan · ${item.author}"
}

/** Daftar id bacaan untuk sebuah kind (katalog + konten kustom untuk kind sholawat). */
internal fun readingIdsForKind(
    catalog: SholawatCatalog,
    userState: SholawatUserState,
    kind: SholawatKind,
): List<String> {
    val catalogIds = catalog.readings(kind = kind).map { it.id }
    if (kind != SholawatKind.Sholawat) return catalogIds
    val customIds = userState.customReadings
        .map { displayTitle(it.title, it.id, userState.editedTitles) to it.id }
        .sortedWith(compareBy({ it.first.lowercase(Locale.ROOT) }, { it.second }))
        .map { it.second }
    return catalogIds + customIds
}

/** Antrean untuk sebuah bacaan berdasarkan jenisnya (dipakai resume & riwayat di hub). */
internal fun sessionForReading(
    catalog: SholawatCatalog,
    userState: SholawatUserState,
    readingId: String,
    knownKind: SholawatKind? = null,
): ReaderSession {
    val kind = knownKind
        ?: userState.customReadings.firstOrNull { it.id == readingId }?.let { SholawatKind.Sholawat }
        ?: catalog.readings().firstOrNull { it.id == readingId }?.kind
        ?: SholawatKind.Sholawat
    val ids = readingIdsForKind(catalog, userState, kind)
    val withCurrent = if (readingId.isBlank() || readingId in ids) ids else ids + readingId
    return ReaderSession(readingIds = withCurrent)
}
