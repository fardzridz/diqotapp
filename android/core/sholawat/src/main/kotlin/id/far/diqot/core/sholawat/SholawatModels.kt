package id.far.diqot.core.sholawat

import id.far.diqot.core.nativebridge.SholawatJenis

/** Pilihan tampilan isi bacaan di reader. */
enum class ReaderDisplayMode(val label: String, val description: String) {
    Lengkap("Lengkap", "Arab, Latin, dan terjemahan"),
    ArabLatin("Arab + Latin", "Tanpa terjemahan"),
    ArabSaja("Arab saja", "Fokus pada teks Arab"),
}

/** Susunan bait qasidah (shadr/ajuz) untuk teks Arab yang memiliki pemisah hemistich. */
enum class BaitLayout(val label: String, val description: String) {
    Auto("Otomatis", "Dua kolom bila muat di layar lebar, bertingkat bila sempit"),
    TwoColumn("Dua kolom", "Shadr di kanan dan ajuz di kiri berdampingan"),
    Stacked("Bertingkat", "Shadr rata kanan, ajuz di bawahnya rata kiri"),
}

/**
 * Pilihan font Arab yang dibundel di aplikasi.
 * Tambah varian di sini setelah file font + lisensinya tersedia.
 */
enum class ArabicReaderFont(val label: String) {
    Amiri("Amiri"),
    ScheherazadeNew("Scheherazade New"),
}

/**
 * Pilihan font Latin yang dibundel di aplikasi.
 * Tambah varian di sini setelah file font + lisensinya tersedia.
 */
enum class LatinReaderFont(val label: String) {
    PlusJakartaSans("Plus Jakarta Sans"),
}

/** Preferensi baca yang dipakai bersama oleh semua bacaan. */
data class ReaderPreferences(
    val displayMode: ReaderDisplayMode = ReaderDisplayMode.Lengkap,
    val arabicSizeSp: Int = 28,
    val latinSizeSp: Int = 16,
    val keepScreenOn: Boolean = false,
    val arabicFont: ArabicReaderFont = ArabicReaderFont.Amiri,
    val latinFont: LatinReaderFont = LatinReaderFont.PlusJakartaSans,
    val boldArabic: Boolean = false,
    val boldLatin: Boolean = false,
    val baitLayout: BaitLayout = BaitLayout.Auto,
    val kashida: Boolean = false,
) {
    fun normalized(): ReaderPreferences = copy(
        arabicSizeSp = arabicSizeSp.coerceIn(ARABIC_SIZE_RANGE),
        latinSizeSp = latinSizeSp.coerceIn(LATIN_SIZE_RANGE),
    )

    /** Di mode kumpulan teks ditampilkan lebih besar tanpa mengubah preferensi tersimpan. */
    fun forMajelisMode(): ReaderPreferences = copy(
        arabicSizeSp = maxOf(arabicSizeSp, MAJELIS_MIN_ARABIC_SP),
        latinSizeSp = maxOf(latinSizeSp, MAJELIS_MIN_LATIN_SP),
    )

    companion object {
        val ARABIC_SIZE_RANGE = 22..48
        val LATIN_SIZE_RANGE = 14..24
        const val MAJELIS_MIN_ARABIC_SP = 34
        const val MAJELIS_MIN_LATIN_SP = 18
    }
}

/** Penanda posisi baca pada satu bacaan (indeks potongan dihitung lintas bagian). */
data class SholawatBookmark(
    val readingId: String,
    val passageIndex: Int,
    val sectionTitle: String,
    val preview: String,
    val createdAtEpochMs: Long,
)

data class SholawatHistoryEntry(
    val readingId: String,
    val lastOpenedAtEpochMs: Long,
)

/**
 * Daftar bacaan buatan pengguna (dulu "majelis", di UI disebut "Kumpulan").
 * Nama kelas & key penyimpanan dipertahankan agar backup lama tetap terbaca.
 */
data class MajelisList(
    val id: String,
    val name: String,
    val readingIds: List<String> = emptyList(),
    val updatedAtEpochMs: Long = 0L,
    val note: String = "",
)

/** Tag pribadi pengguna; [name] sudah lowercase tanpa tanda #. */
data class UserTag(
    val id: String,
    val name: String,
)

/** Catatan pribadi sederhana; bisa dikaitkan ke satu kumpulan. */
data class SholawatNote(
    val id: String,
    val title: String,
    val body: String = "",
    val majelisId: String? = null,
    val updatedAtEpochMs: Long = 0L,
)

/** Bacaan kustom buatan pengguna (bukan bagian paket konten terverifikasi). */
data class SholawatCustomReading(
    val id: String,
    val title: String,
    val jenis: SholawatJenis,
    val primaryText: String,
    val latin: String = "",
    val translation: String = "",
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
)

/** Seluruh data pengguna Buku Sholawat; tersimpan lokal di DataStore. */
data class SholawatUserState(
    val favorites: Set<String> = emptySet(),
    val bookmarks: List<SholawatBookmark> = emptyList(),
    val history: List<SholawatHistoryEntry> = emptyList(),
    val readerPreferences: ReaderPreferences = ReaderPreferences(),
    val majelisLists: List<MajelisList> = emptyList(),
    val userTags: List<UserTag> = emptyList(),
    val readingTags: Map<String, Set<String>> = emptyMap(),
    val notes: List<SholawatNote> = emptyList(),
    val customReadings: List<SholawatCustomReading> = emptyList(),
    val editedTitles: Map<String, String> = emptyMap(),
) {
    fun isFavorite(readingId: String): Boolean = readingId in favorites

    fun bookmarksFor(readingId: String): List<SholawatBookmark> =
        bookmarks.filter { it.readingId == readingId }.sortedBy { it.passageIndex }

    fun lastRead(): SholawatHistoryEntry? = history.firstOrNull()

    /** Tag pribadi yang terpasang pada sebuah bacaan. */
    fun tagsFor(readingId: String): Set<String> = readingTags[readingId].orEmpty()

    /** Alias judul pribadi; null bila tidak ada. */
    fun aliasFor(readingId: String): String? = editedTitles[readingId]?.takeIf { it.isNotBlank() }

    fun customReading(readingId: String): SholawatCustomReading? =
        customReadings.firstOrNull { it.id == readingId }

    fun notesForMajelis(majelisId: String): List<SholawatNote> =
        notes.filter { it.majelisId == majelisId }
}
