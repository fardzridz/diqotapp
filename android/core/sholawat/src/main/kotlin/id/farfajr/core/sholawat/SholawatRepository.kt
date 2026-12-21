package id.farfajr.core.sholawat

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import id.farfajr.core.nativebridge.SholawatNativeBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.sholawatDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "far_fajr_sholawat",
)

/**
 * Sumber data Buku Sholawat:
 * - katalog & pencarian: paket konten offline yang di-parse Rust core via UniFFI;
 * - data pengguna (favorit, bookmark, riwayat, preferensi baca, daftar majelis): DataStore lokal.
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
            preferences[Keys.readerDisplayMode] = updated.displayMode.name
            preferences[Keys.readerArabicSizeSp] = updated.arabicSizeSp
            preferences[Keys.readerLatinSizeSp] = updated.latinSizeSp
            preferences[Keys.readerAutoScrollSpeed] = updated.autoScrollSpeed
            preferences[Keys.readerKeepScreenOn] = updated.keepScreenOn
        }
    }

    suspend fun saveMajelisList(list: MajelisList) {
        dataStore.edit { preferences ->
            val existing = SholawatUserDataCodec.decodeMajelisLists(preferences[Keys.majelisJson])
            val updated = (existing.filterNot { it.id == list.id } + list)
                .sortedByDescending { it.updatedAtEpochMs }
                .take(SholawatUserDataCodec.MAX_MAJELIS_LISTS)
            preferences[Keys.majelisJson] = SholawatUserDataCodec.encodeMajelisLists(updated)
        }
    }

    suspend fun deleteMajelisList(listId: String) {
        dataStore.edit { preferences ->
            val existing = SholawatUserDataCodec.decodeMajelisLists(preferences[Keys.majelisJson])
            preferences[Keys.majelisJson] = SholawatUserDataCodec.encodeMajelisLists(
                existing.filterNot { it.id == listId }
            )
        }
    }

    suspend fun clearHistory() {
        dataStore.edit { preferences ->
            preferences.remove(Keys.historyJson)
        }
    }

    /** Ganti seluruh data pengguna Buku Sholawat (dipakai saat memulihkan cadangan lokal). */
    suspend fun replaceUserState(state: SholawatUserState) {
        dataStore.edit { preferences ->
            preferences[Keys.favorites] = state.favorites
            preferences[Keys.bookmarksJson] = SholawatUserDataCodec.encodeBookmarks(state.bookmarks.take(SholawatUserDataCodec.MAX_BOOKMARKS))
            preferences[Keys.historyJson] = SholawatUserDataCodec.encodeHistory(state.history.take(SholawatUserDataCodec.MAX_HISTORY))
            val prefs = state.readerPreferences.normalized()
            preferences[Keys.readerDisplayMode] = prefs.displayMode.name
            preferences[Keys.readerArabicSizeSp] = prefs.arabicSizeSp
            preferences[Keys.readerLatinSizeSp] = prefs.latinSizeSp
            preferences[Keys.readerAutoScrollSpeed] = prefs.autoScrollSpeed
            preferences[Keys.readerKeepScreenOn] = prefs.keepScreenOn
            preferences[Keys.majelisJson] = SholawatUserDataCodec.encodeMajelisLists(
                state.majelisLists.sortedByDescending { it.updatedAtEpochMs }.take(SholawatUserDataCodec.MAX_MAJELIS_LISTS)
            )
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
    val readerAutoScrollSpeed = floatPreferencesKey("reader_auto_scroll_speed")
    val readerKeepScreenOn = booleanPreferencesKey("reader_keep_screen_on")
    val majelisJson = stringPreferencesKey("majelis_lists_json")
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
        autoScrollSpeed = (this[Keys.readerAutoScrollSpeed] ?: defaults.autoScrollSpeed)
            .coerceIn(ReaderPreferences.AUTO_SCROLL_SPEED_RANGE),
        keepScreenOn = this[Keys.readerKeepScreenOn] ?: defaults.keepScreenOn,
    )
}

private fun Preferences.toUserState(): SholawatUserState {
    return SholawatUserState(
        favorites = this[Keys.favorites] ?: emptySet(),
        bookmarks = SholawatUserDataCodec.decodeBookmarks(this[Keys.bookmarksJson]),
        history = SholawatUserDataCodec.decodeHistory(this[Keys.historyJson]),
        readerPreferences = toReaderPreferences(),
        majelisLists = SholawatUserDataCodec.decodeMajelisLists(this[Keys.majelisJson]),
    )
}
