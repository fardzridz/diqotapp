package id.far.diqot.app

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.nativebridge.SholawatKind
import id.far.diqot.feature.music.MusicTab
import id.far.diqot.feature.sholawat.ReaderSession
import id.far.diqot.feature.sholawat.SholawatLengkapTab

internal enum class AppTab(
    val label: String,
    val iconOutline: ImageVector,
    val iconFilled: ImageVector,
) {
    Beranda("Beranda", DiqotIcons.HomeOutline, DiqotIcons.HomeFilled),
    Sholawat("Majmuk", DiqotIcons.LibraryOutline, DiqotIcons.LibraryFilled),
    Saya("Saya", DiqotIcons.PersonOutline, DiqotIcons.PersonFilled),
}

/** Tujuan kembali saat menutup reader dari sebuah daftar (bukan mode kumpulan). */
internal sealed interface ReaderReturn {
    data object Hub : ReaderReturn
    data object SholawatLengkap : ReaderReturn
    data object SholawatLengkapKumpulan : ReaderReturn
    data object Favorites : ReaderReturn
    data class KindList(val kind: SholawatKind) : ReaderReturn
}

internal sealed interface AppOverlay {
    data object Settings : AppOverlay
    data object Calendar : AppOverlay
    data object Qibla : AppOverlay
    data object Tasbih : AppOverlay
    data object NowPlaying : AppOverlay
    data class KumpulanDetail(val listId: String) : AppOverlay
    data class KumpulanEditor(
        val listId: String?,
        val returnToDetail: Boolean = false,
    ) : AppOverlay
    data class SholawatLengkap(
        val initialTab: SholawatLengkapTab = SholawatLengkapTab.Semua,
    ) : AppOverlay
    data class SholawatKindList(val kind: SholawatKind) : AppOverlay
    data object Favorites : AppOverlay
    data class SholawatCustomForm(val readingId: String?) : AppOverlay
    data class NoteEditor(val noteId: String?) : AppOverlay
    data class Reader(
        val readingId: String,
        val session: ReaderSession?,
        val returnTo: ReaderReturn = ReaderReturn.Hub,
    ) : AppOverlay
}

/** Batas jumlah id antrean yang ikut disimpan di SavedStateBundle. */
internal const val MAX_SAVED_READER_QUEUE = 120

/** Mode root aplikasi: tab biasa atau Modul Alhan (bottom bar bermorph). */
internal sealed interface RootMode {
    data object Normal : RootMode
    data class Music(val tab: MusicTab = MusicTab.Alhan) : RootMode
}

/**
 * State navigasi tingkat aplikasi (tab root, mode Musik, overlay, pencarian) yang bertahan
 * saat process death / activity recreation lewat [AppNavigationStateSaver].
 */
