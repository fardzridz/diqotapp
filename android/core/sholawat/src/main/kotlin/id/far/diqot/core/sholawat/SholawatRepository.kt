package id.far.diqot.core.sholawat

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import id.far.diqot.core.nativebridge.SholawatNativeBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.sholawatDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "diqot_sholawat",
)

/**
 * Sumber data Buku Sholawat:
 * - katalog & pencarian: paket konten offline yang di-parse Rust core via UniFFI;
 * - data pengguna (favorit, bookmark, riwayat, preferensi baca, kumpulan, tag pribadi,
 *   catatan, konten kustom, alias judul) di DataStore lokal.
 */
class SholawatRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.sholawatDataStore
    private val catalogMutex = Mutex()

    private val cacheLock = Any()

    @Volatile
    private var cachedCatalog: SholawatCatalog? = null

    @Volatile
    private var closed = false

    val userState: Flow<SholawatUserState> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> preferences.toUserState() }

    /** Muat paket konten dari assets lalu parse + validasi di Rust core. Hasil di-cache. */
    suspend fun catalog(): Result<SholawatCatalog> {
        if (closed) return Result.failure(catalogClosedError())
        cachedCatalog?.let { return Result.success(it) }
        return catalogMutex.withLock {
            if (closed) return@withLock Result.failure(catalogClosedError())
            cachedCatalog?.let { return@withLock Result.success(it) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = appContext.assets.open(CONTENT_ASSET_PATH)
                        .bufferedReader(Charsets.UTF_8)
                        .use { it.readText() }
                    SholawatCatalog(SholawatNativeBridge.open(json).getOrThrow())
                }
            }
            result.onSuccess { loaded ->
                val accepted = synchronized(cacheLock) {
                    if (closed) {
                        false
                    } else {
                        cachedCatalog = loaded
                        true
                    }
                }
                if (!accepted) loaded.close()
            }
            if (closed) Result.failure(catalogClosedError()) else result
        }
    }

    /** Tutup handle katalog native dan tolak pemuatan berikutnya (dipanggil saat komposisi app dibuang). */
    fun close() {
        val cached = synchronized(cacheLock) {
            closed = true
            val current = cachedCatalog
            cachedCatalog = null
            current
        }
        cached?.close()
    }

    private fun catalogClosedError(): Throwable = IllegalStateException("Katalog Buku Sholawat sudah ditutup.")

    suspend fun toggleFavorite(readingId: String) {
        dataStore.edit { preferences ->
            val current = preferences[Keys.favorites] ?: emptySet()
            preferences[Keys.favorites] = if (readingId in current) {
                current - readingId
            } else {
                current + readingId
            }
        }
    }

    suspend fun saveBookmark(bookmark: SholawatBookmark) {
        dataStore.edit { preferences ->
            val existing = SholawatUserDataCodec.decodeBookmarks(preferences[Keys.bookmarksJson])
            val withoutSame = existing.filterNot {
                it.readingId == bookmark.readingId && it.passageIndex == bookmark.passageIndex
            }
            val updated = (listOf(bookmark) + withoutSame)
                .sortedWith(compareBy<SholawatBookmark> { it.readingId }.thenBy { it.passageIndex })
                .take(SholawatUserDataCodec.MAX_BOOKMARKS)
            preferences[Keys.bookmarksJson] = SholawatUserDataCodec.encodeBookmarks(updated)
        }
    }

    suspend fun removeBookmark(readingId: String, passageIndex: Int) {
        dataStore.edit { preferences ->
            val existing = SholawatUserDataCodec.decodeBookmarks(preferences[Keys.bookmarksJson])
            val updated = existing.filterNot {
                it.readingId == readingId && it.passageIndex == passageIndex
            }
            preferences[Keys.bookmarksJson] = SholawatUserDataCodec.encodeBookmarks(updated)
        }
    }

    suspend fun recordOpened(readingId: String, openedAtEpochMs: Long = System.currentTimeMillis()) {
        dataStore.edit { preferences ->
            val existing = SholawatUserDataCodec.decodeHistory(preferences[Keys.historyJson])
            val updated = (
                listOf(SholawatHistoryEntry(readingId, openedAtEpochMs)) +
                    existing.filterNot { it.readingId == readingId }
                ).take(SholawatUserDataCodec.MAX_HISTORY)
            preferences[Keys.historyJson] = SholawatUserDataCodec.encodeHistory(updated)
        }
    }

    suspend fun updateReaderPreferences(transform: (ReaderPreferences) -> ReaderPreferences) {
        dataStore.edit { preferences ->
            val updated = transform(preferences.toReaderPreferences()).normalized()
            preferences.writeReaderPreferences(updated)
        }
    }

    suspend fun saveMajelisList(list: MajelisList) {
        val id = list.id.trim()
        val name = list.name.trim().take(SholawatUserDataCodec.MAX_MAJELIS_NAME)
        if (id.isBlank() || name.isBlank()) return
        val clean = list.copy(
            id = id,
            name = name,
            readingIds = list.readingIds.filter { it.isNotBlank() }.distinct(),
            note = list.note.trim().take(SholawatUserDataCodec.MAX_MAJELIS_NOTE),
        )
        dataStore.edit { preferences ->
            val existing = SholawatUserDataCodec.decodeMajelisLists(preferences[Keys.majelisJson])
            val updated = (existing.filterNot { it.id == clean.id } + clean)
                .sortedByDescending { it.updatedAtEpochMs }
                .take(SholawatUserDataCodec.MAX_MAJELIS_LISTS)
            preferences[Keys.majelisJson] = SholawatUserDataCodec.encodeMajelisLists(updated)
        }
    }

    suspend fun deleteMajelisList(listId: String) {
        dataStore.edit { preferences ->
            val existing = SholawatUserDataCodec.decodeMajelisLists(preferences[Keys.majelisJson])
            preferences[Keys.majelisJson] = SholawatUserDataCodec.encodeMajelisLists(
                existing.filterNot { it.id == listId },
            )
            val notes = SholawatUserDataCodec.decodeNotes(preferences[Keys.notesJson])
            if (notes.any { it.majelisId == listId }) {
                preferences[Keys.notesJson] = SholawatUserDataCodec.encodeNotes(
                    notes.map { note ->
                        if (note.majelisId == listId) note.copy(majelisId = null) else note
                    },
                )
            }
        }
    }

    suspend fun clearHistory() {
        dataStore.edit { preferences ->
            preferences.remove(Keys.historyJson)
        }
    }

    /** Ganti seluruh data pengguna Buku Sholawat (dipakai saat memulihkan cadangan lokal). */
    suspend fun replaceUserState(state: SholawatUserState) {
        val sanitized = SholawatUserDataCodec.decodeUserState(
            SholawatUserDataCodec.encodeUserState(state),
        )
        dataStore.edit { preferences ->
            preferences.writeUserState(sanitized)
        }
    }

    // ---------------------------------------------------------------------
    // Tag pribadi
    // ---------------------------------------------------------------------

    suspend fun addUserTag(rawName: String): Result<UserTag> {
        val name = SholawatUserDataCodec.normalizeTagName(rawName)
        if (name.isEmpty()) return Result.failure(IllegalArgumentException("Nama tag tidak valid."))
        var created: UserTag? = null
        var failure: Throwable? = null
        dataStore.edit { preferences ->
            created = null
            failure = null
            val tags = SholawatUserDataCodec.decodeUserTags(preferences[Keys.userTagsJson])
            when {
                tags.any { it.name == name } -> {
                    failure = IllegalArgumentException("Tag ${tagDisplayName(name)} sudah ada.")
                }
                tags.size >= SholawatUserDataCodec.MAX_USER_TAGS -> {
                    failure = IllegalStateException("Maksimal ${SholawatUserDataCodec.MAX_USER_TAGS} tag.")
                }
                else -> {
                    val tag = UserTag(id = newSholawatEntityId("tag"), name = name)
                    preferences[Keys.userTagsJson] = SholawatUserDataCodec.encodeUserTags(tags + tag)
                    created = tag
                }
            }
        }
        return created?.let { Result.success(it) }
            ?: Result.failure(failure ?: IllegalStateException("Gagal menyimpan tag."))
    }

    suspend fun renameUserTag(tagId: String, rawName: String): Result<Unit> {
        val name = SholawatUserDataCodec.normalizeTagName(rawName)
        if (name.isEmpty()) return Result.failure(IllegalArgumentException("Nama tag tidak valid."))
        var failure: Throwable? = null
        var renamed = false
        dataStore.edit { preferences ->
            failure = null
            renamed = false
            val tags = SholawatUserDataCodec.decodeUserTags(preferences[Keys.userTagsJson])
            val target = tags.firstOrNull { it.id == tagId }
            when {
                target == null -> failure = IllegalArgumentException("Tag tidak ditemukan.")
                tags.any { it.id != tagId && it.name == name } -> {
                    failure = IllegalArgumentException("Tag ${tagDisplayName(name)} sudah ada.")
                }
                else -> {
                    preferences[Keys.userTagsJson] = SholawatUserDataCodec.encodeUserTags(
                        tags.map { if (it.id == tagId) it.copy(name = name) else it },
                    )
                    renamed = true
                }
            }
        }
        return if (renamed) {
            Result.success(Unit)
        } else {
            Result.failure(failure ?: IllegalStateException("Gagal mengubah tag."))
        }
    }

    suspend fun deleteUserTag(tagId: String) {
        dataStore.edit { preferences ->
            val tags = SholawatUserDataCodec.decodeUserTags(preferences[Keys.userTagsJson])
            preferences[Keys.userTagsJson] = SholawatUserDataCodec.encodeUserTags(
                tags.filterNot { it.id == tagId },
            )
            val map = SholawatUserDataCodec.decodeReadingTags(preferences[Keys.readingTagsJson])
            val updated = map.mapValues { (_, ids) -> ids - tagId }.filterValues { it.isNotEmpty() }
            if (updated != map) {
                preferences[Keys.readingTagsJson] = SholawatUserDataCodec.encodeReadingTags(updated)
            }
        }
    }

    suspend fun setReadingTag(readingId: String, tagId: String, enabled: Boolean): Result<Unit> {
        if (readingId.isBlank()) return Result.failure(IllegalArgumentException("Bacaan tidak valid."))
        var failure: Throwable? = null
        var changed = false
        dataStore.edit { preferences ->
            failure = null
            changed = false
            val tags = SholawatUserDataCodec.decodeUserTags(preferences[Keys.userTagsJson])
            if (tags.none { it.id == tagId }) {
                failure = IllegalArgumentException("Tag tidak ditemukan.")
                return@edit
            }
            val map = SholawatUserDataCodec.decodeReadingTags(preferences[Keys.readingTagsJson]).toMutableMap()
            val current = map[readingId].orEmpty()
            when {
                enabled && tagId in current -> changed = true
                enabled && current.size >= SholawatUserDataCodec.MAX_TAGS_PER_READING -> {
                    failure = IllegalStateException(
                        "Maksimal ${SholawatUserDataCodec.MAX_TAGS_PER_READING} tag per bacaan.",
                    )
                }
                enabled -> {
                    map[readingId] = current + tagId
                    preferences[Keys.readingTagsJson] = SholawatUserDataCodec.encodeReadingTags(map)
                    changed = true
                }
                !enabled && tagId !in current -> changed = true
                else -> {
                    val next = current - tagId
                    if (next.isEmpty()) map.remove(readingId) else map[readingId] = next
                    preferences[Keys.readingTagsJson] = SholawatUserDataCodec.encodeReadingTags(map)
                    changed = true
                }
            }
        }
        return if (changed) {
            Result.success(Unit)
        } else {
            Result.failure(failure ?: IllegalStateException("Gagal menyimpan tag bacaan."))
        }
    }

    // ---------------------------------------------------------------------
    // Catatan pribadi
    // ---------------------------------------------------------------------

    suspend fun saveNote(note: SholawatNote): Result<SholawatNote> {
        val id = note.id.trim()
        if (id.isBlank()) return Result.failure(IllegalArgumentException("Catatan tidak valid."))
        val title = note.title.trim().take(SholawatUserDataCodec.MAX_NOTE_TITLE)
        if (title.isBlank()) return Result.failure(IllegalArgumentException("Judul catatan wajib diisi."))
        var saved: SholawatNote? = null
        dataStore.edit { preferences ->
            val lists = SholawatUserDataCodec.decodeMajelisLists(preferences[Keys.majelisJson])
            val wantedMajelis = note.majelisId?.trim()?.takeIf { it.isNotBlank() }
            val clean = SholawatNote(
                id = id,
                title = title,
                body = note.body.trim().take(SholawatUserDataCodec.MAX_NOTE_BODY),
                majelisId = wantedMajelis?.takeIf { wanted -> lists.any { it.id == wanted } },
                updatedAtEpochMs = note.updatedAtEpochMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
            )
            val existing = SholawatUserDataCodec.decodeNotes(preferences[Keys.notesJson])
                .filterNot { it.id == id }
            val updated = (existing + clean)
                .sortedByDescending { it.updatedAtEpochMs }
                .take(SholawatUserDataCodec.MAX_NOTES)
            preferences[Keys.notesJson] = SholawatUserDataCodec.encodeNotes(updated)
            saved = clean
        }
        return saved?.let { Result.success(it) }
            ?: Result.failure(IllegalStateException("Gagal menyimpan catatan."))
    }

    suspend fun deleteNote(noteId: String) {
        dataStore.edit { preferences ->
            val existing = SholawatUserDataCodec.decodeNotes(preferences[Keys.notesJson])
            preferences[Keys.notesJson] = SholawatUserDataCodec.encodeNotes(
                existing.filterNot { it.id == noteId },
            )
        }
    }

    // ---------------------------------------------------------------------
    // Konten kustom & alias judul
    // ---------------------------------------------------------------------

    suspend fun saveCustomReading(reading: SholawatCustomReading): Result<SholawatCustomReading> {
        val id = reading.id.trim()
        if (id.isBlank()) return Result.failure(IllegalArgumentException("Konten kustom tidak valid."))
        // Validasi + normalisasi (trim, batas panjang, wajib judul/teks, Latin non-Arab) di Rust.
        val normalized = SholawatNativeBridge.normalizeCustomReading(reading.toNativeInput())
            .getOrElse { error ->
                return Result.failure(
                    IllegalArgumentException(
                        error.message?.takeIf { it.isNotBlank() } ?: "Konten kustom tidak valid.",
                    ),
                )
            }
        val now = System.currentTimeMillis()
        val clean = reading.copy(
            id = id,
            title = normalized.title,
            jenis = normalized.jenis,
            primaryText = normalized.primaryText,
            latin = normalized.latin,
            translation = normalized.translation,
            createdAtEpochMs = reading.createdAtEpochMs.takeIf { it > 0L } ?: now,
            updatedAtEpochMs = reading.updatedAtEpochMs.takeIf { it > 0L } ?: now,
        )
        dataStore.edit { preferences ->
            val existing = SholawatUserDataCodec.decodeCustomReadings(preferences[Keys.customReadingsJson])
                .filterNot { it.id == id }
            val updated = (existing + clean)
                .sortedByDescending { it.updatedAtEpochMs }
                .take(SholawatUserDataCodec.MAX_CUSTOM_READINGS)
            preferences[Keys.customReadingsJson] = SholawatUserDataCodec.encodeCustomReadings(updated)
        }
        return Result.success(clean)
    }

    suspend fun deleteCustomReading(readingId: String) {
        if (readingId.isBlank()) return
        dataStore.edit { preferences ->
            val custom = SholawatUserDataCodec.decodeCustomReadings(preferences[Keys.customReadingsJson])
            if (custom.any { it.id == readingId }) {
                preferences[Keys.customReadingsJson] = SholawatUserDataCodec.encodeCustomReadings(
                    custom.filterNot { it.id == readingId },
                )
            }
            val favorites = preferences[Keys.favorites].orEmpty()
            if (readingId in favorites) {
                preferences[Keys.favorites] = favorites - readingId
            }
            val readingTags = SholawatUserDataCodec.decodeReadingTags(preferences[Keys.readingTagsJson])
            if (readingId in readingTags) {
                preferences[Keys.readingTagsJson] = SholawatUserDataCodec.encodeReadingTags(
                    readingTags - readingId,
                )
            }
            val edited = SholawatUserDataCodec.decodeEditedTitles(preferences[Keys.editedTitlesJson])
            if (readingId in edited) {
                preferences[Keys.editedTitlesJson] = SholawatUserDataCodec.encodeEditedTitles(
                    edited - readingId,
                )
            }
            val lists = SholawatUserDataCodec.decodeMajelisLists(preferences[Keys.majelisJson])
            if (lists.any { readingId in it.readingIds }) {
                preferences[Keys.majelisJson] = SholawatUserDataCodec.encodeMajelisLists(
                    lists.map { list ->
                        if (readingId in list.readingIds) {
                            list.copy(readingIds = list.readingIds.filterNot { it == readingId })
                        } else {
                            list
                        }
                    },
                )
            }
            val bookmarks = SholawatUserDataCodec.decodeBookmarks(preferences[Keys.bookmarksJson])
            if (bookmarks.any { it.readingId == readingId }) {
                preferences[Keys.bookmarksJson] = SholawatUserDataCodec.encodeBookmarks(
                    bookmarks.filterNot { it.readingId == readingId },
                )
            }
            val history = SholawatUserDataCodec.decodeHistory(preferences[Keys.historyJson])
            if (history.any { it.readingId == readingId }) {
                preferences[Keys.historyJson] = SholawatUserDataCodec.encodeHistory(
                    history.filterNot { it.readingId == readingId },
                )
            }
        }
    }

    suspend fun setEditedTitle(readingId: String, alias: String?) {
        val id = readingId.trim()
        if (id.isBlank()) return
        dataStore.edit { preferences ->
            val map = SholawatUserDataCodec.decodeEditedTitles(preferences[Keys.editedTitlesJson]).toMutableMap()
            val clean = alias?.trim()?.take(SholawatUserDataCodec.MAX_ALIAS_LENGTH)
            if (clean.isNullOrEmpty()) {
                if (map.remove(id) != null) {
                    preferences[Keys.editedTitlesJson] = SholawatUserDataCodec.encodeEditedTitles(map)
                }
            } else {
                if (id !in map && map.size >= SholawatUserDataCodec.MAX_ALIASES) return@edit
                map[id] = clean
                preferences[Keys.editedTitlesJson] = SholawatUserDataCodec.encodeEditedTitles(map)
            }
        }
    }

    companion object {
        const val CONTENT_ASSET_PATH = "sholawat/buku-sholawat-id-v1.json"
    }
}

