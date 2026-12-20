package id.farfajr.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrGlassBottomNav
import id.farfajr.core.designsystem.components.FarFajrNavItem
import id.farfajr.core.designsystem.components.LocalFarFajrPageMirror
import id.farfajr.core.designsystem.components.farFajrMirrorSource
import id.farfajr.core.designsystem.components.rememberFarFajrPageMirror
import id.farfajr.core.preferences.SettingsRepository
import id.farfajr.core.preferences.UserSettings
import id.farfajr.core.sholawat.SholawatCatalog
import id.farfajr.core.sholawat.SholawatRepository
import id.farfajr.core.sholawat.SholawatUserState
import id.farfajr.feature.home.HomeScreen
import id.farfajr.feature.profile.ProfileScreen
import id.farfajr.feature.settings.SettingsScreen
import id.farfajr.feature.sholawat.MajelisEditorScreen
import id.farfajr.feature.sholawat.MajelisListScreen
import id.farfajr.feature.sholawat.MajelisSession
import id.farfajr.feature.sholawat.ReaderScreen
import id.farfajr.feature.sholawat.SholawatCatalogScreen
import id.farfajr.platform.alarm.PrayerAlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AppTab(
    val label: String,
    val iconOutline: ImageVector,
    val iconFilled: ImageVector,
) {
    Beranda("Beranda", FarFajrIcons.HomeOutline, FarFajrIcons.HomeFilled),
    Sholawat("Sholawat", FarFajrIcons.LibraryOutline, FarFajrIcons.LibraryFilled),
    Saya("Saya", FarFajrIcons.PersonOutline, FarFajrIcons.PersonFilled),
}

private sealed interface AppOverlay {
    data object Settings : AppOverlay
    data object MajelisList : AppOverlay
    data class MajelisEditor(val listId: String?) : AppOverlay
    data class Reader(val readingId: String, val majelis: MajelisSession?) : AppOverlay
}