@Stable
internal class AppNavigationState(
    initialTab: AppTab = AppTab.Beranda,
    initialOverlay: AppOverlay? = null,
    initialRootMode: RootMode = RootMode.Normal,
    initialSearchActive: Boolean = false,
    initialSearchFocusToken: Int = 0,
) {
    var tab by mutableStateOf(initialTab)
    var overlay by mutableStateOf(initialOverlay)
    var rootMode by mutableStateOf(initialRootMode)
    var searchActive by mutableStateOf(initialSearchActive)
    var searchFocusToken by mutableIntStateOf(initialSearchFocusToken)

    fun selectTab(next: AppTab) {
        tab = next
        if (next != AppTab.Sholawat) searchActive = false
    }

    fun enterMusic(tab: MusicTab = MusicTab.Alhan) {
        rootMode = RootMode.Music(tab)
    }

    fun selectMusicTab(next: MusicTab) {
        val current = rootMode
        if (current is RootMode.Music) rootMode = current.copy(tab = next)
    }

    /** Kembali ke bottom bar normal dan tab Beranda. */
    fun exitMusic() {
        rootMode = RootMode.Normal
        selectTab(AppTab.Beranda)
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

/** Potong antrean panjang agar muat di saved state, tetap menyertakan bacaan yang sedang dibuka. */
internal fun trimQueueForSave(
    readingId: String,
    ids: List<String>,
    max: Int = MAX_SAVED_READER_QUEUE,
): List<String> {
    if (ids.size <= max) return ids
    val index = ids.indexOf(readingId)
    if (index < 0) return ids.take(max)
    val half = max / 2
    val start = (index - half).coerceIn(0, ids.size - max)
    return ids.subList(start, start + max).toList()
}

private fun encodeReaderReturn(target: ReaderReturn): String = when (target) {
    ReaderReturn.Hub -> "hub"
    ReaderReturn.SholawatLengkap -> "sholawat_lengkap"
    ReaderReturn.SholawatLengkapKumpulan -> "sholawat_lengkap_kumpulan"
    ReaderReturn.Favorites -> "favorites"
    is ReaderReturn.KindList -> "kind:${target.kind.name}"
}

private fun decodeReaderReturn(raw: String?): ReaderReturn = when {
    raw == "sholawat_lengkap" -> ReaderReturn.SholawatLengkap
    raw == "sholawat_lengkap_kumpulan" -> ReaderReturn.SholawatLengkapKumpulan
    raw == "favorites" -> ReaderReturn.Favorites
    raw != null && raw.startsWith("kind:") -> {
        val name = raw.removePrefix("kind:")
        SholawatKind.entries.firstOrNull { it.name == name }
            ?.let { ReaderReturn.KindList(it) }
            ?: ReaderReturn.Hub
    }
    else -> ReaderReturn.Hub
}

/** Serialisasi overlay ke daftar string datar agar aman disimpan di SavedStateBundle. */
internal fun encodeOverlayForSave(overlay: AppOverlay?): List<String> = when (overlay) {
    null -> emptyList()
    AppOverlay.Settings -> listOf("settings")
    AppOverlay.Calendar -> listOf("calendar")
    AppOverlay.Qibla -> listOf("qibla")
    AppOverlay.Tasbih -> listOf("tasbih")
    AppOverlay.NowPlaying -> listOf("now_playing")
    is AppOverlay.KumpulanDetail -> listOf("kumpulan_detail", overlay.listId)
    is AppOverlay.KumpulanEditor -> listOf(
        "kumpulan_editor",
        overlay.listId.orEmpty(),
        if (overlay.returnToDetail) "1" else "0",
    )
    is AppOverlay.SholawatLengkap -> listOf(
        if (overlay.initialTab == SholawatLengkapTab.Kumpulan) {
            "sholawat_lengkap_kumpulan"
        } else {
            "sholawat_lengkap"
        },
    )
    is AppOverlay.SholawatKindList -> listOf("sholawat_kind", overlay.kind.name)
    AppOverlay.Favorites -> listOf("favorites")
    is AppOverlay.SholawatCustomForm -> listOf("sholawat_custom", overlay.readingId.orEmpty())
    is AppOverlay.NoteEditor -> listOf("note_editor", overlay.noteId.orEmpty())
    is AppOverlay.Reader -> {
        val session = overlay.session
        when {
            session == null && overlay.returnTo == ReaderReturn.Hub -> listOf("reader", overlay.readingId)
            session == null -> listOf("reader_single", overlay.readingId, encodeReaderReturn(overlay.returnTo))
            session.isKumpulan -> listOf(
                "reader_kumpulan",
                overlay.readingId,
                session.listId.orEmpty(),
                session.listName.orEmpty(),
                encodeReaderReturn(overlay.returnTo),
                *trimQueueForSave(overlay.readingId, session.readingIds).toTypedArray(),
            )
            else -> listOf(
                "reader_queue",
                overlay.readingId,
                encodeReaderReturn(overlay.returnTo),
                *trimQueueForSave(overlay.readingId, session.readingIds).toTypedArray(),
            )
        }
    }
}

internal fun decodeOverlayForSave(parts: List<String>): AppOverlay? = when (parts.firstOrNull()) {
    null, "" -> null
    "settings" -> AppOverlay.Settings
    "calendar" -> AppOverlay.Calendar
    "qibla" -> AppOverlay.Qibla
    "tasbih" -> AppOverlay.Tasbih
    "now_playing" -> AppOverlay.NowPlaying
    "kumpulan_detail" -> parts.getOrNull(1)?.takeIf { it.isNotBlank() }
        ?.let { AppOverlay.KumpulanDetail(it) }
    "kumpulan_editor" -> AppOverlay.KumpulanEditor(
        listId = parts.getOrNull(1)?.takeIf { it.isNotBlank() },
        returnToDetail = parts.getOrNull(2) == "1",
    )
    // Format simpan-state lama (sebelum istilah "Majelis" diganti "Kumpulan").
    "majelis_list" -> AppOverlay.SholawatLengkap(SholawatLengkapTab.Kumpulan)
    "majelis_editor" -> AppOverlay.KumpulanEditor(
        listId = parts.getOrNull(1)?.takeIf { it.isNotBlank() },
    )
    "majelis_editor_kumpulan" -> AppOverlay.KumpulanEditor(
        listId = parts.getOrNull(1)?.takeIf { it.isNotBlank() },
    )
    "sholawat_lengkap" -> AppOverlay.SholawatLengkap(SholawatLengkapTab.Semua)
    "sholawat_lengkap_kumpulan" -> AppOverlay.SholawatLengkap(SholawatLengkapTab.Kumpulan)
    "sholawat_kind" -> {
        val name = parts.getOrNull(1).orEmpty()
        SholawatKind.entries.firstOrNull { it.name == name }?.let { AppOverlay.SholawatKindList(it) }
    }
    "favorites" -> AppOverlay.Favorites
    "sholawat_custom" -> AppOverlay.SholawatCustomForm(parts.getOrNull(1)?.takeIf { it.isNotBlank() })
    "note_editor" -> AppOverlay.NoteEditor(parts.getOrNull(1)?.takeIf { it.isNotBlank() })
    "reader" -> AppOverlay.Reader(parts.getOrNull(1).orEmpty(), null)
    "reader_single" -> {
        val readingId = parts.getOrNull(1).orEmpty()
        if (readingId.isBlank()) {
            null
        } else {
            AppOverlay.Reader(
                readingId = readingId,
                session = null,
                returnTo = decodeReaderReturn(parts.getOrNull(2)),
            )
        }
    }
    "reader_queue" -> {
        val readingId = parts.getOrNull(1).orEmpty()
        if (readingId.isBlank()) {
            null
        } else {
            AppOverlay.Reader(
                readingId = readingId,
                session = ReaderSession(
                    readingIds = parts.drop(3).filter { it.isNotBlank() },
                ),
                returnTo = decodeReaderReturn(parts.getOrNull(2)),
            )
        }
    }
    "reader_kumpulan" -> {
        val readingId = parts.getOrNull(1).orEmpty()
        val listId = parts.getOrNull(2).orEmpty()
        val listName = parts.getOrNull(3).orEmpty()
        if (readingId.isBlank() || listId.isBlank()) {
            null
        } else {
            AppOverlay.Reader(
                readingId = readingId,
                session = ReaderSession(
                    readingIds = parts.drop(5).filter { it.isNotBlank() },
                    listId = listId,
                    listName = listName,
                ),
                returnTo = decodeReaderReturn(parts.getOrNull(4)),
            )
        }
    }
    "reader_majelis" -> {
        val readingId = parts.getOrNull(1).orEmpty()
        val listId = parts.getOrNull(2).orEmpty()
        val listName = parts.getOrNull(3).orEmpty()
        if (readingId.isBlank() || listId.isBlank()) {
            null
        } else {
            AppOverlay.Reader(
                readingId = readingId,
                session = ReaderSession(
                    readingIds = parts.drop(4).filter { it.isNotBlank() },
                    listId = listId,
                    listName = listName,
                ),
            )
        }
    }
    else -> null
}

internal fun encodeRootModeForSave(mode: RootMode): String = when (mode) {
    RootMode.Normal -> "normal"
    is RootMode.Music -> "music:${mode.tab.name}"
}

internal fun decodeRootModeForSave(raw: String?): RootMode = when {
    raw != null && raw.startsWith("music:") -> {
        val name = raw.removePrefix("music:")
        // "Musik" adalah nama tab lama sebelum diganti menjadi "Alhan".
        val tab = if (name == "Musik") {
            MusicTab.Alhan
        } else {
            MusicTab.entries.firstOrNull { it.name == name } ?: MusicTab.Alhan
        }
        RootMode.Music(tab)
    }
    else -> RootMode.Normal
}

internal val AppNavigationStateSaver: Saver<AppNavigationState, Any> = listSaver(
    save = { state ->
        val overlay = encodeOverlayForSave(state.overlay)
        listOf(
            state.tab.name,
            state.searchActive,
            state.searchFocusToken,
            encodeRootModeForSave(state.rootMode),
            overlay.size,
            *overlay.toTypedArray(),
        )
    },
    restore = { saved ->
        val tab = AppTab.entries.firstOrNull { it.name == saved.getOrNull(0) } ?: AppTab.Beranda
        val searchActive = saved.getOrNull(1) as? Boolean ?: false
        val searchFocusToken = saved.getOrNull(2) as? Int ?: 0
        val rootMode = decodeRootModeForSave(saved.getOrNull(3) as? String)
        val overlaySize = (saved.getOrNull(4) as? Int ?: 0).coerceAtLeast(0)
        val overlayParts = saved.drop(5).take(overlaySize).map { it as? String ?: "" }
        AppNavigationState(
            initialTab = tab,
            initialOverlay = decodeOverlayForSave(overlayParts),
            initialRootMode = rootMode,
            initialSearchActive = searchActive,
            initialSearchFocusToken = searchFocusToken,
        )
    },
)