private object Keys {
    val favorites = stringSetPreferencesKey("favorites")
    val bookmarksJson = stringPreferencesKey("bookmarks_json")
    val historyJson = stringPreferencesKey("history_json")
    val readerDisplayMode = stringPreferencesKey("reader_display_mode")
    val readerArabicSizeSp = intPreferencesKey("reader_arabic_size_sp")
    val readerLatinSizeSp = intPreferencesKey("reader_latin_size_sp")
    val readerKeepScreenOn = booleanPreferencesKey("reader_keep_screen_on")
    val readerArabicFont = stringPreferencesKey("reader_arabic_font")
    val readerLatinFont = stringPreferencesKey("reader_latin_font")
    val readerBoldArabic = booleanPreferencesKey("reader_bold_arabic")
    val readerBoldLatin = booleanPreferencesKey("reader_bold_latin")
    val readerBaitLayout = stringPreferencesKey("reader_bait_layout")
    val readerKashida = booleanPreferencesKey("reader_kashida")
    val majelisJson = stringPreferencesKey("majelis_lists_json")
    val userTagsJson = stringPreferencesKey("user_tags_json")
    val readingTagsJson = stringPreferencesKey("reading_tags_json")
    val notesJson = stringPreferencesKey("notes_json")
    val customReadingsJson = stringPreferencesKey("custom_readings_json")
    val editedTitlesJson = stringPreferencesKey("edited_titles_json")
}

