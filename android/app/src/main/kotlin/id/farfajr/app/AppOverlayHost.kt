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
import id.farfajr.feature.calendar.CalendarScreen
import id.farfajr.feature.qibla.QiblaScreen
import id.farfajr.feature.settings.SettingsScreen
import id.farfajr.feature.sholawat.FavoritesScreen
import id.farfajr.feature.sholawat.MajelisEditorScreen
import id.farfajr.feature.sholawat.MajelisListScreen
import id.farfajr.feature.sholawat.ReaderScreen
import id.farfajr.feature.sholawat.ReaderSession
import id.farfajr.feature.sholawat.SholawatCustomFormScreen
import id.farfajr.feature.sholawat.SholawatKindListScreen
import id.farfajr.feature.sholawat.SholawatLengkapScreen
import id.farfajr.feature.sholawat.SholawatLengkapTab
import id.farfajr.feature.sholawat.SholawatLibraryActions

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
)

private fun readerBackOverlay(overlay: AppOverlay.Reader): AppOverlay? {
    if (overlay.returnTo == ReaderReturn.SholawatLengkapKumpulan) {
        return AppOverlay.SholawatLengkap(SholawatLengkapTab.Kumpulan)
    }
    if (overlay.session?.isKumpulan == true) return AppOverlay.MajelisList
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

        AppOverlay.MajelisList -> {
            val loaded = catalog
            if (loaded != null) {
                MajelisListScreen(
                    catalog = loaded,
                    userState = sholawatUserState,
                    onBack = actions.close,
                    onOpenReading = { readingId, session ->
                        actions.open(AppOverlay.Reader(readingId = readingId, session = session))
                    },
                    onCreateList = { actions.open(AppOverlay.MajelisEditor(listId = null)) },
                    onEditList = { listId -> actions.open(AppOverlay.MajelisEditor(listId = listId)) },
                )
            }
        }

        is AppOverlay.MajelisEditor -> {
            val loaded = catalog
            if (loaded != null) {
                val backTarget = if (overlay.returnToKumpulanTab) {
                    AppOverlay.SholawatLengkap(SholawatLengkapTab.Kumpulan)
                } else {
                    AppOverlay.MajelisList
                }
                val existing = overlay.listId?.let { listId ->
                    sholawatUserState.majelisLists.firstOrNull { it.id == listId }
                }
                if (overlay.listId != null && existing == null) {
                    LaunchedEffect(overlay.listId) {
                        actions.open(backTarget)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(FarFajrTheme.colors.canvas),
                    )
                } else {
                    MajelisEditorScreen(
                        existingList = existing,
                        catalog = loaded,
                        onBack = { actions.open(backTarget) },
                        onSave = actions.saveMajelisList,
                        onDelete = actions.deleteMajelisList,
                        insertAtTop = settings.general.insertPosition == InsertPosition.Top,
                    )
                }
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
                    onStartKumpulan = { _, session ->
                        val firstId = session.readingIds.firstOrNull()
                        if (firstId != null) {
                            actions.open(
                                AppOverlay.Reader(
                                    readingId = firstId,
                                    session = session,
                                    returnTo = ReaderReturn.SholawatLengkapKumpulan,
                                ),
                            )
                        }
                    },
                    onCreateKumpulan = {
                        actions.open(AppOverlay.MajelisEditor(listId = null, returnToKumpulanTab = true))
                    },
                    onEditKumpulan = { listId ->
                        actions.open(AppOverlay.MajelisEditor(listId = listId, returnToKumpulanTab = true))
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
                val reading = remember(
                    overlay.readingId,
                    loaded,
                    sholawatUserState.customReadings,
                    sholawatUserState.editedTitles,
                ) {
                    loaded.reading(overlay.readingId)
                        ?: sholawatUserState.customReadings
                            .firstOrNull { it.id == overlay.readingId }
                            ?.toReaderDetail()
                            ?.let { detail ->
                                detail.copy(
                                    title = displayTitle(
                                        detail.title,
                                        detail.id,
                                        sholawatUserState.editedTitles,
                                    ),
                                )
                            }
                }
                ReaderScreen(
                    reading = reading,
                    packageInfo = loaded.info,
                    userState = sholawatUserState,
                    session = overlay.session,
                    onBack = {
                        val back = readerBackOverlay(overlay)
                        if (back == null) actions.close() else actions.open(back)
                    },
                    onOpenReading = { nextId ->
                        actions.open(
                            AppOverlay.Reader(
                                readingId = nextId,
                                session = overlay.session,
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
