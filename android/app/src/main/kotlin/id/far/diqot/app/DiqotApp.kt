package id.far.diqot.app

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotBottomBarMode
import id.far.diqot.core.designsystem.components.DiqotBottomSheetHost
import id.far.diqot.core.designsystem.components.DiqotBottomSheetHostState
import id.far.diqot.core.designsystem.components.DiqotEffects
import id.far.diqot.core.designsystem.components.DiqotMorphBottomBar
import id.far.diqot.core.designsystem.components.DiqotNavItem
import id.far.diqot.core.designsystem.components.DiqotTabLabelMode
import id.far.diqot.core.designsystem.components.LocalDiqotBottomSheetHost
import id.far.diqot.core.designsystem.components.LocalDiqotEffects
import id.far.diqot.core.designsystem.components.LocalDiqotPageMirror
import id.far.diqot.core.designsystem.components.diqotHorizontalSwipe
import id.far.diqot.core.designsystem.components.diqotMirrorSource
import id.far.diqot.core.designsystem.components.rememberDiqotPageMirror
import id.far.diqot.core.music.MusicCodec
import id.far.diqot.core.music.MusicModuleState
import id.far.diqot.core.preferences.RenderQuality
import id.far.diqot.core.preferences.SettingsRepository
import id.far.diqot.core.preferences.TabLabelMode
import id.far.diqot.core.preferences.ThemeMode
import id.far.diqot.core.preferences.UserSettings
import id.far.diqot.core.preferences.WorshipTrackerRepository
import id.far.diqot.core.preferences.dateZone
import id.far.diqot.core.preferences.detectDeviceTier
import id.far.diqot.core.preferences.effective
import id.far.diqot.core.preferences.isGenericLocationName
import id.far.diqot.core.nativebridge.CalendarGregorianDate
import id.far.diqot.core.sholawat.MajmukPackActions
import id.far.diqot.core.sholawat.MajmukPacksUiState
import id.far.diqot.core.sholawat.SholawatCatalog
import id.far.diqot.core.sholawat.SholawatRepository
import id.far.diqot.core.sholawat.SholawatUserState
import id.far.diqot.core.tasbih.TasbihRepository
import id.far.diqot.core.tasbih.TasbihState
import id.far.diqot.feature.home.HomeScreen
import id.far.diqot.feature.music.AlhanMiniPlayerBackground
import id.far.diqot.feature.music.AlhanMiniPlayerContent
import id.far.diqot.feature.music.AlhanNavCover
import id.far.diqot.feature.music.MusicRootScreen
import id.far.diqot.feature.music.MusicTab
import id.far.diqot.feature.music.NowPlayingMorphHost
import id.far.diqot.feature.music.toMiniPlayerUiState
import id.far.diqot.feature.profile.ProfileScreen
import id.far.diqot.feature.sholawat.SholawatHubScreen
import id.far.diqot.feature.sholawat.SholawatLibraryActions
import id.far.diqot.feature.tasbih.TasbihActions
import id.far.diqot.core.common.validatePrayerSchedule
import id.far.diqot.platform.alarm.PrayerAlarmScheduler
import id.far.diqot.platform.widget.PrayerWidgetUpdater
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun DiqotApp(onReplayOnboarding: () -> Unit = {}) {
    val context = LocalContext.current
    val settingsRepository = remember { SettingsRepository(context) }
    val sholawatRepository = remember { SholawatRepository(context) }
    val tasbihRepository = remember { TasbihRepository(context) }
    val trackerRepository = remember { WorshipTrackerRepository(context) }
    val alarmScheduler = remember { PrayerAlarmScheduler(context) }
    val scope = rememberCoroutineScope()
    val pageMirror = rememberDiqotPageMirror()
    // Bottom sheet kaca: mirror khusus lapisan konten penuh (tab + overlay + bilah) saat sheet aktif.
    val sheetHost = remember { DiqotBottomSheetHostState() }
    val sheetMirror = if (sheetHost.isActive) rememberDiqotPageMirror() else null
    val view = LocalView.current

    val loadedSettings by settingsRepository.settingsFlow.collectAsState(initial = null)
    val fallbackSettings = remember { UserSettings() }
    val settings = loadedSettings ?: fallbackSettings
    val nav = rememberSaveable(saver = AppNavigationStateSaver) { AppNavigationState() }
    var tabRestored by rememberSaveable { mutableStateOf(false) }
    val sholawatUserState by sholawatRepository.userState.collectAsState(initial = SholawatUserState())
    val sholawatPacks by sholawatRepository.packsState.collectAsState(initial = MajmukPacksUiState())
    val tasbihState by tasbihRepository.state.collectAsState(initial = TasbihState())
    val trackerEntries by trackerRepository.entries.collectAsState(initial = emptyMap<String, Set<String>>())
    val music = rememberMusicAppController(context, scope, nav)
    val videoDownloader = remember { id.far.diqot.feature.music.VideoDownloaderController(context) }
    DisposableEffect(videoDownloader) {
        onDispose { videoDownloader.close() }
    }
    // State bar Alhan diangkat ke sini agar Mini Player & BottomNav dimiliki satu komponen.
    var isBarCollapsed by rememberSaveable { mutableStateOf(false) }
    val miniPlayerState = music.playerState.toMiniPlayerUiState()

    DisposableEffect(sholawatRepository) {
        onDispose { sholawatRepository.close() }
    }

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
        DiqotEffects(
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
    // --- Morph interaktif Mini Player ↔ Sedang Diputar (satu nilai progress 0..1) ---
    var morphProgress by remember { mutableFloatStateOf(0f) }
    var morphFromCollapsed by remember { mutableStateOf(false) }
    var morphDragging by remember { mutableStateOf(false) }
    var morphAnimJob by remember { mutableStateOf<Job?>(null) }
    val morphDensity = LocalDensity.current
    val morphConfiguration = LocalConfiguration.current
    val morphTravelPx = remember(morphDensity, morphConfiguration.screenHeightDp) {
        with(morphDensity) { morphConfiguration.screenHeightDp.dp.toPx() } * 0.5f
    }.coerceAtLeast(1f)

    fun cancelMorphAnimation() {
        morphAnimJob?.cancel()
        morphAnimJob = null
    }

    fun animateMorphTo(target: Float, onFinished: (() -> Unit)? = null) {
        cancelMorphAnimation()
        if (!designEffects.tab) {
            morphProgress = target
            onFinished?.invoke()
            return
        }
        morphAnimJob = scope.launch {
            animate(
                initialValue = morphProgress,
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
            ) { value, _ -> morphProgress = value }
            onFinished?.invoke()
        }
    }

    fun closeNowPlayingMorph() {
        if (nav.overlay != AppOverlay.NowPlaying) return
        morphDragging = false
        animateMorphTo(0f) {
            morphProgress = 0f
            morphFromCollapsed = false
            if (nav.overlay == AppOverlay.NowPlaying) nav.closeOverlay()
        }
    }

    fun openNowPlayingMorph(fromCollapsed: Boolean) {
        if (music.playerState.current == null) return
        if (nav.overlay != AppOverlay.NowPlaying) {
            morphFromCollapsed = fromCollapsed
            morphProgress = 0f
            nav.openOverlay(AppOverlay.NowPlaying)
        }
        morphDragging = false
        animateMorphTo(1f)
    }

    fun onMiniMorphDrag(upDistancePx: Float, fromCollapsed: Boolean) {
        if (music.playerState.current == null) return
        if (nav.overlay != AppOverlay.NowPlaying) {
            morphFromCollapsed = fromCollapsed
            morphProgress = 0f
            nav.openOverlay(AppOverlay.NowPlaying)
        }
        cancelMorphAnimation()
        morphDragging = true
        morphProgress = (upDistancePx / morphTravelPx).coerceIn(0f, 1f)
    }

    fun onMiniMorphRelease() {
        morphDragging = false
        if (nav.overlay != AppOverlay.NowPlaying) return
        if (morphProgress >= 0.35f) animateMorphTo(1f) else closeNowPlayingMorph()
    }

    fun onMiniMorphCancel() {
        morphDragging = false
        if (nav.overlay == AppOverlay.NowPlaying) closeNowPlayingMorph() else morphProgress = 0f
    }

    fun onCollapseDragStart() {
        if (nav.overlay != AppOverlay.NowPlaying) return
        cancelMorphAnimation()
        morphDragging = true
    }

    fun onCollapseDrag(deltaDownPx: Float) {
        if (!morphDragging) return
        morphProgress = (morphProgress - deltaDownPx / morphTravelPx).coerceIn(0f, 1f)
    }

    fun onCollapseDragEnd() {
        morphDragging = false
        if (nav.overlay != AppOverlay.NowPlaying) return
        if (morphProgress < 0.55f) closeNowPlayingMorph() else animateMorphTo(1f)
    }

    fun onCollapseDragCancel() {
        morphDragging = false
        if (nav.overlay == AppOverlay.NowPlaying) animateMorphTo(1f)
    }

    LaunchedEffect(nav.overlay) {
        if (nav.overlay == AppOverlay.NowPlaying) {
            if (morphProgress <= 0.001f && !morphDragging && morphAnimJob?.isActive != true) {
                openNowPlayingMorph(morphFromCollapsed)
            }
        } else {
            cancelMorphAnimation()
            morphProgress = 0f
            morphFromCollapsed = false
            morphDragging = false
        }
    }
    LaunchedEffect(music.playerState.current == null, nav.overlay) {
        if (nav.overlay == AppOverlay.NowPlaying && music.playerState.current == null) {
            cancelMorphAnimation()
            morphProgress = 0f
            morphFromCollapsed = false
            morphDragging = false
            nav.closeOverlay()
        }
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
    var catalogSignature by remember { mutableStateOf<String?>(null) }
    val installedPackSignature = remember(sholawatPacks) {
        sholawatPacks.packs.values
            .sortedBy { it.descriptor.packId }
            .joinToString("|") { "${it.packId}:${it.installedVersion.orEmpty()}:${it.readingCount}" }
    }
    // Katalog agregat memegang handle native; tutup instance lama setelah diganti katalog baru.
    DisposableEffect(catalog) {
        val current = catalog
        onDispose { current?.close() }
    }

    // Tanggal "hari ini" untuk Kalender mengikuti pengaturan "Tanggal ikut zona ponsel" dan
    // diperbarui otomatis saat tengah malam agar tidak basi bila aplikasi dibiarkan terbuka.
    val calendarZone = settings.dateZone()
    var calendarToday by remember(calendarZone) {
        val today = LocalDate.now(calendarZone)
        mutableStateOf(CalendarGregorianDate(today.year, today.monthValue, today.dayOfMonth))
    }
    LaunchedEffect(calendarZone) {
        while (true) {
            val today = LocalDate.now(calendarZone)
            calendarToday = CalendarGregorianDate(today.year, today.monthValue, today.dayOfMonth)
            val now = ZonedDateTime.now(calendarZone)
            val nextMidnight = today.plusDays(1).atStartOfDay(calendarZone)
            val waitMs = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L) + 250L
            delay(waitMs)
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching { trackerRepository.migrateLegacyPrefs() }
            runCatching { alarmScheduler.rescheduleAll() }
        }
    }

    // Segarkan widget Jadwal Sholat setiap pengaturan selesai dimuat / berubah.
    LaunchedEffect(loadedSettings) {
        if (loadedSettings != null) {
            withContext(Dispatchers.IO) {
                runCatching { PrayerWidgetUpdater.updateAll(context) }
            }
        }
    }

    // Pulihkan tab terakhir saat pengaturan selesai dimuat (bila opsi aktif).
    LaunchedEffect(loadedSettings) {
        val loaded = loadedSettings
        if (loaded != null && !tabRestored) {
            tabRestored = true
            if (loaded.appearance.resumeLastTab) {
                val restored = AppTab.entries.getOrElse(loaded.appearance.lastTabOrdinal) { AppTab.Beranda }
                nav.selectTab(restored)
                if (restored == AppTab.Sholawat) catalogRequested = true
            }
        }
    }

    // Paket Sholawat dimuat awal saat "Muat Beranda lebih awal" aktif, atau saat tab Majmuk dibuka.
    // Muat ulang otomatis ketika paket konten terpasang/diperbarui/dihapus (signature berubah).
    LaunchedEffect(catalogReloadToken, effectFlags.preload, catalogRequested, installedPackSignature) {
        val signature = installedPackSignature
        val needsReload = catalog == null || catalogSignature != signature
        if (needsReload && (effectFlags.preload || catalogRequested)) {
            catalogLoading = true
            catalogError = null
            try {
                val result = sholawatRepository.catalog()
                result.onSuccess { loaded ->
                    catalog = loaded
                    catalogSignature = signature
                }.onFailure { error ->
                    catalogError = error.message?.takeIf { it.isNotBlank() }
                        ?: "Terjadi kendala saat memuat Buku Sholawat."
                }
            } finally {
                catalogLoading = false
            }
        }
    }

    // Pemeriksaan + pembaruan otomatis paket Majmuk saat tab Majmuk dibuka (atau setelah katalog siap).
    LaunchedEffect(nav.tab, catalog != null) {
        if (nav.tab == AppTab.Sholawat && catalog != null) {
            sholawatRepository.autoCheckAndUpdateMajmukPacks()
        }
    }

    suspend fun persistAndReschedule(transform: (UserSettings) -> UserSettings) {
        settingsRepository.update(transform)
        withContext(Dispatchers.IO) {
            runCatching { alarmScheduler.rescheduleAll() }
        }
    }

    // Lokasi otomatis: ambil posisi perangkat saat konten aplikasi pertama tampil dan setiap
    // kali aplikasi kembali ke depan (ON_RESUME); perbarui jadwal bila pindah / zona berubah.
    val autoLocationSync = remember(context) { AutoLocationSync(context) }
    fun triggerAutoLocationSync() {
        scope.launch {
            val currentLocation = settingsRepository.current().location
            val updatedLocation = autoLocationSync.fetchIfMoved(currentLocation) ?: return@launch
            persistAndReschedule { it.copy(location = updatedLocation) }
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) triggerAutoLocationSync()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        triggerAutoLocationSync()
    }

    fun selectTab(next: AppTab) {
        nav.selectTab(next)
        if (next == AppTab.Sholawat) catalogRequested = true
        if (settings.appearance.resumeLastTab) {
            scope.launch {
                settingsRepository.update { current ->
                    current.copy(appearance = current.appearance.copy(lastTabOrdinal = next.ordinal))
                }
            }
        }
    }

    val majmukPackActions = MajmukPackActions(
        install = { kind -> scope.launch { sholawatRepository.installMajmukPack(kind) } },
        checkUpdates = { onResult ->
            scope.launch { onResult(sholawatRepository.checkMajmukUpdates()) }
        },
        setAutoUpdate = { enabled -> scope.launch { sholawatRepository.setMajmukAutoUpdate(enabled) } },
        deletePack = { kind -> scope.launch { sholawatRepository.deleteMajmukPack(kind) } },
    )

    val overlayActions = AppOverlayActions(
        close = { nav.closeOverlay() },
        open = { next -> nav.openOverlay(next) },
        updateLocation = { location -> scope.launch { persistAndReschedule { it.copy(location = location) } } },
        updatePrayer = { prayer -> scope.launch { persistAndReschedule { it.copy(prayer = prayer) } } },
        updateNotifications = { notifications ->
            scope.launch { persistAndReschedule { it.copy(notifications = notifications) } }
        },
        updateAppearance = { appearance ->
            scope.launch {
                settingsRepository.update { currentSettings ->
                    var next = appearance
                    if (next.resumeLastTab && !currentSettings.appearance.resumeLastTab) {
                        next = next.copy(lastTabOrdinal = nav.tab.ordinal)
                    }
                    currentSettings.copy(appearance = next)
                }
            }
        },
        updateGeneral = { general ->
            scope.launch { persistAndReschedule { it.copy(general = general) } }
        },
        updatePerformance = { performance ->
            scope.launch { settingsRepository.update { it.copy(performance = performance) } }
        },
        updateData = { data ->
            scope.launch { settingsRepository.update { it.copy(data = data) } }
        },
        clearReadingHistory = { scope.launch { sholawatRepository.clearHistory() } },
        clearPrayerTracker = { scope.launch { trackerRepository.clear() } },
        replayOnboarding = onReplayOnboarding,
        exportBackup = {
            BackupCodec.encode(
                settings,
                sholawatUserState,
                trackerEntries,
                tasbihState,
                MusicCodec.toBackup(music.userState),
            )
        },
        restoreBackup = { raw, settingsOnly ->
            runCatching {
                val payload = BackupCodec.decode(raw).getOrThrow()
                withContext(Dispatchers.IO) {
                    payload.settings.validatePrayerSchedule().getOrThrow()
                    settingsRepository.update { payload.settings }
                    if (!settingsOnly) {
                        sholawatRepository.replaceUserState(payload.sholawat)
                        tasbihRepository.replaceState(payload.tasbih)
                        trackerRepository.replaceAll(payload.tracker)
                        music.repository.restoreUserData(payload.music)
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
        saveMajelisList = { list -> scope.launch { sholawatRepository.saveMajelisList(list) } },
        deleteMajelisList = { listId -> scope.launch { sholawatRepository.deleteMajelisList(listId) } },
        toggleFavorite = { readingId -> scope.launch { sholawatRepository.toggleFavorite(readingId) } },
        saveBookmark = { bookmark -> scope.launch { sholawatRepository.saveBookmark(bookmark) } },
        removeBookmark = { readingId, passageIndex ->
            scope.launch { sholawatRepository.removeBookmark(readingId, passageIndex) }
        },
        updateReaderPreferences = { transform ->
            scope.launch { sholawatRepository.updateReaderPreferences(transform) }
        },
        recordOpened = { readingId ->
            if (settings.data.saveReadingHistory) {
                scope.launch { sholawatRepository.recordOpened(readingId) }
            }
        },
        sholawatLibrary = SholawatLibraryActions(
            setEditedTitle = { readingId, alias ->
                sholawatRepository.setEditedTitle(readingId, alias)
            },
            addUserTag = { name -> sholawatRepository.addUserTag(name) },
            renameUserTag = { tagId, name -> sholawatRepository.renameUserTag(tagId, name) },
            deleteUserTag = { tagId -> sholawatRepository.deleteUserTag(tagId) },
            setReadingTag = { readingId, tagId, enabled ->
                sholawatRepository.setReadingTag(readingId, tagId, enabled)
            },
            saveCustomReading = { reading -> sholawatRepository.saveCustomReading(reading) },
            deleteCustomReading = { readingId -> sholawatRepository.deleteCustomReading(readingId) },
            saveKumpulan = { list -> scope.launch { sholawatRepository.saveMajelisList(list) } },
            deleteKumpulan = { listId -> scope.launch { sholawatRepository.deleteMajelisList(listId) } },
            saveNote = { note -> sholawatRepository.saveNote(note) },
            deleteNote = { noteId -> sholawatRepository.deleteNote(noteId) },
        ),
        tasbih = TasbihActions(
            increment = { scope.launch { tasbihRepository.increment() } },
            undo = { scope.launch { tasbihRepository.decrement() } },
            reset = { scope.launch { tasbihRepository.resetCount() } },
            finish = { scope.launch { tasbihRepository.finishSession() } },
            setDzikir = { label -> scope.launch { tasbihRepository.setDzikir(label) } },
            setTarget = { target -> scope.launch { tasbihRepository.setTarget(target) } },
            deleteHistory = { sessionId -> scope.launch { tasbihRepository.deleteHistoryEntry(sessionId) } },
            clearHistory = { scope.launch { tasbihRepository.clearHistory() } },
        ),
    )

    DiqotTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(
            LocalDiqotEffects provides designEffects,
            LocalDiqotBottomSheetHost provides sheetHost,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (
                                sheetMirror != null &&
                                (designEffects.blur || designEffects.lens || designEffects.rich)
                            ) {
                                Modifier.diqotMirrorSource(sheetMirror)
                            } else {
                                Modifier
                            },
                        )
                        .background(DiqotTheme.colors.canvas),
                ) {
                    if (loadedSettings == null) {
                        // Tunggu DataStore selesai memuat agar Beranda tidak sempat menampilkan lokasi default (Jakarta).
                    } else {
                    val currentOverlay = nav.overlay
                    val animationsEnabled = designEffects.tab
                    var overlayBlocking by remember { mutableStateOf(false) }
                    LaunchedEffect(currentOverlay, animationsEnabled) {
                        if (currentOverlay != null) {
                            overlayBlocking = true
                        } else if (overlayBlocking) {
                            if (animationsEnabled) delay(OVERLAY_TRANSITION_BLOCK_MS)
                            overlayBlocking = false
                        }
                    }
                    val overlayActive = currentOverlay != null || overlayBlocking
                    val musicMode = nav.rootMode is RootMode.Music
                    LaunchedEffect(musicMode, miniPlayerState == null) {
                        if (!musicMode || miniPlayerState == null) isBarCollapsed = false
                    }
                    val musicInstalled = music.moduleState is MusicModuleState.Installed
                    val normalBarItems = remember {
                        AppTab.entries.map {
                            DiqotNavItem(
                                label = it.label,
                                iconOutline = it.iconOutline,
                                iconFilled = it.iconFilled,
                            )
                        }
                    }
                    val musicBarItems = remember(musicInstalled) {
                        buildList {
                            add(DiqotNavItem("Alhan", DiqotIcons.Music, DiqotIcons.Music))
                            if (musicInstalled) {
                                add(DiqotNavItem("Download", DiqotIcons.Download, DiqotIcons.Download))
                                add(DiqotNavItem("Pengaturan", DiqotIcons.Settings, DiqotIcons.Settings))
                            }
                        }
                    }

                    // Lapisan tab + bottom nav tetap terpasang di bawah overlay agar transisi punya
                    // latar kontinu; saat overlay aktif, lapisan ini dibersihkan dari aksesibilitas
                    // dan diblokir dari sentuhan.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (overlayActive) Modifier.clearAndSetSemantics {} else Modifier),
                    ) {
                        // Catatan: konten tab TIDAK diberi LocalDiqotPageMirror karena berada di dalam
                        // mirror source yang sama (drawBackdrop tidak boleh merekam dirinya sendiri).
                        // Tombol di dalam tab memakai fallback DiqotGlassSurface (deformasi + kilau tetap aktif).
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .diqotMirrorSource(pageMirror)
                                .diqotHorizontalSwipe(
                                    enabled = !overlayActive && !musicMode,
                                    onSwipeLeft = {
                                        val next = AppTab.entries.getOrNull(nav.tab.ordinal + 1)
                                        if (next != null) selectTab(next)
                                    },
                                    onSwipeRight = {
                                        val prev = AppTab.entries.getOrNull(nav.tab.ordinal - 1)
                                        if (prev != null) selectTab(prev)
                                    },
                                ),
                        ) {
                            AnimatedContent(
                                targetState = nav.rootMode,
                                transitionSpec = { rootModeTransition(animationsEnabled) },
                                contentKey = { it is RootMode.Music },
                                modifier = Modifier.fillMaxSize(),
                                label = "rootMode",
                            ) { rootMode ->
                                when (rootMode) {
                                    RootMode.Normal -> AnimatedContent(
                                        targetState = nav.tab,
                                        transitionSpec = { tabScreenTransition(animationsEnabled) },
                                        contentKey = { it },
                                        modifier = Modifier.fillMaxSize(),
                                        label = "tabScreen",
                                    ) { tab ->
                                        when (tab) {
                                    AppTab.Beranda -> HomeScreen(
                                        settings = settings,
                                        trackedPrayers = trackerEntries,
                                        onToggleTrackedPrayer = { date, key ->
                                            scope.launch { trackerRepository.toggle(date, key.name) }
                                        },
                                        onOpenCalendar = { nav.openOverlay(AppOverlay.Calendar) },
                                        onOpenQibla = { nav.openOverlay(AppOverlay.Qibla) },
                                        onOpenTasbih = { nav.openOverlay(AppOverlay.Tasbih) },
                                        onResolvedLocationName = { resolvedName ->
                                            scope.launch {
                                                settingsRepository.update { current ->
                                                    if (current.location.name.isGenericLocationName()) {
                                                        current.copy(location = current.location.copy(name = resolvedName))
                                                    } else {
                                                        current
                                                    }
                                                }
                                            }
                                        },
                                        onUpdateLocation = { updatedLocation ->
                                            scope.launch {
                                                persistAndReschedule { current -> current.copy(location = updatedLocation) }
                                            }
                                        },
                                    )
    
                                    AppTab.Sholawat -> SholawatHubScreen(
                                        catalog = catalog,
                                        loading = catalogLoading,
                                        errorMessage = catalogError,
                                        userState = sholawatUserState,
                                        packs = sholawatPacks,
                                        onRetry = { catalogReloadToken += 1 },
                                        onOpenFavorites = { nav.openOverlay(AppOverlay.Favorites) },
                                        onOpenSholawatLengkap = { nav.openOverlay(AppOverlay.SholawatLengkap()) },
                                        onOpenKind = { kind -> nav.openOverlay(AppOverlay.SholawatKindList(kind)) },
                                        onOpenReading = { readingId, session ->
                                            nav.openOverlay(
                                                AppOverlay.Reader(
                                                    readingId = readingId,
                                                    session = session,
                                                    returnTo = ReaderReturn.Hub,
                                                ),
                                            )
                                        },
                                        searchFocusToken = nav.searchFocusToken,
                                    )
    
                                    AppTab.Saya -> ProfileScreen(
                                        sholawatUserState = sholawatUserState,
                                        trackerEntries = trackerEntries,
                                        today = LocalDate.of(calendarToday.year, calendarToday.month, calendarToday.day),
                                        onOpenSettings = {
                                            catalogRequested = true
                                            nav.openOverlay(AppOverlay.Settings)
                                        },
                                        onOpenSholawat = {
                                            catalogRequested = true
                                            nav.selectTab(AppTab.Sholawat)
                                        },
                                    )
                                        }
                                    }

                                    is RootMode.Music -> MusicRootScreen(
                                        selectedTab = rootMode.tab,
                                        onOpenDownloads = { nav.selectMusicTab(MusicTab.Download) },
                                        moduleState = music.moduleState,
                                        installProgress = music.installProgress,
                                        installError = music.installError,
                                        userState = music.userState,
                                        playerState = music.playerState,
                                        downloadTasks = music.downloadTasks,
                                        homeState = music.homeState,
                                        actions = music.actions,
                                        videoDownloader = videoDownloader,
                                        onOpenNowPlaying = { openNowPlayingMorph(fromCollapsed = isBarCollapsed) },
                                        isBarCollapsed = isBarCollapsed,
                                        onBarCollapsedChange = { isBarCollapsed = it },
                                    )
                                }
                            }
                        }

                        if (musicMode) {
                            BottomFadeScrim(modifier = Modifier.align(Alignment.BottomCenter))
                        }

                        CompositionLocalProvider(LocalDiqotPageMirror provides pageMirror) {
                            DiqotMorphBottomBar(
                                mode = if (musicMode) DiqotBottomBarMode.Music else DiqotBottomBarMode.Normal,
                                normalItems = normalBarItems,
                                normalSelectedIndex = nav.tab.ordinal,
                                onSelectNormal = { index ->
                                    selectTab(AppTab.entries[index])
                                },
                                musicItems = musicBarItems,
                                musicSelectedIndex = ((nav.rootMode as? RootMode.Music)?.tab ?: MusicTab.Alhan).ordinal,
                                onSelectMusic = { index ->
                                    nav.selectMusicTab(MusicTab.entries.getOrNull(index) ?: MusicTab.Alhan)
                                },
                                onOpenMusic = { nav.enterMusic() },
                                onExitMusic = { nav.exitMusic() },
                                labelMode = when (settings.appearance.tabLabelMode) {
                                    TabLabelMode.All -> DiqotTabLabelMode.All
                                    TabLabelMode.ActiveOnly -> DiqotTabLabelMode.ActiveOnly
                                    TabLabelMode.None -> DiqotTabLabelMode.None
                                },
                                miniPlayerCollapsed = isBarCollapsed,
                                onExpandCollapsedBar = { isBarCollapsed = false },
                                onMiniPlayerOpen = { openNowPlayingMorph(fromCollapsed = isBarCollapsed) },
                                onMiniPlayerDismiss = { music.actions.stopPlayback() },
                                onMiniPlayerMorphDrag = { upDistancePx, fromCollapsed ->
                                    onMiniMorphDrag(upDistancePx, fromCollapsed)
                                },
                                onMiniPlayerMorphRelease = { onMiniMorphRelease() },
                                onMiniPlayerMorphCancel = { onMiniMorphCancel() },
                                miniPlayerBackground = if (musicMode && miniPlayerState != null) {
                                    { AlhanMiniPlayerBackground(artworkUrl = miniPlayerState.artworkUrl) }
                                } else {
                                    null
                                },
                                miniPlayerContent = if (musicMode && miniPlayerState != null) {
                                    { collapsed ->
                                        AlhanMiniPlayerContent(
                                            state = miniPlayerState,
                                            collapsed = collapsed,
                                            onOpenNowPlaying = { openNowPlayingMorph(fromCollapsed = isBarCollapsed) },
                                            onTogglePlayPause = music.actions.togglePlayPause,
                                            onNext = music.actions.next,
                                        )
                                    }
                                } else {
                                    null
                                },
                                // Tombol Alhan di bar normal menampilkan sampul lagu yang sedang
                                // diputar (berputar); tanpa pemutaran aktif kembali ke ikon Alhan.
                                alhanCircleContent = if (miniPlayerState?.isPlaying == true) {
                                    { AlhanNavCover(artworkUrl = miniPlayerState.artworkUrl) }
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(bottom = 12.dp),
                            )
                        }
                    }

                    BackHandler(enabled = currentOverlay == null && !musicMode && nav.tab != AppTab.Beranda) {
                        selectTab(AppTab.Beranda)
                    }

                    BackHandler(enabled = currentOverlay == null && musicMode) {
                        val mode = nav.rootMode
                        if (mode is RootMode.Music && mode.tab != MusicTab.Alhan) {
                            nav.selectMusicTab(MusicTab.Alhan)
                        } else {
                            nav.exitMusic()
                        }
                    }

                    if (overlayActive) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            awaitPointerEvent(PointerEventPass.Main).changes.forEach { it.consume() }
                                        }
                                    }
                                },
                        )
                    }

                    AnimatedContent(
                        targetState = currentOverlay,
                        transitionSpec = { overlayScreenTransition(animationsEnabled) },
                        contentKey = { overlayContentKey(it) },
                        modifier = Modifier.fillMaxSize(),
                        label = "overlayLayer",
                    ) { overlay ->
                        if (overlay == null || overlay == AppOverlay.NowPlaying) {
                            Box(Modifier.fillMaxSize())
                        } else {
                            AppOverlayHost(
                                overlay = overlay,
                                settings = settings,
                                catalog = catalog,
                                sholawatUserState = sholawatUserState,
                                sholawatPacksState = sholawatPacks,
                                majmukPackActions = majmukPackActions,
                                tasbihState = tasbihState,
                                musicUserState = music.userState,
                                musicPlayerState = music.playerState,
                                musicDownloadTasks = music.downloadTasks,
                                musicActions = music.actions,
                                calendarToday = calendarToday,
                                actions = overlayActions,
                            )
                        }
                    }
                }
                }

                // Overlay morph Mini Player ↔ Sedang Diputar (di atas lapisan konten & bottom bar).
                if (nav.overlay == AppOverlay.NowPlaying || morphProgress > 0.001f) {
                    val currentVideoId = music.playerState.current?.videoId
                    val currentMusicTab = (nav.rootMode as? RootMode.Music)?.tab ?: MusicTab.Alhan
                    val activeTabIcon = when (currentMusicTab) {
                        MusicTab.Alhan -> DiqotIcons.Music
                        MusicTab.Download -> DiqotIcons.Download
                        MusicTab.Pengaturan -> DiqotIcons.Settings
                    }
                    NowPlayingMorphHost(
                        progress = morphProgress,
                        fromCollapsed = morphFromCollapsed,
                        state = music.playerState,
                        isFavorite = currentVideoId != null &&
                            music.userState.favorites.any { it.videoId == currentVideoId },
                        downloaded = music.userState.downloads.firstOrNull { it.videoId == currentVideoId },
                        downloadTask = currentVideoId?.let { music.downloadTasks[it] },
                        playlists = music.userState.playlists,
                        actions = music.actions,
                        onBack = { closeNowPlayingMorph() },
                        activeTabIcon = activeTabIcon,
                        onCollapseDragStart = { onCollapseDragStart() },
                        onCollapseDrag = { deltaDownPx -> onCollapseDrag(deltaDownPx) },
                        onCollapseDragEnd = { onCollapseDragEnd() },
                        onCollapseDragCancel = { onCollapseDragCancel() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                if (loadedSettings != null && sheetMirror != null) {
                    DiqotBottomSheetHost(
                        state = sheetHost,
                        backdrop = sheetMirror,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

/** Gradien fade di belakang bar Alhan agar konten yang lewat memudar halus, bukan terpotong. */
@Composable
private fun BottomFadeScrim(modifier: Modifier = Modifier) {
    val colors = DiqotTheme.colors
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(96.dp + navBottom)
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.55f to colors.canvas.copy(alpha = 0.72f),
                    1f to colors.canvas,
                ),
            ),
    )
}
