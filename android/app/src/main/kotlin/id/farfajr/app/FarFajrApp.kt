package id.farfajr.app

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrEffects
import id.farfajr.core.designsystem.components.FarFajrGlassBottomNav
import id.farfajr.core.designsystem.components.FarFajrNavItem
import id.farfajr.core.designsystem.components.FarFajrTabLabelMode
import id.farfajr.core.designsystem.components.LocalFarFajrEffects
import id.farfajr.core.designsystem.components.LocalFarFajrPageMirror
import id.farfajr.core.designsystem.components.farFajrMirrorSource
import id.farfajr.core.designsystem.components.rememberFarFajrPageMirror
import id.farfajr.core.preferences.AppearanceSettings
import id.farfajr.core.preferences.DataSettings
import id.farfajr.core.preferences.GeneralSettings
import id.farfajr.core.preferences.InsertPosition
import id.farfajr.core.preferences.LocationSettings
import id.farfajr.core.preferences.PerformanceSettings
import id.farfajr.core.preferences.PrayerCalculationSettings
import id.farfajr.core.preferences.PrayerNotificationSettings
import id.farfajr.core.preferences.RenderQuality
import id.farfajr.core.preferences.SettingsRepository
import id.farfajr.core.preferences.TabLabelMode
import id.farfajr.core.preferences.ThemeMode
import id.farfajr.core.preferences.UserSettings
import id.farfajr.core.preferences.detectDeviceTier
import id.farfajr.core.nativebridge.CalendarGregorianDate
import id.farfajr.core.preferences.effective
import id.farfajr.core.sholawat.SholawatCatalog
import id.farfajr.core.sholawat.SholawatRepository
import id.farfajr.core.sholawat.SholawatUserState
import id.farfajr.feature.calendar.CalendarScreen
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
import java.time.LocalDate
import java.time.ZoneId

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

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
    data object Calendar : AppOverlay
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
    val view = LocalView.current

    val loadedSettings by settingsRepository.settingsFlow.collectAsState(initial = null)
    val fallbackSettings = remember { UserSettings() }
    val settings = loadedSettings ?: fallbackSettings
    var tab by remember { mutableStateOf(AppTab.Beranda) }
    var tabRestored by remember { mutableStateOf(false) }
    var overlay by remember { mutableStateOf<AppOverlay?>(null) }
    var searchFocusToken by remember { mutableIntStateOf(0) }
    var searchActive by remember { mutableStateOf(false) }
    val sholawatUserState by sholawatRepository.userState.collectAsState(initial = SholawatUserState())

    val deviceTier = remember {
        val activityManager = context.getSystemService(ActivityManager::class.java)
        detectDeviceTier(
            memoryClassMb = activityManager?.memoryClass ?: 256,
            isLowRamDevice = activityManager?.isLowRamDevice ?: false,
        )
    }
    val effectivePerformance = remember(settings.performance, deviceTier) {
        settings.performance.effective(deviceTier)
    }
    val effectFlags = effectivePerformance.effects
    val designEffects = remember(effectFlags) {
        FarFajrEffects(
            blur = effectFlags.blur,
            lens = effectFlags.lens,
            chromatic = effectFlags.chromatic,
            highlight = effectFlags.highlight,
            tab = effectFlags.tab,
            marquee = effectFlags.marquee,
            haptic = effectFlags.haptic,
            rich = effectivePerformance.renderQuality == RenderQuality.Normal,
        )
    }
    val darkTheme = when (settings.appearance.themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    DisposableEffect(settings.appearance.keepScreenOn) {
        view.keepScreenOn = settings.appearance.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }
    // Ikon status bar & navigation bar mengikuti tema terang/gelap pilihan pengguna.
    LaunchedEffect(darkTheme) {
        val activity = context.findActivity() ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(activity.window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }

    var catalog by remember { mutableStateOf<SholawatCatalog?>(null) }
    var catalogLoading by remember { mutableStateOf(false) }
    var catalogError by remember { mutableStateOf<String?>(null) }
    var catalogReloadToken by remember { mutableIntStateOf(0) }
    var catalogRequested by remember { mutableStateOf(false) }
    var pendingMajelisOpen by remember { mutableStateOf(false) }

    // Tanggal "hari ini" untuk Kalender mengikuti pengaturan "Tanggal ikut zona ponsel".
    val calendarZone = if (settings.general.dateFollowsPhoneZone) {
        ZoneId.systemDefault()
    } else {
        runCatching { ZoneId.of(settings.location.timezone) }.getOrDefault(ZoneId.systemDefault())
    }
    val calendarDate = LocalDate.now(calendarZone)
    val calendarToday = CalendarGregorianDate(
        year = calendarDate.year,
        month = calendarDate.monthValue,
        day = calendarDate.dayOfMonth,
    )

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching { alarmScheduler.rescheduleAll() }
        }
    }

    // Pulihkan tab terakhir saat pengaturan selesai dimuat (bila opsi aktif).
    LaunchedEffect(loadedSettings) {
        val loaded = loadedSettings
        if (loaded != null && !tabRestored) {
            tabRestored = true
            if (loaded.appearance.resumeLastTab) {
                val restored = AppTab.entries.getOrElse(loaded.appearance.lastTabOrdinal) { AppTab.Beranda }
                tab = restored
                if (restored == AppTab.Sholawat) catalogRequested = true
            }
        }
    }

    // Paket Sholawat dimuat awal saat "Muat Beranda lebih awal" aktif, atau saat tab Sholawat dibuka.
    LaunchedEffect(catalogReloadToken, effectFlags.preload, catalogRequested) {
        if (catalog == null && !catalogLoading && (effectFlags.preload || catalogRequested)) {
            catalogLoading = true
            catalogError = null
            sholawatRepository.catalog()
                .onSuccess { loaded ->
                    catalog = loaded
                    catalogLoading = false
                    if (pendingMajelisOpen) {
                        pendingMajelisOpen = false
                        overlay = AppOverlay.MajelisList
                    }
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

    fun selectTab(next: AppTab) {
        tab = next
        if (next != AppTab.Sholawat) searchActive = false
        if (next == AppTab.Sholawat) catalogRequested = true
        if (settings.appearance.resumeLastTab) {
            scope.launch {
                settingsRepository.update { current ->
                    current.copy(appearance = current.appearance.copy(lastTabOrdinal = next.ordinal))
                }
            }
        }
    }

    FarFajrTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(LocalFarFajrEffects provides designEffects) {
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
                                    onOpenSettings = {
                                        catalogRequested = true
                                        overlay = AppOverlay.Settings
                                    },
                                    onOpenSholawat = {
                                        catalogRequested = true
                                        tab = AppTab.Sholawat
                                    },
                                    onOpenCalendar = { overlay = AppOverlay.Calendar },
                                    onOpenMajelis = {
                                        when {
                                            catalog != null -> overlay = AppOverlay.MajelisList
                                            else -> {
                                                pendingMajelisOpen = true
                                                catalogRequested = true
                                                if (catalogError != null && !catalogLoading) catalogReloadToken += 1
                                            }
                                        }
                                    },
                                    majelisEnabled = true,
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
                                    onOpenSettings = {
                                        catalogRequested = true
                                        overlay = AppOverlay.Settings
                                    },
                                    onOpenSholawat = {
                                        catalogRequested = true
                                        tab = AppTab.Sholawat
                                    },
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
                                    selectTab(AppTab.entries[index])
                                },
                                onSearch = {
                                    catalogRequested = true
                                    searchFocusToken += 1
                                    searchActive = true
                                    selectTab(AppTab.Sholawat)
                                },
                                searchSelected = searchActive && tab == AppTab.Sholawat,
                                labelMode = when (settings.appearance.tabLabelMode) {
                                    TabLabelMode.All -> FarFajrTabLabelMode.All
                                    TabLabelMode.ActiveOnly -> FarFajrTabLabelMode.ActiveOnly
                                    TabLabelMode.None -> FarFajrTabLabelMode.None
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(bottom = 12.dp),
                            )
                        }

                        BackHandler(enabled = tab != AppTab.Beranda) {
                            selectTab(AppTab.Beranda)
                        }
                    }

                    AppOverlay.Settings -> SettingsScreen(
                        settings = settings,
                        catalog = catalog,
                        onUpdateLocation = { location: LocationSettings ->
                            scope.launch { persistAndReschedule { it.copy(location = location) } }
                        },
                        onUpdatePrayer = { prayer: PrayerCalculationSettings ->
                            scope.launch { persistAndReschedule { it.copy(prayer = prayer) } }
                        },
                        onUpdateNotifications = { notifications: PrayerNotificationSettings ->
                            scope.launch { persistAndReschedule { it.copy(notifications = notifications) } }
                        },
                        onUpdateAppearance = { appearance: AppearanceSettings ->
                            scope.launch {
                                settingsRepository.update { currentSettings ->
                                    var next = appearance
                                    if (next.resumeLastTab && !currentSettings.appearance.resumeLastTab) {
                                        next = next.copy(lastTabOrdinal = tab.ordinal)
                                    }
                                    currentSettings.copy(appearance = next)
                                }
                            }
                        },
                        onUpdateGeneral = { general: GeneralSettings ->
                            scope.launch { persistAndReschedule { it.copy(general = general) } }
                        },
                        onUpdatePerformance = { performance: PerformanceSettings ->
                            scope.launch { settingsRepository.update { it.copy(performance = performance) } }
                        },
                        onUpdateData = { data: DataSettings ->
                            scope.launch { settingsRepository.update { it.copy(data = data) } }
                        },
                        onClearReadingHistory = {
                            scope.launch { sholawatRepository.clearHistory() }
                        },
                        onExportBackup = {
                            BackupCodec.encode(settings, sholawatUserState)
                        },
                        onRestoreBackup = { raw, settingsOnly ->
                            runCatching {
                                val payload = BackupCodec.decode(raw).getOrThrow()
                                withContext(Dispatchers.IO) {
                                    settingsRepository.update { payload.settings }
                                    if (!settingsOnly) {
                                        sholawatRepository.replaceUserState(payload.sholawat)
                                    }
                                    runCatching { alarmScheduler.rescheduleAll() }
                                }
                                if (settingsOnly) {
                                    "Pengaturan berhasil dipulihkan."
                                } else {
                                    "Cadangan berhasil dipulihkan."
                                }
                            }.fold(
                                onSuccess = { Result.success(it) },
                                onFailure = { Result.failure(it) },
                            )
                        },
                        onBack = { overlay = null },
                    )

                    AppOverlay.Calendar -> CalendarScreen(
                        today = calendarToday,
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
                                    insertAtTop = settings.general.insertPosition == InsertPosition.Top,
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
                                    if (settings.data.saveReadingHistory) {
                                        scope.launch { sholawatRepository.recordOpened(readingId) }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