private fun MutablePreferences.writeReaderPreferences(preferences: ReaderPreferences) {
    this[Keys.readerDisplayMode] = preferences.displayMode.name
    this[Keys.readerArabicSizeSp] = preferences.arabicSizeSp
    this[Keys.readerLatinSizeSp] = preferences.latinSizeSp
    this[Keys.readerKeepScreenOn] = preferences.keepScreenOn
    this[Keys.readerArabicFont] = preferences.arabicFont.name
    this[Keys.readerLatinFont] = preferences.latinFont.name
    this[Keys.readerBoldArabic] = preferences.boldArabic
    this[Keys.readerBoldLatin] = preferences.boldLatin
    this[Keys.readerBaitLayout] = preferences.baitLayout.name
    this[Keys.readerKashida] = preferences.kashida
}

private fun MutablePreferences.writeUserState(state: SholawatUserState) {
    this[Keys.favorites] = state.favorites
    this[Keys.bookmarksJson] = SholawatUserDataCodec.encodeBookmarks(state.bookmarks)
    this[Keys.historyJson] = SholawatUserDataCodec.encodeHistory(state.history)
    writeReaderPreferences(state.readerPreferences.normalized())
    this[Keys.majelisJson] = SholawatUserDataCodec.encodeMajelisLists(state.majelisLists)
    this[Keys.userTagsJson] = SholawatUserDataCodec.encodeUserTags(state.userTags)
    this[Keys.readingTagsJson] = SholawatUserDataCodec.encodeReadingTags(state.readingTags)
    this[Keys.notesJson] = SholawatUserDataCodec.encodeNotes(state.notes)
    this[Keys.customReadingsJson] = SholawatUserDataCodec.encodeCustomReadings(state.customReadings)
    this[Keys.editedTitlesJson] = SholawatUserDataCodec.encodeEditedTitles(state.editedTitles)
}

