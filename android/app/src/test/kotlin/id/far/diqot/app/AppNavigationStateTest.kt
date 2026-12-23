package id.far.diqot.app

import id.far.diqot.core.nativebridge.SholawatKind
import id.far.diqot.feature.music.MusicTab
import id.far.diqot.feature.sholawat.ReaderSession
import id.far.diqot.feature.sholawat.SholawatLengkapTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNavigationStateTest {
    @Test
    fun overlayEncodingRoundTripsAllVariants() {
        val overlays = listOf(
            null,
            AppOverlay.Settings,
            AppOverlay.Calendar,
            AppOverlay.Qibla,
            AppOverlay.Tasbih,
            AppOverlay.NowPlaying,
            AppOverlay.KumpulanDetail("list-1"),
            AppOverlay.KumpulanEditor(listId = null),
            AppOverlay.KumpulanEditor(listId = "list-1"),
            AppOverlay.KumpulanEditor(listId = "list-1", returnToDetail = true),
            AppOverlay.SholawatLengkap(),
            AppOverlay.SholawatLengkap(SholawatLengkapTab.Kumpulan),
            AppOverlay.SholawatKindList(SholawatKind.KitabMaulid),
            AppOverlay.SholawatKindList(SholawatKind.YasinTahlil),
            AppOverlay.Favorites,
            AppOverlay.SholawatCustomForm(null),
            AppOverlay.SholawatCustomForm("custom-1"),
            AppOverlay.NoteEditor(null),
            AppOverlay.NoteEditor("note-1"),
            AppOverlay.Reader(readingId = "reading-1", session = null),
            AppOverlay.Reader(
                readingId = "reading-2",
                session = ReaderSession(
                    readingIds = listOf("reading-1", "reading-2"),
                    listId = "majelis-1",
                    listName = "Kumpulan Rutin",
                ),
            ),
            AppOverlay.Reader(
                readingId = "reading-2",
                session = ReaderSession(
                    readingIds = listOf("reading-1", "reading-2"),
                    listId = "majelis-1",
                    listName = "Kumpulan Rutin",
                ),
                returnTo = ReaderReturn.SholawatLengkapKumpulan,
            ),
            AppOverlay.Reader(
                readingId = "reading-3",
                session = ReaderSession(readingIds = listOf("reading-1", "reading-3")),
                returnTo = ReaderReturn.SholawatLengkap,
            ),
            AppOverlay.Reader(
                readingId = "reading-4",
                session = ReaderSession(readingIds = listOf("reading-2", "reading-4")),
                returnTo = ReaderReturn.Favorites,
            ),
            AppOverlay.Reader(
                readingId = "reading-5",
                session = ReaderSession(readingIds = listOf("reading-5")),
                returnTo = ReaderReturn.KindList(SholawatKind.Rotib),
            ),
        )
        overlays.forEach { overlay ->
            assertEquals(overlay, decodeOverlayForSave(encodeOverlayForSave(overlay)))
        }
    }

    @Test
    fun legacyReaderMajelisEncodingStillDecodes() {
        val decoded = decodeOverlayForSave(
            listOf("reader_majelis", "reading-2", "m1", "Kumpulan Lama", "r1", "r2"),
        )
        assertEquals(
            AppOverlay.Reader(
                readingId = "reading-2",
                session = ReaderSession(
                    readingIds = listOf("r1", "r2"),
                    listId = "m1",
                    listName = "Kumpulan Lama",
                ),
            ),
            decoded,
        )
    }

    @Test
    fun legacyMajelisOverlaysMapToKumpulanOverlays() {
        assertEquals(
            AppOverlay.SholawatLengkap(SholawatLengkapTab.Kumpulan),
            decodeOverlayForSave(listOf("majelis_list")),
        )
        assertEquals(
            AppOverlay.KumpulanEditor(listId = "m1"),
            decodeOverlayForSave(listOf("majelis_editor", "m1")),
        )
        assertEquals(
            AppOverlay.KumpulanEditor(listId = "m2"),
            decodeOverlayForSave(listOf("majelis_editor_kumpulan", "m2")),
        )
    }

    @Test
    fun longReaderQueueIsTrimmedButKeepsCurrentReading() {
        val ids = (0 until 200).map { "r$it" }
        val overlay = AppOverlay.Reader(
            readingId = "r150",
            session = ReaderSession(readingIds = ids),
            returnTo = ReaderReturn.Favorites,
        )
        val decoded = decodeOverlayForSave(encodeOverlayForSave(overlay)) as AppOverlay.Reader
        val restoredIds = decoded.session?.readingIds.orEmpty()
        assertEquals(MAX_SAVED_READER_QUEUE, restoredIds.size)
        assertTrue("r150" in restoredIds)
        assertEquals("r150", decoded.readingId)
        assertEquals(ReaderReturn.Favorites, decoded.returnTo)
    }

    @Test
    fun unknownOrIncompleteOverlayPartsDecodeToNull() {
        assertNull(decodeOverlayForSave(emptyList()))
        assertNull(decodeOverlayForSave(listOf("entah")))
        assertNull(decodeOverlayForSave(listOf("reader_majelis", "", "m1", "Majelis")))
        assertNull(decodeOverlayForSave(listOf("reader_majelis", "r1", "", "Majelis")))
        assertNull(decodeOverlayForSave(listOf("reader_queue", "", "hub")))
        assertNull(decodeOverlayForSave(listOf("reader_single", "")))
        assertNull(decodeOverlayForSave(listOf("sholawat_kind", "Entah")))
        assertNull(decodeOverlayForSave(listOf("kumpulan_detail")))
        assertNull(decodeOverlayForSave(listOf("kumpulan_detail", " ")))
    }

    @Test
    fun selectTabClearsSearchOutsideSholawat() {
        val nav = AppNavigationState()
        nav.selectTab(AppTab.Sholawat)
        nav.focusSearch()
        assertTrue(nav.searchActive)
        assertEquals(1, nav.searchFocusToken)
        nav.focusSearch()
        assertEquals(2, nav.searchFocusToken)

        nav.selectTab(AppTab.Sholawat)
        assertTrue(nav.searchActive)

        nav.selectTab(AppTab.Beranda)
        assertEquals(AppTab.Beranda, nav.tab)
        assertFalse(nav.searchActive)
        assertEquals(2, nav.searchFocusToken)
    }

    @Test
    fun overlayOpenAndCloseUpdatesState() {
        val nav = AppNavigationState()
        assertNull(nav.overlay)
        nav.openOverlay(AppOverlay.Calendar)
        assertEquals(AppOverlay.Calendar, nav.overlay)
        nav.openOverlay(AppOverlay.Reader("r1", null))
        assertEquals(AppOverlay.Reader("r1", null), nav.overlay)
        nav.closeOverlay()
        assertNull(nav.overlay)
    }

    @Test
    fun rootModeEncodingRoundTripsNormalAndMusicTabs() {
        assertEquals(RootMode.Normal, decodeRootModeForSave(encodeRootModeForSave(RootMode.Normal)))
        MusicTab.entries.forEach { tab ->
            assertEquals(
                RootMode.Music(tab),
                decodeRootModeForSave(encodeRootModeForSave(RootMode.Music(tab))),
            )
        }
        assertEquals(RootMode.Music(MusicTab.Alhan), decodeRootModeForSave("music:TidakAda"))
        // Nama tab lama sebelum diganti menjadi "Alhan" tetap terbaca.
        assertEquals(RootMode.Music(MusicTab.Alhan), decodeRootModeForSave("music:Musik"))
        assertEquals(RootMode.Normal, decodeRootModeForSave(null))
        assertEquals(RootMode.Normal, decodeRootModeForSave("entah"))
    }

    @Test
    fun enterSelectAndExitMusicUpdateRootModeAndTab() {
        val nav = AppNavigationState()
        assertEquals(RootMode.Normal, nav.rootMode)

        nav.enterMusic()
        assertEquals(RootMode.Music(MusicTab.Alhan), nav.rootMode)
        nav.selectMusicTab(MusicTab.Pengaturan)
        assertEquals(RootMode.Music(MusicTab.Pengaturan), nav.rootMode)

        nav.selectTab(AppTab.Sholawat)
        nav.exitMusic()
        assertEquals(RootMode.Normal, nav.rootMode)
        assertEquals(AppTab.Beranda, nav.tab)
        assertFalse(nav.searchActive)

        nav.selectMusicTab(MusicTab.Download)
        assertEquals(RootMode.Normal, nav.rootMode)
    }
}
