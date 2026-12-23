package id.far.diqot.core.sholawat

import id.far.diqot.core.nativebridge.SholawatJenis
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
            keepScreenOn = true,
            arabicFont = ArabicReaderFont.Amiri,
            latinFont = LatinReaderFont.PlusJakartaSans,
            boldArabic = true,
            boldLatin = true,
            baitLayout = BaitLayout.Stacked,
            kashida = true,
        ),
        majelisLists = listOf(
            MajelisList(
                id = "majelis-1",
                name = "Kumpulan Rutin",
                readingIds = listOf("ibrahimiyah", "burdah"),
                updatedAtEpochMs = 1_700_000_222_000L,
                note = "Dibaca malam Jumat",
            ),
        ),
        userTags = listOf(UserTag("tag-1", "sering-dibaca"), UserTag("tag-2", "koplo")),
        readingTags = mapOf(
            "ibrahimiyah" to setOf("tag-1"),
            "burdah" to setOf("tag-1", "tag-2"),
        ),
        notes = listOf(
            SholawatNote("note-1", "Catatan rutin", "Isi catatan", "majelis-1", 1_700_000_333_000L),
            SholawatNote("note-2", "Catatan lepas", "", null, 1_700_000_444_000L),
        ),
        customReadings = listOf(
            SholawatCustomReading(
                id = "custom-1",
                title = "Sholawat Kustom",
                jenis = SholawatJenis.Arab,
                primaryText = "اَللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ",
                latin = "Allahumma shalli 'ala Muhammad",
                translation = "Ya Allah, berilah sholawat kepada Nabi Muhammad.",
                createdAtEpochMs = 1_700_000_555_000L,
                updatedAtEpochMs = 1_700_000_666_000L,
            ),
            SholawatCustomReading(
                id = "custom-2",
                title = "Lirik Lokal",
                jenis = SholawatJenis.Lokal,
                primaryText = "Sholawat badar...",
                createdAtEpochMs = 1_700_000_777_000L,
                updatedAtEpochMs = 1_700_000_777_000L,
            ),
        ),
        editedTitles = mapOf("ibrahimiyah" to "Ibrahimiyah Pagi"),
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
        val prefs = json.getJSONObject("readerPreferences")
        assertEquals("ArabLatin", prefs.getString("displayMode"))
        assertEquals("Amiri", prefs.getString("arabicFont"))
        assertEquals("PlusJakartaSans", prefs.getString("latinFont"))
        assertTrue(prefs.getBoolean("boldArabic"))
        assertTrue(prefs.getBoolean("boldLatin"))
        assertEquals("Stacked", prefs.getString("baitLayout"))
        assertTrue(prefs.getBoolean("kashida"))
        assertFalse(prefs.has("autoScrollSpeed"))
        assertEquals("Dibaca malam Jumat", json.getJSONArray("majelisLists").getJSONObject(0).getString("note"))
        assertEquals(2, json.getJSONArray("userTags").length())
        assertEquals(2, json.getJSONObject("readingTags").length())
        assertEquals(2, json.getJSONArray("notes").length())
        assertEquals(2, json.getJSONArray("customReadings").length())
        assertEquals("Ibrahimiyah Pagi", json.getJSONObject("editedTitles").getString("ibrahimiyah"))
    }

    @Test
    fun readerPreferencesRoundTripWithScheherazadeAndKashida() {
        val prefs = ReaderPreferences(
            displayMode = ReaderDisplayMode.ArabLatin,
            arabicSizeSp = 32,
            latinSizeSp = 16,
            keepScreenOn = false,
            arabicFont = ArabicReaderFont.ScheherazadeNew,
            latinFont = LatinReaderFont.PlusJakartaSans,
            boldArabic = true,
            boldLatin = false,
            baitLayout = BaitLayout.TwoColumn,
            kashida = true,
        )
        val encoded = SholawatUserDataCodec.encodeUserState(SholawatUserState(readerPreferences = prefs))
        val decoded = SholawatUserDataCodec.decodeUserState(encoded).readerPreferences
        assertEquals(prefs, decoded)
    }

    @Test
    fun fieldEncodersRoundTrip() {
        val state = sampleState()
        assertEquals(state.bookmarks, SholawatUserDataCodec.decodeBookmarks(SholawatUserDataCodec.encodeBookmarks(state.bookmarks)))
        assertEquals(state.history, SholawatUserDataCodec.decodeHistory(SholawatUserDataCodec.encodeHistory(state.history)))
        assertEquals(state.majelisLists, SholawatUserDataCodec.decodeMajelisLists(SholawatUserDataCodec.encodeMajelisLists(state.majelisLists)))
        assertEquals(state.userTags, SholawatUserDataCodec.decodeUserTags(SholawatUserDataCodec.encodeUserTags(state.userTags)))
        assertEquals(state.readingTags, SholawatUserDataCodec.decodeReadingTags(SholawatUserDataCodec.encodeReadingTags(state.readingTags)))
        assertEquals(state.notes, SholawatUserDataCodec.decodeNotes(SholawatUserDataCodec.encodeNotes(state.notes)))
        assertEquals(
            state.customReadings,
            SholawatUserDataCodec.decodeCustomReadings(SholawatUserDataCodec.encodeCustomReadings(state.customReadings)),
        )
        assertEquals(
            state.editedTitles,
            SholawatUserDataCodec.decodeEditedTitles(SholawatUserDataCodec.encodeEditedTitles(state.editedTitles)),
        )
    }

    @Test
    fun normalizeTagNameSanitizesInput() {
        assertEquals("sering-dibaca", SholawatUserDataCodec.normalizeTagName("  #Sering Dibaca "))
        assertEquals("koplo", SholawatUserDataCodec.normalizeTagName("##Koplo!!"))
        assertEquals("a-b", SholawatUserDataCodec.normalizeTagName("a__b"))
        assertEquals("abc", SholawatUserDataCodec.normalizeTagName("  ABC  "))
        assertEquals("", SholawatUserDataCodec.normalizeTagName("#"))
        assertEquals("", SholawatUserDataCodec.normalizeTagName("!!!  "))
        assertEquals(
            SholawatUserDataCodec.MAX_TAG_NAME,
            SholawatUserDataCodec.normalizeTagName("a".repeat(40)).length,
        )
    }

    @Test
    fun malformedJsonFallsBackToEmpty() {
        assertEquals(emptyList<SholawatBookmark>(), SholawatUserDataCodec.decodeBookmarks("{bukan json"))
        assertEquals(emptyList<SholawatHistoryEntry>(), SholawatUserDataCodec.decodeHistory("{}"))
        assertEquals(emptyList<MajelisList>(), SholawatUserDataCodec.decodeMajelisLists("["))
        assertEquals(emptyList<SholawatBookmark>(), SholawatUserDataCodec.decodeBookmarks(null))
        assertEquals(emptyList<UserTag>(), SholawatUserDataCodec.decodeUserTags("{"))
        assertEquals(emptyMap<String, Set<String>>(), SholawatUserDataCodec.decodeReadingTags("["))
        assertEquals(emptyList<SholawatNote>(), SholawatUserDataCodec.decodeNotes("bukan json"))
        assertEquals(emptyList<SholawatCustomReading>(), SholawatUserDataCodec.decodeCustomReadings(null))
        assertEquals(emptyMap<String, String>(), SholawatUserDataCodec.decodeEditedTitles("[1]"))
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
                    .put("keepScreenOn", true)
                    .put("arabicFont", "Tidak Ada")
                    .put("latinFont", "Tidak Ada")
                    .put("boldArabic", true),
            )
            put("majelisLists", "bukan-array")
            put(
                "userTags",
                JSONArray()
                    .put(JSONObject().put("id", "t1").put("name", "#Sering Dibaca"))
                    .put(JSONObject().put("id", "t1").put("name", "duplikat-id"))
                    .put(JSONObject().put("id", "t2").put("name", "sering-dibaca"))
                    .put(JSONObject().put("id", "").put("name", "tanpa-id"))
                    .put(JSONObject().put("id", "t3").put("name", "!!!")),
            )
            put(
                "readingTags",
                JSONObject()
                    .put("r1", JSONArray().put("t1").put("tidak-ada").put("t1"))
                    .put("r2", JSONArray())
                    .put(" ", JSONArray().put("t1")),
            )
            put(
                "notes",
                JSONArray()
                    .put(JSONObject().put("id", "n1").put("title", "Catatan").put("body", "Isi").put("majelisId", "majelis-hilang"))
                    .put(JSONObject().put("id", "n2").put("title", "   "))
                    .put(JSONObject().put("id", "").put("title", "Tanpa id")),
            )
            put(
                "customReadings",
                JSONArray()
                    .put(JSONObject().put("id", "c1").put("title", "Kustom").put("jenis", "Tidak Ada").put("primaryText", "Teks"))
                    .put(JSONObject().put("id", "c2").put("title", "   ").put("primaryText", "Teks"))
                    .put(JSONObject().put("id", "c3").put("title", "Tanpa teks").put("primaryText", "  ")),
            )
            put(
                "editedTitles",
                JSONObject()
                    .put("r1", "  Alias  ")
                    .put("r2", "   ")
                    .put(" ", "abaikan"),
            )
        }
        val decoded = SholawatUserDataCodec.decodeUserState(json)
        assertEquals(setOf("ok"), decoded.favorites)
        assertEquals(listOf("r2"), decoded.bookmarks.map { it.readingId })
        assertEquals(3, decoded.bookmarks.single().passageIndex)
        assertEquals(emptyList<SholawatHistoryEntry>(), decoded.history)
        assertEquals(ReaderDisplayMode.Lengkap, decoded.readerPreferences.displayMode)
        assertEquals(48, decoded.readerPreferences.arabicSizeSp)
        assertEquals(14, decoded.readerPreferences.latinSizeSp)
        assertTrue(decoded.readerPreferences.keepScreenOn)
        assertEquals(ArabicReaderFont.Amiri, decoded.readerPreferences.arabicFont)
        assertEquals(LatinReaderFont.PlusJakartaSans, decoded.readerPreferences.latinFont)
        assertTrue(decoded.readerPreferences.boldArabic)
        assertFalse(decoded.readerPreferences.boldLatin)
        assertEquals(BaitLayout.Auto, decoded.readerPreferences.baitLayout)
        assertFalse(decoded.readerPreferences.kashida)
        assertEquals(emptyList<MajelisList>(), decoded.majelisLists)
        assertEquals(listOf(UserTag("t1", "sering-dibaca")), decoded.userTags)
        assertEquals(mapOf("r1" to setOf("t1")), decoded.readingTags)
        assertEquals(listOf("n1"), decoded.notes.map { it.id })
        assertNull(decoded.notes.single().majelisId)
        assertEquals(listOf("c1"), decoded.customReadings.map { it.id })
        assertEquals(SholawatJenis.Arab, decoded.customReadings.single().jenis)
        assertEquals(mapOf("r1" to "Alias"), decoded.editedTitles)
    }

    @Test
    fun decodeUserStateAppliesListLimitsAndTextCaps() {
        val bookmarks = List(80) { SholawatBookmark("r$it", it, "", "", it.toLong()) }
        val history = List(30) { SholawatHistoryEntry("r$it", it.toLong()) }
        val lists = List(25) {
            MajelisList("m$it", "M$it", listOf("r"), it.toLong(), note = "n".repeat(600))
        }
        val state = SholawatUserState(
            bookmarks = bookmarks,
            history = history,
            majelisLists = lists,
            userTags = List(40) { UserTag("t$it", "tag-$it") },
            readingTags = mapOf("r1" to (0 until 12).map { "t$it" }.toSet()),
            notes = List(120) {
                SholawatNote("n$it", "t".repeat(80), "b".repeat(2500), null, it.toLong())
            },
            customReadings = List(60) {
                SholawatCustomReading(
                    id = "c$it",
                    title = "T".repeat(100),
                    jenis = SholawatJenis.Arab,
                    primaryText = "p".repeat(4500),
                    latin = "l".repeat(4500),
                    translation = "x".repeat(4500),
                    createdAtEpochMs = it.toLong(),
                    updatedAtEpochMs = it.toLong(),
                )
            },
            editedTitles = (0 until 260).associate { "r$it" to "a".repeat(80) },
        )
        val decoded = SholawatUserDataCodec.decodeUserState(
            SholawatUserDataCodec.encodeUserState(state),
        )
        assertEquals(SholawatUserDataCodec.MAX_BOOKMARKS, decoded.bookmarks.size)
        assertEquals(SholawatUserDataCodec.MAX_HISTORY, decoded.history.size)
        assertEquals(SholawatUserDataCodec.MAX_MAJELIS_LISTS, decoded.majelisLists.size)
        assertEquals(SholawatUserDataCodec.MAX_MAJELIS_NOTE, decoded.majelisLists.first().note.length)
        assertEquals(SholawatUserDataCodec.MAX_USER_TAGS, decoded.userTags.size)
        assertEquals(SholawatUserDataCodec.MAX_TAGS_PER_READING, decoded.readingTags.getValue("r1").size)
        assertEquals(SholawatUserDataCodec.MAX_NOTES, decoded.notes.size)
        assertEquals(SholawatUserDataCodec.MAX_NOTE_TITLE, decoded.notes.first().title.length)
        assertEquals(SholawatUserDataCodec.MAX_NOTE_BODY, decoded.notes.first().body.length)
        assertEquals(SholawatUserDataCodec.MAX_CUSTOM_READINGS, decoded.customReadings.size)
        assertEquals(SholawatUserDataCodec.MAX_CUSTOM_TITLE, decoded.customReadings.first().title.length)
        assertEquals(SholawatUserDataCodec.MAX_CUSTOM_TEXT, decoded.customReadings.first().primaryText.length)
        assertEquals(SholawatUserDataCodec.MAX_CUSTOM_TEXT, decoded.customReadings.first().latin.length)
        assertEquals(SholawatUserDataCodec.MAX_CUSTOM_TEXT, decoded.customReadings.first().translation.length)
        assertEquals(SholawatUserDataCodec.MAX_ALIASES, decoded.editedTitles.size)
        assertEquals(SholawatUserDataCodec.MAX_ALIAS_LENGTH, decoded.editedTitles.values.first().length)
    }

    @Test
    fun decodeUserStateKeepsValidNoteLinkToMajelis() {
        val json = JSONObject().apply {
            put("majelisLists", JSONArray().put(JSONObject().put("id", "m1").put("name", "Kumpulan").put("readingIds", JSONArray())))
            put(
                "notes",
                JSONArray().put(JSONObject().put("id", "n1").put("title", "Catatan").put("majelisId", "m1")),
            )
        }
        val decoded = SholawatUserDataCodec.decodeUserState(json)
        assertEquals("m1", decoded.notes.single().majelisId)
    }

    @Test
    fun oldBackupWithoutNewFieldsDecodesToDefaults() {
        val legacy = JSONObject().apply {
            put("favorites", JSONArray().put("burdah"))
            put("bookmarks", JSONArray())
            put("history", JSONArray())
            put(
                "readerPreferences",
                JSONObject()
                    .put("displayMode", "Lengkap")
                    .put("arabicSizeSp", 30)
                    .put("latinSizeSp", 17)
                    .put("autoScrollSpeed", 1.5)
                    .put("keepScreenOn", true),
            )
            put(
                "majelisLists",
                JSONArray().put(
                    JSONObject()
                        .put("id", "m1")
                        .put("name", "Majelis Lama")
                        .put("readingIds", JSONArray().put("burdah"))
                        .put("updatedAtEpochMs", 10L),
                ),
            )
        }
        val decoded = SholawatUserDataCodec.decodeUserState(legacy)
        assertEquals(setOf("burdah"), decoded.favorites)
        assertEquals(30, decoded.readerPreferences.arabicSizeSp)
        assertEquals(17, decoded.readerPreferences.latinSizeSp)
        assertTrue(decoded.readerPreferences.keepScreenOn)
        assertEquals(ArabicReaderFont.Amiri, decoded.readerPreferences.arabicFont)
        assertEquals(LatinReaderFont.PlusJakartaSans, decoded.readerPreferences.latinFont)
        assertFalse(decoded.readerPreferences.boldArabic)
        assertFalse(decoded.readerPreferences.boldLatin)
        assertEquals("", decoded.majelisLists.single().note)
        assertTrue(decoded.userTags.isEmpty())
        assertTrue(decoded.readingTags.isEmpty())
        assertTrue(decoded.notes.isEmpty())
        assertTrue(decoded.customReadings.isEmpty())
        assertTrue(decoded.editedTitles.isEmpty())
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