private fun Preferences.toReaderPreferences(): ReaderPreferences {
    val defaults = ReaderPreferences()
    return ReaderPreferences(
        displayMode = ReaderDisplayMode.entries.firstOrNull { it.name == this[Keys.readerDisplayMode] }
            ?: defaults.displayMode,
        arabicSizeSp = (this[Keys.readerArabicSizeSp] ?: defaults.arabicSizeSp)
            .coerceIn(ReaderPreferences.ARABIC_SIZE_RANGE),
        latinSizeSp = (this[Keys.readerLatinSizeSp] ?: defaults.latinSizeSp)
            .coerceIn(ReaderPreferences.LATIN_SIZE_RANGE),
        keepScreenOn = this[Keys.readerKeepScreenOn] ?: defaults.keepScreenOn,
        arabicFont = ArabicReaderFont.entries.firstOrNull { it.name == this[Keys.readerArabicFont] }
            ?: defaults.arabicFont,
        latinFont = LatinReaderFont.entries.firstOrNull { it.name == this[Keys.readerLatinFont] }
            ?: defaults.latinFont,
        boldArabic = this[Keys.readerBoldArabic] ?: defaults.boldArabic,
        boldLatin = this[Keys.readerBoldLatin] ?: defaults.boldLatin,
        baitLayout = BaitLayout.entries.firstOrNull { it.name == this[Keys.readerBaitLayout] }
            ?: defaults.baitLayout,
        kashida = this[Keys.readerKashida] ?: defaults.kashida,
    )
}

private fun Preferences.toUserState(): SholawatUserState {
    return SholawatUserState(
        favorites = this[Keys.favorites] ?: emptySet(),
        bookmarks = SholawatUserDataCodec.decodeBookmarks(this[Keys.bookmarksJson]),
        history = SholawatUserDataCodec.decodeHistory(this[Keys.historyJson]),
        readerPreferences = toReaderPreferences(),
        majelisLists = SholawatUserDataCodec.decodeMajelisLists(this[Keys.majelisJson]),
        userTags = SholawatUserDataCodec.decodeUserTags(this[Keys.userTagsJson]),
        readingTags = SholawatUserDataCodec.decodeReadingTags(this[Keys.readingTagsJson]),
        notes = SholawatUserDataCodec.decodeNotes(this[Keys.notesJson]),
        customReadings = SholawatUserDataCodec.decodeCustomReadings(this[Keys.customReadingsJson]),
        editedTitles = SholawatUserDataCodec.decodeEditedTitles(this[Keys.editedTitlesJson]),
    )
}
