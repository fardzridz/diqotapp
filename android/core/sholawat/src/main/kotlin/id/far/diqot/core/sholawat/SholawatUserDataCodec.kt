package id.far.diqot.core.sholawat

import id.far.diqot.core.nativebridge.SholawatJenis
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Codec JSON tunggal untuk data pengguna Buku Sholawat:
 * - potongan per field untuk DataStore (bookmarks, history, majelis/kumpulan, tag, catatan, konten kustom, alias);
 * - state utuh untuk backup/restore (`encodeUserState`, `decodeUserState`).
 * Data rusak/tidak dikenal diabaikan agar aplikasi tetap bisa dibuka.
 */
object SholawatUserDataCodec {
    const val MAX_HISTORY = 20
    const val MAX_BOOKMARKS = 60
    const val MAX_MAJELIS_LISTS = 20
    const val MAX_MAJELIS_NAME = 40
    const val MAX_MAJELIS_NOTE = 500
    const val MAX_USER_TAGS = 30
    const val MAX_TAG_NAME = 24
    const val MAX_TAGS_PER_READING = 8
    const val MAX_NOTES = 100
    const val MAX_NOTE_TITLE = 60
    const val MAX_NOTE_BODY = 2000
    const val MAX_CUSTOM_READINGS = 50
    const val MAX_CUSTOM_TITLE = 80
    const val MAX_CUSTOM_TEXT = 4000
    const val MAX_ALIASES = 200
    const val MAX_ALIAS_LENGTH = 60

    /** Normalisasi nama tag: tanpa #, huruf kecil, hanya a-z/0-9/tanda hubung, maks 24 karakter. */
    fun normalizeTagName(raw: String): String {
        val lowered = raw.trim().removePrefix("#").trim().lowercase(Locale.ROOT)
        val builder = StringBuilder()
        for (ch in lowered) {
            when {
                ch in 'a'..'z' || ch in '0'..'9' -> builder.append(ch)
                ch.isWhitespace() || ch == '_' || ch == '-' -> {
                    if (builder.isNotEmpty() && builder.last() != '-') builder.append('-')
                }
            }
        }
        return builder.toString().trim('-').take(MAX_TAG_NAME).trim('-')
    }

    fun encodeUserState(state: SholawatUserState): JSONObject = JSONObject().apply {
        put("favorites", JSONArray().apply { state.favorites.sorted().forEach { put(it) } })
        put("bookmarks", bookmarksToArray(state.bookmarks.take(MAX_BOOKMARKS)))
        put("history", historyToArray(state.history.take(MAX_HISTORY)))
        put("readerPreferences", readerPreferencesToJson(state.readerPreferences))
        put("majelisLists", majelisToArray(state.majelisLists.take(MAX_MAJELIS_LISTS)))
        put("userTags", userTagsToArray(state.userTags.take(MAX_USER_TAGS)))
        put("readingTags", readingTagsToJson(state.readingTags))
        put("notes", notesToArray(state.notes.take(MAX_NOTES)))
        put("customReadings", customReadingsToArray(state.customReadings.take(MAX_CUSTOM_READINGS)))
        put("editedTitles", editedTitlesToJson(state.editedTitles))
    }

