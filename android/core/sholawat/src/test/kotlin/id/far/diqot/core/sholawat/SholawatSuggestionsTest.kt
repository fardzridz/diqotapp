package id.far.diqot.core.sholawat

import id.far.diqot.core.nativebridge.SholawatJenis
import id.far.diqot.core.nativebridge.SholawatKind
import id.far.diqot.core.nativebridge.SholawatReadingSummary
import id.far.diqot.core.nativebridge.SholawatVerification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SholawatSuggestionsTest {
    private fun summary(
        id: String,
        title: String = "Judul $id",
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
    ) = SholawatCustomReading(
        id = id,
        title = title,
        jenis = jenis,
        primaryText = "Teks $title",
    )

    @Test
    fun queueIdsPreferSameJenisThenCustomAndIncludeCurrent() {
        val catalog = listOf(
            summary("a1", jenis = SholawatJenis.Arab),
            summary("l1", jenis = SholawatJenis.Lokal),
            summary("a2", jenis = SholawatJenis.Arab),
            summary("book", jenis = null, kind = SholawatKind.KitabMaulid),
        )
        val custom = listOf(
            custom("c-lokal", "Lokal Kustom", SholawatJenis.Lokal),
            custom("c-arab-b", "B Kustom", SholawatJenis.Arab),
            custom("c-arab-a", "A Kustom", SholawatJenis.Arab),
        )
        assertEquals(
            listOf("a1", "a2", "c-arab-a", "c-arab-b"),
            readerQueueIdsFor(
                kind = SholawatKind.Sholawat,
                jenis = SholawatJenis.Arab,
                catalogSummaries = catalog,
                customReadings = custom,
                currentId = "a1",
            ),
        )
        assertEquals(
            listOf("missing", "a1", "a2", "c-arab-a", "c-arab-b"),
            readerQueueIdsFor(
                kind = SholawatKind.Sholawat,
                jenis = SholawatJenis.Arab,
                catalogSummaries = catalog,
                customReadings = custom,
                currentId = "missing",
            ),
        )
        assertEquals(
            listOf("book"),
            readerQueueIdsFor(
                kind = SholawatKind.KitabMaulid,
                jenis = null,
                catalogSummaries = catalog,
                customReadings = custom,
                currentId = "book",
            ),
        )
    }

    @Test
    fun fallbackExtendsToOtherJenisOfSameKind() {
        val catalog = listOf(
            summary("a1", jenis = SholawatJenis.Arab),
            summary("a2", jenis = SholawatJenis.Arab),
            summary("l1", jenis = SholawatJenis.Lokal),
            summary("s1", jenis = SholawatJenis.Suluk),
            summary("book", jenis = null, kind = SholawatKind.KitabMaulid),
        )
        val fallback = readerFallbackIds(
            kind = SholawatKind.Sholawat,
            jenis = SholawatJenis.Arab,
            catalogSummaries = catalog,
            customReadings = emptyList(),
        )
        assertEquals(listOf("a1", "a2", "l1", "s1"), fallback)
    }

    @Test
    fun suggestionsFollowQueueThenFallbackWithAliasAndCustom() {
        val catalog = listOf(
            summary("a1", title = "Asli Satu"),
            summary("a2", title = "Asli Dua"),
            summary("l1", title = "Lokal Satu", jenis = SholawatJenis.Lokal),
            summary("a3", title = "Asli Tiga"),
        )
        val custom = listOf(custom("c1", "Kustom Arab", SholawatJenis.Arab))
        val suggestions = readerSuggestions(
            currentId = "a2",
            currentKind = SholawatKind.Sholawat,
            currentJenis = SholawatJenis.Arab,
            queueIds = listOf("a1", "a2", "l1"),
            catalogSummaries = catalog,
            customReadings = custom,
            editedTitles = mapOf("l1" to "Alias Lokal"),
        )
        assertEquals(listOf("l1", "a1", "a3"), suggestions.map { it.id })
        assertEquals("Alias Lokal", suggestions.first().title)
        assertEquals(SholawatJenis.Lokal, suggestions.first().jenis)

        val withCustom = readerSuggestions(
            currentId = "a2",
            currentKind = SholawatKind.Sholawat,
            currentJenis = SholawatJenis.Arab,
            queueIds = listOf("a2"),
            catalogSummaries = catalog,
            customReadings = custom,
            limit = 4,
        )
        assertEquals(listOf("a1", "a3", "c1", "l1"), withCustom.map { it.id })
        assertTrue(withCustom.any { it.isCustom && it.title == "Kustom Arab" })

        val queueOnly = readerSuggestions(
            currentId = "a2",
            currentKind = SholawatKind.Sholawat,
            currentJenis = SholawatJenis.Arab,
            queueIds = listOf("a1", "a2", "l1"),
            catalogSummaries = catalog,
            customReadings = custom,
            includeFallback = false,
        )
        assertEquals(listOf("l1"), queueOnly.map { it.id })
    }
}
