package id.farfajr.core.sholawat

import org.json.JSONArray
import org.json.JSONObject

/**
 * Codec JSON tunggal untuk data pengguna Buku Sholawat:
 * - potongan per field untuk DataStore (`encodeBookmarks`, `encodeHistory`, `encodeMajelisLists`);
 * - state utuh untuk backup/restore (`encodeUserState`, `decodeUserState`).
 * Data rusak/tidak dikenal diabaikan agar aplikasi tetap bisa dibuka.
 */
object SholawatUserDataCodec {
    const val MAX_HISTORY = 20
    const val MAX_BOOKMARKS = 60
    const val MAX_MAJELIS_LISTS = 20

    fun encodeUserState(state: SholawatUserState): JSONObject = JSONObject().apply {
        put("favorites", JSONArray().apply { state.favorites.sorted().forEach { put(it) } })
        put("bookmarks", bookmarksToArray(state.bookmarks.take(MAX_BOOKMARKS)))
        put("history", historyToArray(state.history.take(MAX_HISTORY)))
        put("readerPreferences", readerPreferencesToJson(state.readerPreferences))
        put("majelisLists", majelisToArray(state.majelisLists.take(MAX_MAJELIS_LISTS)))
    }

    fun decodeUserState(json: JSONObject): SholawatUserState {
        val favorites = buildSet {
            val array = json.optJSONArray("favorites") ?: JSONArray()
            for (index in 0 until array.length()) {
                val id = array.optString(index)
                if (id.isNotBlank()) add(id)
            }
        }
        return SholawatUserState(
            favorites = favorites,
            bookmarks = bookmarksFromArray(json.optJSONArray("bookmarks")).take(MAX_BOOKMARKS),
            history = historyFromArray(json.optJSONArray("history")).take(MAX_HISTORY),
            readerPreferences = readerPreferencesFromJson(json.optJSONObject("readerPreferences")),
            majelisLists = majelisFromArray(json.optJSONArray("majelisLists")).take(MAX_MAJELIS_LISTS),
        )
    }

    fun encodeBookmarks(bookmarks: List<SholawatBookmark>): String =
        bookmarksToArray(bookmarks).toString()

    fun decodeBookmarks(raw: String?): List<SholawatBookmark> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { bookmarksFromArray(JSONArray(raw)) }.getOrDefault(emptyList())
    }

    fun encodeHistory(history: List<SholawatHistoryEntry>): String =
        historyToArray(history).toString()

    fun decodeHistory(raw: String?): List<SholawatHistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { historyFromArray(JSONArray(raw)) }.getOrDefault(emptyList())
    }

    fun encodeMajelisLists(lists: List<MajelisList>): String =
        majelisToArray(lists).toString()

    fun decodeMajelisLists(raw: String?): List<MajelisList> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { majelisFromArray(JSONArray(raw)) }.getOrDefault(emptyList())
    }

    private fun bookmarksToArray(bookmarks: List<SholawatBookmark>): JSONArray = JSONArray().apply {
        bookmarks.forEach { bookmark ->
            put(
                JSONObject().apply {
                    put("readingId", bookmark.readingId)
                    put("passageIndex", bookmark.passageIndex)
                    put("sectionTitle", bookmark.sectionTitle)
                    put("preview", bookmark.preview)
                    put("createdAtEpochMs", bookmark.createdAtEpochMs)
                }
            )
        }
    }

    private fun bookmarksFromArray(array: JSONArray?): List<SholawatBookmark> {
        if (array == null) return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val readingId = item.optString("readingId")
                if (readingId.isBlank()) continue
                val passageIndex = item.optInt("passageIndex", -1)
                if (passageIndex < 0) continue
                add(
                    SholawatBookmark(
                        readingId = readingId,
                        passageIndex = passageIndex,
                        sectionTitle = item.optString("sectionTitle"),
                        preview = item.optString("preview"),
                        createdAtEpochMs = item.optLong("createdAtEpochMs", 0L),
                    )
                )
            }
        }
    }

    private fun historyToArray(history: List<SholawatHistoryEntry>): JSONArray = JSONArray().apply {
        history.forEach { entry ->
            put(
                JSONObject().apply {
                    put("readingId", entry.readingId)
                    put("lastOpenedAtEpochMs", entry.lastOpenedAtEpochMs)
                }
            )
        }
    }

    private fun historyFromArray(array: JSONArray?): List<SholawatHistoryEntry> {
        if (array == null) return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val readingId = item.optString("readingId")
                if (readingId.isBlank()) continue
                add(
                    SholawatHistoryEntry(
                        readingId = readingId,
                        lastOpenedAtEpochMs = item.optLong("lastOpenedAtEpochMs", 0L),
                    )
                )
            }
        }
    }

    private fun majelisToArray(lists: List<MajelisList>): JSONArray = JSONArray().apply {
        lists.forEach { list ->
            put(
                JSONObject().apply {
                    put("id", list.id)
                    put("name", list.name)
                    put("readingIds", JSONArray().apply { list.readingIds.forEach { put(it) } })
                    put("updatedAtEpochMs", list.updatedAtEpochMs)
                }
            )
        }
    }

    private fun majelisFromArray(array: JSONArray?): List<MajelisList> {
        if (array == null) return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optString("id")
                val name = item.optString("name")
                if (id.isBlank() || name.isBlank()) continue
                val idsArray = item.optJSONArray("readingIds") ?: JSONArray()
                val readingIds = buildList {
                    for (idIndex in 0 until idsArray.length()) {
                        val readingId = idsArray.optString(idIndex)
                        if (readingId.isNotBlank()) add(readingId)
                    }
                }
                add(
                    MajelisList(
                        id = id,
                        name = name,
                        readingIds = readingIds,
                        updatedAtEpochMs = item.optLong("updatedAtEpochMs", 0L),
                    )
                )
            }
        }
    }

    private fun readerPreferencesToJson(preferences: ReaderPreferences): JSONObject = JSONObject().apply {
        put("displayMode", preferences.displayMode.name)
        put("arabicSizeSp", preferences.arabicSizeSp)
        put("latinSizeSp", preferences.latinSizeSp)
        put("autoScrollSpeed", preferences.autoScrollSpeed.toDouble())
        put("keepScreenOn", preferences.keepScreenOn)
    }

    private fun readerPreferencesFromJson(json: JSONObject?): ReaderPreferences {
        val defaults = ReaderPreferences()
        if (json == null) return defaults
        return ReaderPreferences(
            displayMode = ReaderDisplayMode.entries.firstOrNull { it.name == json.optString("displayMode") }
                ?: defaults.displayMode,
            arabicSizeSp = json.optInt("arabicSizeSp", defaults.arabicSizeSp),
            latinSizeSp = json.optInt("latinSizeSp", defaults.latinSizeSp),
            autoScrollSpeed = json.optDouble("autoScrollSpeed", defaults.autoScrollSpeed.toDouble()).toFloat(),
            keepScreenOn = json.optBoolean("keepScreenOn", defaults.keepScreenOn),
        ).normalized()
    }
}
