package id.farfajr.core.sholawat

/** Pilihan tampilan isi bacaan di reader. */
enum class ReaderDisplayMode(val label: String, val description: String) {
    Lengkap("Lengkap", "Arab, Latin, dan terjemahan"),
    ArabLatin("Arab + Latin", "Tanpa terjemahan"),
    ArabSaja("Arab saja", "Fokus pada teks Arab"),
}

/** Preferensi baca yang dipakai bersama oleh semua bacaan. */
data class ReaderPreferences(
    val displayMode: ReaderDisplayMode = ReaderDisplayMode.Lengkap,
    val arabicSizeSp: Int = 28,
    val latinSizeSp: Int = 16,
    val autoScrollSpeed: Float = 1.0f,
    val keepScreenOn: Boolean = false,
) {
    fun normalized(): ReaderPreferences = copy(
        arabicSizeSp = arabicSizeSp.coerceIn(ARABIC_SIZE_RANGE),
        latinSizeSp = latinSizeSp.coerceIn(LATIN_SIZE_RANGE),
        autoScrollSpeed = autoScrollSpeed.coerceIn(AUTO_SCROLL_SPEED_RANGE),
    )

    /** Di mode majelis teks ditampilkan lebih besar tanpa mengubah preferensi tersimpan. */
    fun forMajelisMode(): ReaderPreferences = copy(
        arabicSizeSp = maxOf(arabicSizeSp, MAJELIS_MIN_ARABIC_SP),
        latinSizeSp = maxOf(latinSizeSp, MAJELIS_MIN_LATIN_SP),
    )

    companion object {
        val ARABIC_SIZE_RANGE = 22..48
        val LATIN_SIZE_RANGE = 14..24
        val AUTO_SCROLL_SPEED_RANGE = 0.5f..3.0f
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

/** Daftar bacaan buatan pengguna untuk mode majelis. */
data class MajelisList(
    val id: String,
    val name: String,
    val readingIds: List<String> = emptyList(),
    val updatedAtEpochMs: Long = 0L,
)

/** Seluruh data pengguna Buku Sholawat; tersimpan lokal di DataStore. */
data class SholawatUserState(
    val favorites: Set<String> = emptySet(),
    val bookmarks: List<SholawatBookmark> = emptyList(),
    val history: List<SholawatHistoryEntry> = emptyList(),
    val readerPreferences: ReaderPreferences = ReaderPreferences(),
    val majelisLists: List<MajelisList> = emptyList(),
) {
    fun isFavorite(readingId: String): Boolean = readingId in favorites

    fun bookmarksFor(readingId: String): List<SholawatBookmark> =
        bookmarks.filter { it.readingId == readingId }.sortedBy { it.passageIndex }

    fun lastRead(): SholawatHistoryEntry? = history.firstOrNull()
}