    fun decodeUserState(json: JSONObject): SholawatUserState {
        val favorites = buildSet {
            val array = json.optJSONArray("favorites") ?: JSONArray()
            for (index in 0 until array.length()) {
                val id = array.optString(index)
                if (id.isNotBlank()) add(id)
            }
        }
        val majelisLists = majelisFromArray(json.optJSONArray("majelisLists")).take(MAX_MAJELIS_LISTS)
        val majelisIds = majelisLists.map { it.id }.toSet()
        val userTags = userTagsFromArray(json.optJSONArray("userTags")).take(MAX_USER_TAGS)
        val tagIds = userTags.map { it.id }.toSet()
        val readingTags = readingTagsFromObject(json.optJSONObject("readingTags"), tagIds)
        val notes = notesFromArray(json.optJSONArray("notes"))
            .map { note ->
                if (note.majelisId != null && note.majelisId !in majelisIds) {
                    note.copy(majelisId = null)
                } else {
                    note
                }
            }
            .take(MAX_NOTES)
        return SholawatUserState(
            favorites = favorites,
            bookmarks = bookmarksFromArray(json.optJSONArray("bookmarks")).take(MAX_BOOKMARKS),
            history = historyFromArray(json.optJSONArray("history")).take(MAX_HISTORY),
            readerPreferences = readerPreferencesFromJson(json.optJSONObject("readerPreferences")),
            majelisLists = majelisLists,
            userTags = userTags,
            readingTags = readingTags,
            notes = notes,
            customReadings = customFromArray(json.optJSONArray("customReadings")).take(MAX_CUSTOM_READINGS),
            editedTitles = editedTitlesFromObject(json.optJSONObject("editedTitles")),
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

    fun encodeUserTags(tags: List<UserTag>): String = userTagsToArray(tags).toString()

    fun decodeUserTags(raw: String?): List<UserTag> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { userTagsFromArray(JSONArray(raw)).take(MAX_USER_TAGS) }.getOrDefault(emptyList())
    }

    fun encodeReadingTags(map: Map<String, Set<String>>): String =
        readingTagsToJson(map).toString()

    fun decodeReadingTags(raw: String?): Map<String, Set<String>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching { readingTagsFromObject(JSONObject(raw), allowedTagIds = null) }.getOrDefault(emptyMap())
    }

    fun encodeNotes(notes: List<SholawatNote>): String =
        notesToArray(notes.take(MAX_NOTES)).toString()

