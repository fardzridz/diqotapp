package id.farfajr.core.sholawat

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class SholawatUserDataCodecTest {
    private fun sampleState() = SholawatUserState(
        favorites = setOf("burdah", "ibrahimiyah"),
        bookmarks = listOf(
            SholawatBookmark(
                readingId = "ibrahimiyah",
                passageIndex = 2,
                sectionTitle = "Bagian 1",
                preview = "Ya Nabi salam...",
                createdAtEpochMs = 1_700_000_000_000L,
            ),
        ),
        history = listOf(SholawatHistoryEntry("burdah", 1_700_000_111_000L)),
        readerPreferences = ReaderPreferences(
            displayMode = ReaderDisplayMode.ArabLatin,
            arabicSizeSp = 34,
            latinSizeSp = 18,
            autoScrollSpeed = 1.5f,
            keepScreenOn = true,
        ),
        majelisLists = listOf(
            MajelisList(
                id = "majelis-1",
                name = "Majelis Rutin",
                readingIds = listOf("ibrahimiyah", "burdah"),
                updatedAtEpochMs = 1_700_000_222_000L,
            ),
        ),
    )

    @Test
    fun userStateRoundTripsThroughJson() {
        val original = sampleState()
        val decoded = SholawatUserDataCodec.decodeUserState(SholawatUserDataCodec.encodeUserState(original))
        assertEquals(original, decoded)
    }

    @Test
    fun encodedStateContainsExpectedFields() {
        val json = SholawatUserDataCodec.encodeUserState(sampleState())
        assertEquals(2, json.getJSONArray("favorites").length())
        assertEquals(1, json.getJSONArray("bookmarks").length())
        assertEquals(1, json.getJSONArray("history").length())
        assertEquals("ArabLatin", json.getJSONObject("readerPreferences").getString("displayMode"))
        assertEquals(1, json.getJSONArray("majelisLists").length())
    }

    @Test
    fun fieldEncodersRoundTrip() {
        val state = sampleState()
        assertEquals(state.bookmarks, SholawatUserDataCodec.decodeBookmarks(SholawatUserDataCodec.encodeBookmarks(state.bookmarks)))
        assertEquals(state.history, SholawatUserDataCodec.decodeHistory(SholawatUserDataCodec.encodeHistory(state.history)))
        assertEquals(state.majelisLists, SholawatUserDataCodec.decodeMajelisLists(SholawatUserDataCodec.encodeMajelisLists(state.majelisLists)))
    }

    @Test
    fun malformedJsonFallsBackToEmpty() {
        assertEquals(emptyList<SholawatBookmark>(), SholawatUserDataCodec.decodeBookmarks("{bukan json"))
        assertEquals(emptyList<SholawatHistoryEntry>(), SholawatUserDataCodec.decodeHistory("{}"))
        assertEquals(emptyList<MajelisList>(), SholawatUserDataCodec.decodeMajelisLists("["))
        assertEquals(emptyList<SholawatBookmark>(), SholawatUserDataCodec.decodeBookmarks(null))
    }

    @Test
    fun decodeUserStateIgnoresInvalidEntriesAndNormalizesPreferences() {
        val json = JSONObject().apply {
            put("favorites", JSONArray().put("ok").put("").put("   "))
            put(
                "bookmarks",
                JSONArray()
                    .put(JSONObject().put("readingId", "r1").put("passageIndex", -1))
                    .put(JSONObject().put("readingId", "").put("passageIndex", 1))
                    .put(JSONObject().put("readingId", "r2").put("passageIndex", 3)),
            )
            put("history", JSONArray().put(JSONObject().put("readingId", " ")))
            put(
                "readerPreferences",
                JSONObject()
                    .put("displayMode", "Tidak Ada")
                    .put("arabicSizeSp", 999)
                    .put("latinSizeSp", 1)
                    .put("autoScrollSpeed", 9.0)
                    .put("keepScreenOn", true),
            )
            put("majelisLists", "bukan-array")
        }
        val decoded = SholawatUserDataCodec.decodeUserState(json)
        assertEquals(setOf("ok"), decoded.favorites)
        assertEquals(listOf("r2"), decoded.bookmarks.map { it.readingId })
        assertEquals(3, decoded.bookmarks.single().passageIndex)
        assertEquals(emptyList<SholawatHistoryEntry>(), decoded.history)
        assertEquals(ReaderDisplayMode.Lengkap, decoded.readerPreferences.displayMode)
        assertEquals(48, decoded.readerPreferences.arabicSizeSp)
        assertEquals(14, decoded.readerPreferences.latinSizeSp)
        assertEquals(3.0f, decoded.readerPreferences.autoScrollSpeed, 0.0f)
        assertEquals(true, decoded.readerPreferences.keepScreenOn)
        assertEquals(emptyList<MajelisList>(), decoded.majelisLists)
    }

    @Test
    fun decodeUserStateAppliesListLimits() {
        val bookmarks = List(80) { SholawatBookmark("r$it", it, "", "", it.toLong()) }
        val history = List(30) { SholawatHistoryEntry("r$it", it.toLong()) }
        val lists = List(25) { MajelisList("m$it", "M$it", listOf("r"), it.toLong()) }
        val decoded = SholawatUserDataCodec.decodeUserState(
            SholawatUserDataCodec.encodeUserState(
                SholawatUserState(bookmarks = bookmarks, history = history, majelisLists = lists),
            )
        )
        assertEquals(SholawatUserDataCodec.MAX_BOOKMARKS, decoded.bookmarks.size)
        assertEquals(SholawatUserDataCodec.MAX_HISTORY, decoded.history.size)
        assertEquals(SholawatUserDataCodec.MAX_MAJELIS_LISTS, decoded.majelisLists.size)
    }

    @Test
    fun emptyStateRoundTripsAsDefaults() {
        assertEquals(SholawatUserState(), SholawatUserDataCodec.decodeUserState(JSONObject()))
        assertEquals(
            SholawatUserState(),
            SholawatUserDataCodec.decodeUserState(SholawatUserDataCodec.encodeUserState(SholawatUserState())),
        )
    }
}
