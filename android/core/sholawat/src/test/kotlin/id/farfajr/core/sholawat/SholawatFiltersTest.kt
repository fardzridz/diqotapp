package id.farfajr.core.sholawat

import id.farfajr.core.nativebridge.SholawatJenis
import id.farfajr.core.nativebridge.SholawatKind
import id.farfajr.core.nativebridge.SholawatReadingSummary
import id.farfajr.core.nativebridge.SholawatVerification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SholawatFiltersTest {
    private fun summary(
        id: String,
        title: String,
        jenis: SholawatJenis? = SholawatJenis.Arab,
        kind: SholawatKind = SholawatKind.Sholawat,
    ) = SholawatReadingSummary(
        id = id,
        title = title,
        arabicTitle = "",
        kind = kind,
        jenis = jenis,
        summary = "",
        author = "",
        verification = SholawatVerification.Draft,
        tags = emptyList(),
        sectionCount = 1,
        passageCount = 1,
    )

    private fun custom(
        id: String,
        title: String,
        jenis: SholawatJenis = SholawatJenis.Arab,
        primaryText: String = "Teks $title",
        latin: String = "",
        translation: String = "",
    ) = SholawatCustomReading(
        id = id,
        title = title,
        jenis = jenis,
        primaryText = primaryText,
        latin = latin,
        translation = translation,
        createdAtEpochMs = 1L,
        updatedAtEpochMs = 1L,
    )

    @Test
    fun displayTitleUsesAliasOrOriginal() {
        val titles = mapOf("a" to "  Alias A  ")
        assertEquals("Alias A", displayTitle("Judul Asli", "a", titles))
        assertEquals("Judul Asli", displayTitle("Judul Asli", "b", titles))
        assertEquals("Judul Asli", displayTitle("Judul Asli", "c", mapOf("c" to "   ")))
    }

    @Test
    fun tagDisplayNameAlwaysPrefixedWithHash() {
        assertEquals("#sering-dibaca", tagDisplayName("sering-dibaca"))
        assertEquals("#koplo", tagDisplayName("#koplo"))
        assertEquals("", tagDisplayName("   "))
    }

    @Test
    fun newEntityIdIsDeterministicWithInjectedParts() {
        assertEquals("tag-1000-42", newSholawatEntityId("tag", epochMs = 1000L, suffix = 42))
        val generated = newSholawatEntityId("note")
        assertTrue(generated.startsWith("note-"))
    }

    @Test
    fun customReadingMatchesQueryRequiresAllTokens() {
        val reading = custom(
            id = "c1",
            title = "Sholawat Pagi",
            primaryText = "Allahumma shalli",
            latin = "Allahumma shalli 'ala Muhammad",
            translation = "Ya Allah limpahkan sholawat",
        )
        assertTrue(customReadingMatchesQuery(reading, ""))
        assertTrue(customReadingMatchesQuery(reading, "  SHOLAWAT  pagi "))
        assertTrue(customReadingMatchesQuery(reading, "muhammad allahumma"))
        assertTrue(customReadingMatchesQuery(reading, "limpahkan"))
        assertFalse(customReadingMatchesQuery(reading, "sholawat malam"))
        assertFalse(customReadingMatchesQuery(reading, "tidakada"))
    }

    @Test
    fun buildSholawatListMergesFiltersAndSorts() {
        val catalog = listOf(
            summary("b", "Bacaan B"),
            summary("a", "bacaan a"),
            summary("l", "Lirik L", jenis = SholawatJenis.Lokal),
            summary("book", "Maulid Barzanji", jenis = null, kind = SholawatKind.KitabMaulid),
        )
        val customReadings = listOf(
            custom("c1", "Custom Z", jenis = SholawatJenis.Arab),
            custom("c2", "Custom A", jenis = SholawatJenis.Lokal),
        )
        val readingTags = mapOf(
            "a" to setOf("t1", "t2"),
            "b" to setOf("t1"),
            "c1" to setOf("t1", "t2"),
        )

        var searchedQuery: String? = null
        val search: (String) -> List<SholawatReadingSummary> = { q ->
            searchedQuery = q
            listOf(summary("a", "bacaan a"), summary("book", "Maulid Barzanji", null, SholawatKind.KitabMaulid))
        }

        val all = buildSholawatList(
            catalogAllSholawat = catalog,
            customReadings = customReadings,
            query = "",
            catalogSearch = search,
            editedTitles = emptyMap(),
        )
        assertEquals(listOf("a", "b", "c2", "c1", "l"), all.map { it.id })
        assertEquals(null, searchedQuery)

        val aliased = buildSholawatList(
            catalogAllSholawat = catalog,
            customReadings = customReadings,
            query = "",
            catalogSearch = search,
            editedTitles = mapOf("l" to "AAA Pertama"),
        )
        assertEquals(listOf("l", "a", "b", "c2", "c1"), aliased.map { it.id })

        val lokal = buildSholawatList(
            catalogAllSholawat = catalog,
            customReadings = customReadings,
            query = "",
            catalogSearch = search,
            jenis = SholawatJenis.Lokal,
        )
        assertEquals(listOf("c2", "l"), lokal.map { it.id })

        val tagged = buildSholawatList(
            catalogAllSholawat = catalog,
            customReadings = customReadings,
            query = "",
            catalogSearch = search,
            selectedTagIds = setOf("t1", "t2"),
            readingTags = readingTags,
        )
        assertEquals(listOf("a", "c1"), tagged.map { it.id })

        val queried = buildSholawatList(
            catalogAllSholawat = catalog,
            customReadings = customReadings,
            query = "  custom ",
            catalogSearch = search,
        )
        assertEquals("custom", searchedQuery)
        assertEquals(listOf("a", "c2", "c1"), queried.map { it.id })
        assertTrue(queried.first { it.id == "c2" }.isCustom)
        assertFalse(queried.first { it.id == "a" }.isCustom)
    }

    @Test
    fun nextReadingIdsFollowsQueueThenFallback() {
        assertEquals(
            listOf("c", "d", "x"),
            nextReadingIds(
                currentId = "b",
                queueIds = listOf("a", "b", "c", "d"),
                fallbackOrderedIds = listOf("x", "y", "z"),
                limit = 3,
            ),
        )
        assertEquals(
            listOf("x", "y", "z"),
            nextReadingIds(
                currentId = "b",
                queueIds = listOf("a", "b"),
                fallbackOrderedIds = listOf("b", "x", "y", "z"),
                limit = 3,
            ),
        )
        assertEquals(
            listOf("x", "y"),
            nextReadingIds(
                currentId = "a",
                queueIds = emptyList(),
                fallbackOrderedIds = listOf("a", "x", "x", "y", "z"),
                limit = 2,
            ),
        )
        assertEquals(
            emptyList<String>(),
            nextReadingIds("a", listOf("a", "b"), listOf("b", "c"), limit = 0),
        )
    }

    @Test
    fun formatKumpulanShareTextFormatsNumberedListAndNote() {
        assertEquals(
            "Rutinan Malam Jumat\n1. Sholawat Ibrahimiyah\n2. Sholawat Nariyah\nCatatan: Dibaca setelah Isya\nfar-fajr · Buku Sholawat",
            formatKumpulanShareText(
                name = "Rutinan Malam Jumat",
                readingTitles = listOf("Sholawat Ibrahimiyah", " ", "Sholawat Nariyah"),
                note = "  Dibaca setelah Isya  ",
            ),
        )
        assertEquals(
            "Kumpulan Kosong\nfar-fajr · Buku Sholawat",
            formatKumpulanShareText(name = "Kumpulan Kosong", readingTitles = emptyList()),
        )
    }
}