    fun decodeNotes(raw: String?): List<SholawatNote> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { notesFromArray(JSONArray(raw)).take(MAX_NOTES) }.getOrDefault(emptyList())
    }

    fun encodeCustomReadings(readings: List<SholawatCustomReading>): String =
        customReadingsToArray(readings.take(MAX_CUSTOM_READINGS)).toString()

    fun decodeCustomReadings(raw: String?): List<SholawatCustomReading> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { customFromArray(JSONArray(raw)).take(MAX_CUSTOM_READINGS) }.getOrDefault(emptyList())
    }

    fun encodeEditedTitles(map: Map<String, String>): String =
        editedTitlesToJson(map).toString()

    fun decodeEditedTitles(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching { editedTitlesFromObject(JSONObject(raw)) }.getOrDefault(emptyMap())
    }

    // ---------------------------------------------------------------------
    // Bookmarks & history
    // ---------------------------------------------------------------------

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

    // ---------------------------------------------------------------------
    // Majelis / kumpulan
    // ---------------------------------------------------------------------

    private fun majelisToArray(lists: List<MajelisList>): JSONArray = JSONArray().apply {
        lists.forEach { list ->
            put(
                JSONObject().apply {
                    put("id", list.id)
                    put("name", list.name)
                    put("readingIds", JSONArray().apply { list.readingIds.forEach { put(it) } })
                    put("updatedAtEpochMs", list.updatedAtEpochMs)
                    put("note", list.note)
                }
            )
        }
    }

    private fun majelisFromArray(array: JSONArray?): List<MajelisList> {
        if (array == null) return emptyList()
        return buildList {
            val seenIds = HashSet<String>()
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optString("id").trim()
                val name = item.optString("name").trim().take(MAX_MAJELIS_NAME)
                if (id.isBlank() || name.isBlank() || !seenIds.add(id)) continue
                val idsArray = item.optJSONArray("readingIds") ?: JSONArray()
                val seenReadingIds = HashSet<String>()
                val readingIds = buildList {
                    for (idIndex in 0 until idsArray.length()) {
                        val readingId = idsArray.optString(idIndex)
                        if (readingId.isNotBlank() && seenReadingIds.add(readingId)) add(readingId)
                    }
                }
                add(
                    MajelisList(
                        id = id,
                        name = name,
                        readingIds = readingIds,
                        updatedAtEpochMs = item.optLong("updatedAtEpochMs", 0L),
                        note = item.optString("note").trim().take(MAX_MAJELIS_NOTE),
                    )
                )
            }
        }
    }

    // ---------------------------------------------------------------------
    // Tag pribadi
    // ---------------------------------------------------------------------

    private fun userTagsToArray(tags: List<UserTag>): JSONArray = JSONArray().apply {
        tags.forEach { tag ->
            put(
                JSONObject().apply {
                    put("id", tag.id)
                    put("name", tag.name)
                }
            )
        }
    }

    private fun userTagsFromArray(array: JSONArray?): List<UserTag> {
        if (array == null) return emptyList()
        return buildList {
            val seenIds = HashSet<String>()
            val seenNames = HashSet<String>()
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optString("id").trim()
                val name = normalizeTagName(item.optString("name"))
                if (id.isBlank() || name.isBlank()) continue
                if (!seenIds.add(id)) continue
                if (!seenNames.add(name)) continue
                add(UserTag(id = id, name = name))
                if (size >= MAX_USER_TAGS) break
            }
        }
    }

    private fun readingTagsToJson(map: Map<String, Set<String>>): JSONObject = JSONObject().apply {
        map.forEach { (readingId, tagIds) ->
            val clean = tagIds.filter { it.isNotBlank() }.distinct().sorted()
            if (readingId.isNotBlank() && clean.isNotEmpty()) {
                put(readingId, JSONArray().apply { clean.forEach { put(it) } })
            }
        }
    }

    private fun readingTagsFromObject(
        json: JSONObject?,
        allowedTagIds: Set<String>?,
    ): Map<String, Set<String>> {
        if (json == null) return emptyMap()
        val result = LinkedHashMap<String, Set<String>>()
        val keys = json.keys()
        while (keys.hasNext()) {
            val readingId = keys.next()
            if (readingId.isBlank()) continue
            val array = json.optJSONArray(readingId) ?: continue
            val tagIds = buildSet {
                for (index in 0 until array.length()) {
                    val tagId = array.optString(index)
                    if (tagId.isBlank()) continue
                    if (allowedTagIds != null && tagId !in allowedTagIds) continue
                    add(tagId)
                    if (size >= MAX_TAGS_PER_READING) break
                }
            }
            if (tagIds.isNotEmpty()) result[readingId] = tagIds
        }
        return result
    }

    // ---------------------------------------------------------------------
    // Catatan pribadi
    // ---------------------------------------------------------------------

    private fun notesToArray(notes: List<SholawatNote>): JSONArray = JSONArray().apply {
        notes.forEach { note ->
            put(
                JSONObject().apply {
                    put("id", note.id)
                    put("title", note.title)
                    put("body", note.body)
                    note.majelisId?.takeIf { it.isNotBlank() }?.let { put("majelisId", it) }
                    put("updatedAtEpochMs", note.updatedAtEpochMs)
                }
            )
        }
    }

    private fun notesFromArray(array: JSONArray?): List<SholawatNote> {
        if (array == null) return emptyList()
        return buildList {
            val seenIds = HashSet<String>()
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optString("id").trim()
                val title = item.optString("title").trim().take(MAX_NOTE_TITLE)
                if (id.isBlank() || title.isBlank() || !seenIds.add(id)) continue
                val majelisId = item.optString("majelisId").trim().takeIf { it.isNotBlank() }
                add(
                    SholawatNote(
                        id = id,
                        title = title,
                        body = item.optString("body").trim().take(MAX_NOTE_BODY),
                        majelisId = majelisId,
                        updatedAtEpochMs = item.optLong("updatedAtEpochMs", 0L),
                    )
                )
                if (size >= MAX_NOTES) break
            }
        }
    }

    // ---------------------------------------------------------------------
    // Konten kustom
    // ---------------------------------------------------------------------

    private fun customReadingsToArray(readings: List<SholawatCustomReading>): JSONArray = JSONArray().apply {
        readings.forEach { reading ->
            put(
                JSONObject().apply {
                    put("id", reading.id)
                    put("title", reading.title)
                    put("jenis", reading.jenis.name)
                    put("primaryText", reading.primaryText)
                    put("latin", reading.latin)
                    put("translation", reading.translation)
                    put("createdAtEpochMs", reading.createdAtEpochMs)
                    put("updatedAtEpochMs", reading.updatedAtEpochMs)
                }
            )
        }
    }

    private fun customFromArray(array: JSONArray?): List<SholawatCustomReading> {
        if (array == null) return emptyList()
        return buildList {
            val seenIds = HashSet<String>()
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optString("id").trim()
                val title = item.optString("title").trim().take(MAX_CUSTOM_TITLE)
                val primaryText = item.optString("primaryText").trim().take(MAX_CUSTOM_TEXT)
                if (id.isBlank() || title.isBlank() || primaryText.isBlank() || !seenIds.add(id)) continue
                val jenisRaw = item.optString("jenis")
                val jenis = SholawatJenis.entries.firstOrNull { it.name == jenisRaw } ?: SholawatJenis.Arab
                add(
                    SholawatCustomReading(
                        id = id,
                        title = title,
                        jenis = jenis,
                        primaryText = primaryText,
                        latin = item.optString("latin").trim().take(MAX_CUSTOM_TEXT),
                        translation = item.optString("translation").trim().take(MAX_CUSTOM_TEXT),
                        createdAtEpochMs = item.optLong("createdAtEpochMs", 0L),
                        updatedAtEpochMs = item.optLong("updatedAtEpochMs", 0L),
                    )
                )
                if (size >= MAX_CUSTOM_READINGS) break
            }
        }
    }

    // ---------------------------------------------------------------------
    // Alias judul
    // ---------------------------------------------------------------------

    private fun editedTitlesToJson(map: Map<String, String>): JSONObject = JSONObject().apply {
        map.entries
            .asSequence()
            .filter { it.key.isNotBlank() && it.value.isNotBlank() }
            .sortedBy { it.key }
            .take(MAX_ALIASES)
            .forEach { (readingId, alias) -> put(readingId, alias.trim().take(MAX_ALIAS_LENGTH)) }
    }

    private fun editedTitlesFromObject(json: JSONObject?): Map<String, String> {
        if (json == null) return emptyMap()
        val result = LinkedHashMap<String, String>()
        val keys = json.keys()
        while (keys.hasNext()) {
            val readingId = keys.next()
            if (readingId.isBlank()) continue
            val alias = json.optString(readingId).trim().take(MAX_ALIAS_LENGTH)
            if (alias.isBlank()) continue
            result[readingId] = alias
            if (result.size >= MAX_ALIASES) break
        }
        return result
    }

    // ---------------------------------------------------------------------
    // Preferensi baca
    // ---------------------------------------------------------------------

    private fun readerPreferencesToJson(preferences: ReaderPreferences): JSONObject = JSONObject().apply {
        put("displayMode", preferences.displayMode.name)
        put("arabicSizeSp", preferences.arabicSizeSp)
        put("latinSizeSp", preferences.latinSizeSp)
        put("keepScreenOn", preferences.keepScreenOn)
        put("arabicFont", preferences.arabicFont.name)
        put("latinFont", preferences.latinFont.name)
        put("boldArabic", preferences.boldArabic)
        put("boldLatin", preferences.boldLatin)
        put("baitLayout", preferences.baitLayout.name)
        put("kashida", preferences.kashida)
    }

    private fun readerPreferencesFromJson(json: JSONObject?): ReaderPreferences {
        val defaults = ReaderPreferences()
        if (json == null) return defaults
        return ReaderPreferences(
            displayMode = ReaderDisplayMode.entries.firstOrNull { it.name == json.optString("displayMode") }
                ?: defaults.displayMode,
            arabicSizeSp = json.optInt("arabicSizeSp", defaults.arabicSizeSp),
            latinSizeSp = json.optInt("latinSizeSp", defaults.latinSizeSp),
            keepScreenOn = json.optBoolean("keepScreenOn", defaults.keepScreenOn),
            arabicFont = ArabicReaderFont.entries.firstOrNull { it.name == json.optString("arabicFont") }
                ?: defaults.arabicFont,
            latinFont = LatinReaderFont.entries.firstOrNull { it.name == json.optString("latinFont") }
                ?: defaults.latinFont,
            boldArabic = json.optBoolean("boldArabic", defaults.boldArabic),
            boldLatin = json.optBoolean("boldLatin", defaults.boldLatin),
            baitLayout = BaitLayout.entries.firstOrNull { it.name == json.optString("baitLayout") }
                ?: defaults.baitLayout,
            kashida = json.optBoolean("kashida", defaults.kashida),
        ).normalized()
    }
}
