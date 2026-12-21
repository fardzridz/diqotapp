package id.farfajr.app

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.feature.sholawat.MajelisSession

internal enum class AppTab(
    val label: String,
    val iconOutline: ImageVector,
    val iconFilled: ImageVector,
) {
    Beranda("Beranda", FarFajrIcons.HomeOutline, FarFajrIcons.HomeFilled),
    Sholawat("Sholawat", FarFajrIcons.LibraryOutline, FarFajrIcons.LibraryFilled),
    Saya("Saya", FarFajrIcons.PersonOutline, FarFajrIcons.PersonFilled),
}

internal sealed interface AppOverlay {
    data object Settings : AppOverlay
    data object Calendar : AppOverlay
    data object Qibla : AppOverlay
    data object MajelisList : AppOverlay
    data class MajelisEditor(val listId: String?) : AppOverlay
    data class Reader(val readingId: String, val majelis: MajelisSession?) : AppOverlay
}

/**
 * State navigasi tingkat aplikasi (tab root, overlay, pencarian) yang bertahan saat
 * process death / activity recreation lewat [AppNavigationStateSaver].
 */
@Stable
internal class AppNavigationState(
    initialTab: AppTab = AppTab.Beranda,
    initialOverlay: AppOverlay? = null,
    initialSearchActive: Boolean = false,
    initialSearchFocusToken: Int = 0,
) {
    var tab by mutableStateOf(initialTab)
    var overlay by mutableStateOf(initialOverlay)
    var searchActive by mutableStateOf(initialSearchActive)
    var searchFocusToken by mutableIntStateOf(initialSearchFocusToken)

    fun selectTab(next: AppTab) {
        tab = next
        if (next != AppTab.Sholawat) searchActive = false
    }

    fun focusSearch() {
        searchActive = true
        searchFocusToken += 1
    }

    fun openOverlay(target: AppOverlay) {
        overlay = target
    }

    fun closeOverlay() {
        overlay = null
    }
}

/** Serialisasi overlay ke daftar string datar agar aman disimpan di SavedStateBundle. */
internal fun encodeOverlayForSave(overlay: AppOverlay?): List<String> = when (overlay) {
    null -> emptyList()
    AppOverlay.Settings -> listOf("settings")
    AppOverlay.Calendar -> listOf("calendar")
    AppOverlay.Qibla -> listOf("qibla")
    AppOverlay.MajelisList -> listOf("majelis_list")
    is AppOverlay.MajelisEditor -> listOf("majelis_editor", overlay.listId.orEmpty())
    is AppOverlay.Reader -> {
        val majelis = overlay.majelis
        if (majelis == null) {
            listOf("reader", overlay.readingId)
        } else {
            listOf(
                "reader_majelis",
                overlay.readingId,
                majelis.listId,
                majelis.listName,
                *majelis.readingIds.toTypedArray(),
            )
        }
    }
}

internal fun decodeOverlayForSave(parts: List<String>): AppOverlay? = when (parts.firstOrNull()) {
    null, "" -> null
    "settings" -> AppOverlay.Settings
    "calendar" -> AppOverlay.Calendar
    "qibla" -> AppOverlay.Qibla
    "majelis_list" -> AppOverlay.MajelisList
    "majelis_editor" -> AppOverlay.MajelisEditor(parts.getOrNull(1)?.takeIf { it.isNotBlank() })
    "reader" -> AppOverlay.Reader(parts.getOrNull(1).orEmpty(), null)
    "reader_majelis" -> {
        val readingId = parts.getOrNull(1).orEmpty()
        val listId = parts.getOrNull(2).orEmpty()
        val listName = parts.getOrNull(3).orEmpty()
        if (readingId.isBlank() || listId.isBlank()) {
            null
        } else {
            AppOverlay.Reader(
                readingId = readingId,
                majelis = MajelisSession(
                    listId = listId,
                    listName = listName,
                    readingIds = parts.drop(4),
                ),
            )
        }
    }
    else -> null
}

internal val AppNavigationStateSaver: Saver<AppNavigationState, Any> = listSaver(
    save = { state ->
        val overlay = encodeOverlayForSave(state.overlay)
        listOf(
            state.tab.name,
            state.searchActive,
            state.searchFocusToken,
            overlay.size,
            *overlay.toTypedArray(),
        )
    },
    restore = { saved ->
        val tab = AppTab.entries.firstOrNull { it.name == saved.getOrNull(0) } ?: AppTab.Beranda
        val searchActive = saved.getOrNull(1) as? Boolean ?: false
        val searchFocusToken = saved.getOrNull(2) as? Int ?: 0
        val overlaySize = (saved.getOrNull(3) as? Int ?: 0).coerceAtLeast(0)
        val overlayParts = saved.drop(4).take(overlaySize).map { it as? String ?: "" }
        AppNavigationState(
            initialTab = tab,
            initialOverlay = decodeOverlayForSave(overlayParts),
            initialSearchActive = searchActive,
            initialSearchFocusToken = searchFocusToken,
        )
    },
)
