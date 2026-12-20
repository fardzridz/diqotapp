package id.farfajr.core.sholawat

import org.json.JSONArray
import org.json.JSONObject

/**
 * Codec JSON untuk data pengguna Buku Sholawat di DataStore.
 * Data rusak/tidak dikenal diabaikan agar aplikasi tetap bisa dibuka.
 */
internal object SholawatUserDataCodec {
    fun encodeBookmarks(bookmarks: List<SholawatBookmark>): String {
        val array = JSONArray()
        bookmarks.forEach { bookmark ->
            array.put(
                JSONObject().apply {
                    put("readingId", bookmark.readingId)
                    put("passageIndex", bookmark.passageIndex)
                    put("sectionTitle", bookmark.sectionTitle)
                    put("preview", bookmark.preview)
                    put("createdAtEpochMs", bookmark.createdAtEpochMs)
                }
            )
        }
        return array.toString()
    }

    fun decodeBookmarks(raw: String?): List<SholawatBookmark> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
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
        }.getOrDefault(emptyList())
    }

    fun encodeHistory(history: List<SholawatHistoryEntry>): String {
        val array = JSONArray()
        history.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("readingId", entry.readingId)
                    put("lastOpenedAtEpochMs", entry.lastOpenedAtEpochMs)
                }
            )
        }
        return array.toString()
    }

    fun decodeHistory(raw: String?): List<SholawatHistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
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
        }.getOrDefault(emptyList())
    }

    fun encodeMajelisLists(lists: List<MajelisList>): String {
        val array = JSONArray()
        lists.forEach { list ->
            val ids = JSONArray()
            list.readingIds.forEach { ids.put(it) }
            array.put(
                JSONObject().apply {
                    put("id", list.id)
                    put("name", list.name)
                    put("readingIds", ids)
                    put("updatedAtEpochMs", list.updatedAtEpochMs)
                }
            )
        }
        return array.toString()
    }

    fun decodeMajelisLists(raw: String?): List<MajelisList> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val id = item.optString("id")
                    val name = item.optString("name")
                    if (id.isBlank() || name.isBlank()) continue
                    val idsArray = item.optJSONArray("readingIds") ?: JSONArray()
                    val ids = buildList {
                        for (idIndex in 0 until idsArray.length()) {
                            val readingId = idsArray.optString(idIndex)
                            if (readingId.isNotBlank()) add(readingId)
                        }
                    }
                    add(
                        MajelisList(
                            id = id,
                            name = name,
                            readingIds = ids,
                            updatedAtEpochMs = item.optLong("updatedAtEpochMs", 0L),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
