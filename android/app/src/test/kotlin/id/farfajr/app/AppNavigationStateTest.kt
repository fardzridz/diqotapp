package id.farfajr.app

import id.farfajr.feature.sholawat.MajelisSession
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
            AppOverlay.MajelisList,
            AppOverlay.MajelisEditor(listId = null),
            AppOverlay.MajelisEditor(listId = "list-1"),
            AppOverlay.Reader(readingId = "reading-1", majelis = null),
            AppOverlay.Reader(
                readingId = "reading-2",
                majelis = MajelisSession(
                    listId = "majelis-1",
                    listName = "Majelis Rutin",
                    readingIds = listOf("reading-1", "reading-2"),
                ),
            ),
        )
        overlays.forEach { overlay ->
            assertEquals(overlay, decodeOverlayForSave(encodeOverlayForSave(overlay)))
        }
    }

    @Test
    fun unknownOrIncompleteOverlayPartsDecodeToNull() {
        assertNull(decodeOverlayForSave(emptyList()))
        assertNull(decodeOverlayForSave(listOf("entah")))
        assertNull(decodeOverlayForSave(listOf("reader_majelis", "", "m1", "Majelis")))
        assertNull(decodeOverlayForSave(listOf("reader_majelis", "r1", "", "Majelis")))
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
}
