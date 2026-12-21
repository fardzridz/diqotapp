package id.farfajr.app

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
import id.farfajr.feature.calendar.CalendarScreen
import id.farfajr.feature.qibla.QiblaScreen
import id.farfajr.feature.settings.SettingsScreen
import id.farfajr.feature.sholawat.MajelisEditorScreen
import id.farfajr.feature.sholawat.MajelisListScreen
import id.farfajr.feature.sholawat.ReaderScreen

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
)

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
                        actions.open(AppOverlay.Reader(readingId = readingId, majelis = session))
                    },
                    onCreateList = { actions.open(AppOverlay.MajelisEditor(listId = null)) },
                    onEditList = { listId -> actions.open(AppOverlay.MajelisEditor(listId = listId)) },
                )
            }
        }

        is AppOverlay.MajelisEditor -> {
            val loaded = catalog
            if (loaded != null) {
                val existing = overlay.listId?.let { listId ->
                    sholawatUserState.majelisLists.firstOrNull { it.id == listId }
                }
                if (overlay.listId != null && existing == null) {
                    LaunchedEffect(overlay.listId) {
                        actions.open(AppOverlay.MajelisList)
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
                        onBack = { actions.open(AppOverlay.MajelisList) },
                        onSave = actions.saveMajelisList,
                        onDelete = actions.deleteMajelisList,
                        insertAtTop = settings.general.insertPosition == InsertPosition.Top,
                    )
                }
            }
        }

        is AppOverlay.Reader -> {
            val loaded = catalog
            if (loaded != null) {
                val reading = remember(overlay.readingId, loaded) {
                    loaded.reading(overlay.readingId)
                }
                ReaderScreen(
                    reading = reading,
                    packageInfo = loaded.info,
                    userState = sholawatUserState,
                    majelis = overlay.majelis,
                    onBack = {
                        if (overlay.majelis != null) {
                            actions.open(AppOverlay.MajelisList)
                        } else {
                            actions.close()
                        }
                    },
                    onOpenReading = { nextId ->
                        actions.open(AppOverlay.Reader(readingId = nextId, majelis = overlay.majelis))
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