@Composable
fun FarFajrApp() {
    val context = LocalContext.current
    val settingsRepository = remember { SettingsRepository(context) }
    val sholawatRepository = remember { SholawatRepository(context) }
    val alarmScheduler = remember { PrayerAlarmScheduler(context) }
    val scope = rememberCoroutineScope()
    val pageMirror = rememberFarFajrPageMirror()

    var settings by remember { mutableStateOf(UserSettings()) }
    var tab by remember { mutableStateOf(AppTab.Beranda) }
    var overlay by remember { mutableStateOf<AppOverlay?>(null) }
    var searchFocusToken by remember { mutableIntStateOf(0) }
    var searchActive by remember { mutableStateOf(false) }
    val sholawatUserState by sholawatRepository.userState.collectAsState(initial = SholawatUserState())

    var catalog by remember { mutableStateOf<SholawatCatalog?>(null) }
    var catalogLoading by remember { mutableStateOf(false) }
    var catalogError by remember { mutableStateOf<String?>(null) }
    var catalogReloadToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(settingsRepository) {
        settingsRepository.settingsFlow.collect { settings = it }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching { alarmScheduler.rescheduleAll() }
        }
    }

    LaunchedEffect(catalogReloadToken) {
        if (catalog == null && !catalogLoading) {
            catalogLoading = true
            catalogError = null
            sholawatRepository.catalog()
                .onSuccess { loaded ->
                    catalog = loaded
                    catalogLoading = false
                }
                .onFailure { error ->
                    catalogError = error.message?.takeIf { it.isNotBlank() }
                        ?: "Terjadi kendala saat memuat Buku Sholawat."
                    catalogLoading = false
                }
        }
    }

    suspend fun persistAndReschedule(transform: (UserSettings) -> UserSettings) {
        settingsRepository.update(transform)
        withContext(Dispatchers.IO) {
            runCatching { alarmScheduler.rescheduleAll() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FarFajrTheme.colors.canvas),
    ) {
        when (val current = overlay) {
            null -> {
                // Catatan: konten tab TIDAK diberi LocalFarFajrPageMirror karena berada di dalam
                // mirror source yang sama (drawBackdrop tidak boleh merekam dirinya sendiri).
                // Tombol di dalam tab memakai fallback FarFajrGlassSurface (deformasi + kilau tetap aktif).
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .farFajrMirrorSource(pageMirror),
                ) {
                    when (tab) {
                        AppTab.Beranda -> HomeScreen(
                            settings = settings,
                            onOpenSettings = { overlay = AppOverlay.Settings },
                            onOpenSholawat = { tab = AppTab.Sholawat },
                            onSearchSholawat = {
                                searchFocusToken += 1
                                searchActive = true
                                tab = AppTab.Sholawat
                            },
                            onOpenMajelis = {
                                if (catalog != null) overlay = AppOverlay.MajelisList
                            },
                            majelisEnabled = catalog != null,
                            onResolvedLocationName = { resolvedName ->
                                scope.launch {
                                    settingsRepository.update { current ->
                                        if (current.location.name.isBlank() ||
                                            current.location.name.equals("Lokasi saat ini", ignoreCase = true) ||
                                            current.location.name.equals("Lokasi GPS", ignoreCase = true)
                                        ) {
                                            current.copy(location = current.location.copy(name = resolvedName))
                                        } else {
                                            current
                                        }
                                    }
                                }
                            },
                        )

                        AppTab.Sholawat -> SholawatCatalogScreen(
                            catalog = catalog,
                            loading = catalogLoading,
                            errorMessage = catalogError,
                            userState = sholawatUserState,
                            onRetry = { catalogReloadToken += 1 },
                            onOpenReading = { readingId ->
                                overlay = AppOverlay.Reader(readingId = readingId, majelis = null)
                            },
                            onOpenMajelis = {
                                if (catalog != null) overlay = AppOverlay.MajelisList
                            },
                            searchFocusToken = searchFocusToken,
                        )

                        AppTab.Saya -> ProfileScreen(
                            settings = settings,
                            sholawatUserState = sholawatUserState,
                            onOpenSettings = { overlay = AppOverlay.Settings },
                            onOpenSholawat = { tab = AppTab.Sholawat },
                        )
                    }
                }

                CompositionLocalProvider(LocalFarFajrPageMirror provides pageMirror) {
                    FarFajrGlassBottomNav(
                        items = AppTab.entries.map {
                            FarFajrNavItem(
                                label = it.label,
                                iconOutline = it.iconOutline,
                                iconFilled = it.iconFilled,
                            )
                        },
                        selectedIndex = tab.ordinal,
                        onSelect = { index ->
                            val next = AppTab.entries[index]
                            tab = next
                            if (next != AppTab.Sholawat) searchActive = false
                        },
                        onSearch = {
                            searchFocusToken += 1
                            searchActive = true
                            tab = AppTab.Sholawat
                        },
                        searchSelected = searchActive && tab == AppTab.Sholawat,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 12.dp),
                    )
                }

                BackHandler(enabled = tab != AppTab.Beranda) {
                    tab = AppTab.Beranda
                    searchActive = false
                }
            }

            AppOverlay.Settings -> SettingsScreen(
                settings = settings,
                onUpdateLocation = { location ->
                    scope.launch {
                        persistAndReschedule { it.copy(location = location) }
                    }
                },
                onUpdatePrayer = { prayer ->
                    scope.launch {
                        persistAndReschedule { it.copy(prayer = prayer) }
                    }
                },
                onUpdateNotifications = { notifications ->
                    scope.launch {
                        persistAndReschedule { it.copy(notifications = notifications) }
                    }
                },
                onBack = { overlay = null },
            )

            AppOverlay.MajelisList -> {
                val loaded = catalog
                if (loaded != null) {
                    MajelisListScreen(
                        catalog = loaded,
                        userState = sholawatUserState,
                        onBack = { overlay = null },
                        onOpenReading = { readingId, session ->
                            overlay = AppOverlay.Reader(readingId = readingId, majelis = session)
                        },
                        onCreateList = { overlay = AppOverlay.MajelisEditor(listId = null) },
                        onEditList = { listId -> overlay = AppOverlay.MajelisEditor(listId = listId) },
                    )
                }
            }

            is AppOverlay.MajelisEditor -> {
                val loaded = catalog
                if (loaded != null) {
                    val existing = current.listId?.let { listId ->
                        sholawatUserState.majelisLists.firstOrNull { it.id == listId }
                    }
                    if (current.listId != null && existing == null) {
                        LaunchedEffect(current.listId) {
                            overlay = AppOverlay.MajelisList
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
                            onBack = { overlay = AppOverlay.MajelisList },
                            onSave = { list ->
                                scope.launch { sholawatRepository.saveMajelisList(list) }
                            },
                            onDelete = { listId ->
                                scope.launch { sholawatRepository.deleteMajelisList(listId) }
                            },
                        )
                    }
                }
            }

            is AppOverlay.Reader -> {
                val loaded = catalog
                if (loaded != null) {
                    val reading = remember(current.readingId, loaded) {
                        loaded.reading(current.readingId)
                    }
                    ReaderScreen(
                        reading = reading,
                        packageInfo = loaded.info,
                        userState = sholawatUserState,
                        majelis = current.majelis,
                        onBack = {
                            overlay = if (current.majelis != null) AppOverlay.MajelisList else null
                        },
                        onOpenReading = { nextId ->
                            overlay = AppOverlay.Reader(readingId = nextId, majelis = current.majelis)
                        },
                        onToggleFavorite = { readingId ->
                            scope.launch { sholawatRepository.toggleFavorite(readingId) }
                        },
                        onSaveBookmark = { bookmark ->
                            scope.launch { sholawatRepository.saveBookmark(bookmark) }
                        },
                        onRemoveBookmark = { readingId, passageIndex ->
                            scope.launch { sholawatRepository.removeBookmark(readingId, passageIndex) }
                        },
                        onUpdateReaderPreferences = { transform ->
                            scope.launch { sholawatRepository.updateReaderPreferences(transform) }
                        },
                        onRecordOpened = { readingId ->
                            scope.launch { sholawatRepository.recordOpened(readingId) }
                        },
                    )
                }
            }
        }
    }
}
