package id.far.diqot.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.music.MusicUserState
import id.far.diqot.core.nativebridge.CalendarGregorianDate
import id.far.diqot.core.nativebridge.SholawatKind
import id.far.diqot.core.preferences.AppearanceSettings
import id.far.diqot.core.preferences.DataSettings
import id.far.diqot.core.preferences.GeneralSettings
import id.far.diqot.core.preferences.InsertPosition
import id.far.diqot.core.preferences.LocationSettings
import id.far.diqot.core.preferences.PerformanceSettings
import id.far.diqot.core.preferences.PrayerCalculationSettings
import id.far.diqot.core.preferences.PrayerNotificationSettings
import id.far.diqot.core.preferences.UserSettings
import id.far.diqot.core.sholawat.MajelisList
import id.far.diqot.core.sholawat.MajmukPackActions
import id.far.diqot.core.sholawat.MajmukPacksUiState
import id.far.diqot.core.sholawat.ReaderPreferences
import id.far.diqot.core.sholawat.SholawatBookmark
import id.far.diqot.core.sholawat.SholawatCatalog
import id.far.diqot.core.sholawat.SholawatUserState
import id.far.diqot.core.sholawat.displayTitle
import id.far.diqot.core.sholawat.toReaderDetail
import id.far.diqot.core.tasbih.TasbihState
import id.far.diqot.feature.calendar.CalendarScreen
import id.far.diqot.feature.music.MusicActions
import id.far.diqot.feature.music.MusicDownloadTask
import id.far.diqot.feature.music.NowPlayingScreen
import id.far.diqot.feature.qibla.QiblaScreen
import id.far.diqot.feature.settings.SettingsScreen
import id.far.diqot.feature.sholawat.FavoritesScreen
import id.far.diqot.feature.sholawat.KumpulanDetailScreen
import id.far.diqot.feature.sholawat.KumpulanEditorScreen
import id.far.diqot.feature.sholawat.NoteEditorScreen
import id.far.diqot.feature.sholawat.ReaderScreen
import id.far.diqot.feature.sholawat.SholawatCustomFormScreen
import id.far.diqot.feature.sholawat.SholawatKindListScreen
import id.far.diqot.feature.sholawat.SholawatLengkapScreen
import id.far.diqot.feature.sholawat.SholawatLengkapTab
import id.far.diqot.feature.sholawat.SholawatLibraryActions
import id.far.diqot.feature.tasbih.TasbihActions
import id.far.diqot.feature.tasbih.TasbihScreen
import id.far.diqot.platform.media.MusicPlayerState

/** Aksi yang dipakai layar overlay agar [DiqotApp] tetap fokus pada state tingkat aplikasi. */
internal class AppOverlayActions(
    val close: () -> Unit,
    val open: (AppOverlay) -> Unit,
    val updateLocation: (LocationSettings) -> Unit,
    val updatePrayer: (PrayerCalculationSettings) -> Unit,
    val updateNotifications: (PrayerNotificationSettings) -> Unit,
    val updateAppearance: (AppearanceSettings) -> Unit,
    val updateGeneral: (GeneralSettings) -> Unit,
    val updatePerformance: (PerformanceSettings) -> Unit,
    val updateData: (DataSettings) -> Unit,
    val clearReadingHistory: () -> Unit,
    val clearPrayerTracker: () -> Unit,
    val replayOnboarding: () -> Unit,
    val exportBackup: () -> String,
    val restoreBackup: suspend (String, Boolean) -> Result<String>,
    val saveMajelisList: (MajelisList) -> Unit,
    val deleteMajelisList: (String) -> Unit,
    val toggleFavorite: (String) -> Unit,
    val saveBookmark: (SholawatBookmark) -> Unit,
    val removeBookmark: (String, Int) -> Unit,
    val updateReaderPreferences: ((ReaderPreferences) -> ReaderPreferences) -> Unit,
    val recordOpened: (String) -> Unit,
    val sholawatLibrary: SholawatLibraryActions,
    val tasbih: TasbihActions,
)

