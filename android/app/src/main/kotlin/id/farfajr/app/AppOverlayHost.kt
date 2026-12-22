package id.farfajr.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.nativebridge.CalendarGregorianDate
import id.farfajr.core.preferences.AppearanceSettings
import id.farfajr.core.preferences.DataSettings
import id.farfajr.core.preferences.GeneralSettings
import id.farfajr.core.preferences.InsertPosition
import id.farfajr.core.preferences.LocationSettings
import id.farfajr.core.preferences.PerformanceSettings
import id.farfajr.core.preferences.PrayerCalculationSettings
import id.farfajr.core.preferences.PrayerNotificationSettings
import id.farfajr.core.preferences.UserSettings
import id.farfajr.core.sholawat.MajelisList
import id.farfajr.core.sholawat.ReaderPreferences
import id.farfajr.core.sholawat.SholawatBookmark
import id.farfajr.core.sholawat.SholawatCatalog
import id.farfajr.core.sholawat.SholawatUserState
import id.farfajr.core.sholawat.displayTitle
import id.farfajr.core.sholawat.toReaderDetail
import id.farfajr.core.tasbih.TasbihState
import id.farfajr.feature.calendar.CalendarScreen
import id.farfajr.feature.qibla.QiblaScreen
import id.farfajr.feature.settings.SettingsScreen
import id.farfajr.feature.sholawat.FavoritesScreen
import id.farfajr.feature.sholawat.KumpulanDetailScreen
import id.farfajr.feature.sholawat.KumpulanEditorScreen
import id.farfajr.feature.sholawat.NoteEditorScreen
import id.farfajr.feature.sholawat.ReaderScreen
import id.farfajr.feature.sholawat.SholawatCustomFormScreen
import id.farfajr.feature.sholawat.SholawatKindListScreen
import id.farfajr.feature.sholawat.SholawatLengkapScreen
import id.farfajr.feature.sholawat.SholawatLengkapTab
import id.farfajr.feature.sholawat.SholawatLibraryActions
import id.farfajr.feature.tasbih.TasbihActions
import id.farfajr.feature.tasbih.TasbihScreen

/** Aksi yang dipakai layar overlay agar [FarFajrApp] tetap fokus pada state tingkat aplikasi. */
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
    tasbihState: TasbihState,
    calendarToday: CalendarGregorianDate,
    actions: AppOverlayActions,
) {
    when (overlay) {
        AppOverlay.Settings -> SettingsScreen(
            settings = settings,
            catalog = catalog,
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
                        .background(FarFajrTheme.colors.canvas),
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
                            .background(FarFajrTheme.colors.canvas),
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
                        .background(FarFajrTheme.colors.canvas),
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
                        .background(FarFajrTheme.colors.canvas),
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
                    userState = sholawatUserState,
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
                    packageInfo = loaded.info,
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