private fun readerBackOverlay(overlay: AppOverlay.Reader): AppOverlay? {
    if (overlay.returnTo == ReaderReturn.SholawatLengkapKumpulan) {
        return AppOverlay.SholawatLengkap(SholawatLengkapTab.Kumpulan)
    }
    val session = overlay.session
    if (session?.isKumpulan == true) {
        val listId = session.listId
        return if (!listId.isNullOrBlank()) {
            AppOverlay.KumpulanDetail(listId)
        } else {
            AppOverlay.SholawatLengkap(SholawatLengkapTab.Kumpulan)
        }
    }
    return when (val target = overlay.returnTo) {
        ReaderReturn.Hub -> null
        ReaderReturn.SholawatLengkap -> AppOverlay.SholawatLengkap(SholawatLengkapTab.Semua)
        ReaderReturn.SholawatLengkapKumpulan -> AppOverlay.SholawatLengkap(SholawatLengkapTab.Kumpulan)
        ReaderReturn.Favorites -> AppOverlay.Favorites
        is ReaderReturn.KindList -> AppOverlay.SholawatKindList(target.kind)
    }
}

@Composable
internal fun AppOverlayHost(
    overlay: AppOverlay,
    settings: UserSettings,
    catalog: SholawatCatalog?,
    sholawatUserState: SholawatUserState,
    sholawatPacksState: MajmukPacksUiState,
    majmukPackActions: MajmukPackActions,
    tasbihState: TasbihState,
    musicUserState: MusicUserState,
    musicPlayerState: MusicPlayerState,
    musicDownloadTasks: Map<String, MusicDownloadTask>,
    musicActions: MusicActions,
    calendarToday: CalendarGregorianDate,
    actions: AppOverlayActions,
) {
    val context = LocalContext.current
    when (overlay) {
        AppOverlay.Settings -> SettingsScreen(
            settings = settings,
            catalog = catalog,
            sholawatPacks = sholawatPacksState,
            majmukPackActions = majmukPackActions,
            onUpdateLocation = actions.updateLocation,
            onUpdatePrayer = actions.updatePrayer,
            onUpdateNotifications = actions.updateNotifications,
            onUpdateAppearance = actions.updateAppearance,
            onUpdateGeneral = actions.updateGeneral,
            onUpdatePerformance = actions.updatePerformance,
            onUpdateData = actions.updateData,
            onClearReadingHistory = actions.clearReadingHistory,
            onClearPrayerTracker = actions.clearPrayerTracker,
            onExportBackup = actions.exportBackup,
            onRestoreBackup = actions.restoreBackup,
            onReplayOnboarding = actions.replayOnboarding,
            onCheckAppUpdate = { AppUpdates.get(context).open() },
            onBack = actions.close,
        )

        AppOverlay.Calendar -> CalendarScreen(
            today = calendarToday,
            onBack = actions.close,
        )

        AppOverlay.Qibla -> QiblaScreen(
            location = settings.location,
            onBack = actions.close,
        )

        AppOverlay.Tasbih -> TasbihScreen(
            state = tasbihState,
            actions = actions.tasbih,
            onBack = actions.close,
        )

        AppOverlay.NowPlaying -> {
            val current = musicPlayerState.current
            if (current == null) {
                LaunchedEffect(Unit) { actions.close() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DiqotTheme.colors.canvas),
                )
            } else {
                NowPlayingScreen(
                    state = musicPlayerState,
                    isFavorite = musicUserState.favorites.any { it.videoId == current.videoId },
                    downloaded = musicUserState.downloads.firstOrNull { it.videoId == current.videoId },
                    downloadTask = musicDownloadTasks[current.videoId],
                    playlists = musicUserState.playlists,
                    actions = musicActions,
                    onBack = actions.close,
                )
            }
        }

        is AppOverlay.KumpulanDetail -> {
            val loaded = catalog
            val list = sholawatUserState.majelisLists.firstOrNull { it.id == overlay.listId }
            if (list == null) {
                LaunchedEffect(overlay.listId) {
                    actions.open(AppOverlay.SholawatLengkap(SholawatLengkapTab.Kumpulan))
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DiqotTheme.colors.canvas),
                )
            } else if (loaded != null) {
                KumpulanDetailScreen(
                    list = list,
                    catalog = loaded,
                    userState = sholawatUserState,
                    actions = actions.sholawatLibrary,
                    onBack = { actions.open(AppOverlay.SholawatLengkap(SholawatLengkapTab.Kumpulan)) },
                    onOpenReading = { readingId, session ->
                        actions.open(AppOverlay.Reader(readingId = readingId, session = session))
                    },
                )
            }
        }

        is AppOverlay.KumpulanEditor -> {
            val loaded = catalog
            if (loaded != null) {
                val existing = overlay.listId?.let { listId ->
                    sholawatUserState.majelisLists.firstOrNull { it.id == listId }
                }
                val tabKumpulan = AppOverlay.SholawatLengkap(SholawatLengkapTab.Kumpulan)
                val backTarget = if (overlay.returnToDetail && existing != null) {
                    AppOverlay.KumpulanDetail(existing.id)
                } else {
                    tabKumpulan
                }
                if (overlay.listId != null && existing == null) {
                    LaunchedEffect(overlay.listId) {
                        actions.open(tabKumpulan)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(DiqotTheme.colors.canvas),
                    )
                } else {
                    KumpulanEditorScreen(
                        existingList = existing,
                        catalog = loaded,
                        userState = sholawatUserState,
                        onBack = { actions.open(backTarget) },
                        onSave = actions.saveMajelisList,
                        onDelete = { listId ->
                            actions.deleteMajelisList(listId)
                            actions.open(tabKumpulan)
                        },
                        insertAtTop = settings.general.insertPosition == InsertPosition.Top,
                    )
                }
            }
        }

        is AppOverlay.NoteEditor -> {
            val existing = overlay.noteId?.let { noteId ->
                sholawatUserState.notes.firstOrNull { it.id == noteId }
            }
            val tabKumpulan = AppOverlay.SholawatLengkap(SholawatLengkapTab.Kumpulan)
            if (overlay.noteId != null && existing == null) {
                LaunchedEffect(overlay.noteId) {
                    actions.open(tabKumpulan)
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DiqotTheme.colors.canvas),
                )
            } else {
                NoteEditorScreen(
                    existing = existing,
                    lists = sholawatUserState.majelisLists,
                    actions = actions.sholawatLibrary,
                    onBack = { actions.open(tabKumpulan) },
                )
            }
        }

        is AppOverlay.SholawatLengkap -> {
            val loaded = catalog
            if (loaded != null) {
                SholawatLengkapScreen(
                    catalog = loaded,
                    userState = sholawatUserState,
                    actions = actions.sholawatLibrary,
                    pack = sholawatPacksState.forKind(SholawatKind.Sholawat),
                    packActions = majmukPackActions,
                    initialTab = overlay.initialTab,
                    onBack = actions.close,
                    onToggleFavorite = actions.toggleFavorite,
                    onOpenReading = { readingId, session ->
                        actions.open(
                            AppOverlay.Reader(
                                readingId = readingId,
                                session = session,
                                returnTo = ReaderReturn.SholawatLengkap,
                            ),
                        )
                    },
                    onCreateCustomReading = { actions.open(AppOverlay.SholawatCustomForm(null)) },
                    onEditCustomReading = { readingId ->
                        actions.open(AppOverlay.SholawatCustomForm(readingId))
                    },
                    onOpenKumpulan = { listId ->
                        actions.open(AppOverlay.KumpulanDetail(listId))
                    },
                    onCreateKumpulan = {
                        actions.open(AppOverlay.KumpulanEditor(listId = null))
                    },
                    onEditKumpulan = { listId ->
                        actions.open(AppOverlay.KumpulanEditor(listId = listId))
                    },
                    onOpenNote = { noteId ->
                        actions.open(AppOverlay.NoteEditor(noteId))
                    },
                )
            }
        }

        is AppOverlay.SholawatCustomForm -> {
            val existing = overlay.readingId?.let { readingId ->
                sholawatUserState.customReadings.firstOrNull { it.id == readingId }
            }
            if (overlay.readingId != null && existing == null) {
                LaunchedEffect(overlay.readingId) {
                    actions.open(AppOverlay.SholawatLengkap(SholawatLengkapTab.Semua))
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DiqotTheme.colors.canvas),
                )
            } else {
                SholawatCustomFormScreen(
                    existing = existing,
                    actions = actions.sholawatLibrary,
                    onBack = { actions.open(AppOverlay.SholawatLengkap(SholawatLengkapTab.Semua)) },
                )
            }
        }

        is AppOverlay.SholawatKindList -> {
            BackHandler(onBack = actions.close)
            val loaded = catalog
            if (loaded != null) {
                SholawatKindListScreen(
                    kind = overlay.kind,
                    catalog = loaded,
                    pack = sholawatPacksState.forKind(overlay.kind),
                    userState = sholawatUserState,
                    actions = majmukPackActions,
                    onBack = actions.close,
                    onOpenSholawatLengkap = { actions.open(AppOverlay.SholawatLengkap(SholawatLengkapTab.Semua)) },
                    onOpenReading = { readingId, session ->
                        actions.open(
                            AppOverlay.Reader(
                                readingId = readingId,
                                session = session,
                                returnTo = ReaderReturn.KindList(overlay.kind),
                            ),
                        )
                    },
                )
            }
        }

        AppOverlay.Favorites -> {
            BackHandler(onBack = actions.close)
            val loaded = catalog
            if (loaded != null) {
                FavoritesScreen(
                    catalog = loaded,
                    userState = sholawatUserState,
                    onBack = actions.close,
                    onOpenReading = { readingId, session ->
                        actions.open(
                            AppOverlay.Reader(
                                readingId = readingId,
                                session = session,
                                returnTo = ReaderReturn.Favorites,
                            ),
                        )
                    },
                )
            }
        }

        is AppOverlay.Reader -> {
            val loaded = catalog
            if (loaded != null) {
                val catalogReadings = remember(loaded) { loaded.readings() }
                val originalTitle = remember(
                    overlay.readingId,
                    loaded,
                    sholawatUserState.customReadings,
                ) {
                    loaded.reading(overlay.readingId)?.title
                        ?: sholawatUserState.customReadings
                            .firstOrNull { it.id == overlay.readingId }
                            ?.title
                }
                val reading = remember(
                    overlay.readingId,
                    loaded,
                    sholawatUserState.customReadings,
                    sholawatUserState.editedTitles,
                ) {
                    val base = loaded.reading(overlay.readingId)
                        ?: sholawatUserState.customReadings
                            .firstOrNull { it.id == overlay.readingId }
                            ?.toReaderDetail()
                    base?.copy(
                        title = displayTitle(
                            base.title,
                            base.id,
                            sholawatUserState.editedTitles,
                        ),
                    )
                }
                ReaderScreen(
                    reading = reading,
                    originalTitle = originalTitle ?: reading?.title.orEmpty(),
                    catalogReadings = catalogReadings,
                    packageInfo = loaded.infoFor(overlay.readingId) ?: loaded.info,
                    userState = sholawatUserState,
                    session = overlay.session,
                    onBack = {
                        val back = readerBackOverlay(overlay)
                        if (back == null) actions.close() else actions.open(back)
                    },
                    onOpenReading = { nextId, nextSession ->
                        actions.open(
                            AppOverlay.Reader(
                                readingId = nextId,
                                session = nextSession ?: overlay.session,
                                returnTo = overlay.returnTo,
                            ),
                        )
                    },
                    onToggleFavorite = actions.toggleFavorite,
                    onSaveBookmark = actions.saveBookmark,
                    onRemoveBookmark = actions.removeBookmark,
                    onUpdateReaderPreferences = actions.updateReaderPreferences,
                    onRecordOpened = actions.recordOpened,
                )
            }
        }
    }
}
