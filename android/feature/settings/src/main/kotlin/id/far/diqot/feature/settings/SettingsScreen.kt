package id.far.diqot.feature.settings

import android.app.ActivityManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotGlassCircleButton
import id.far.diqot.core.designsystem.components.DiqotPopoverHost
import id.far.diqot.core.designsystem.components.DiqotPopoverHostState
import id.far.diqot.core.designsystem.components.LocalDiqotEffects
import id.far.diqot.core.designsystem.components.LocalDiqotPageMirror
import id.far.diqot.core.designsystem.components.LocalDiqotPopoverHost
import id.far.diqot.core.designsystem.components.diqotMirrorSource
import id.far.diqot.core.designsystem.components.rememberDiqotPageMirror
import id.far.diqot.core.preferences.AppearanceSettings
import id.far.diqot.core.preferences.DataSettings
import id.far.diqot.core.preferences.GeneralSettings
import id.far.diqot.core.preferences.LocationSettings
import id.far.diqot.core.preferences.PerformanceSettings
import id.far.diqot.core.preferences.PrayerCalculationSettings
import id.far.diqot.core.preferences.PrayerNotificationSettings
import id.far.diqot.core.preferences.UserSettings
import id.far.diqot.core.preferences.detectDeviceTier
import id.far.diqot.core.preferences.effective
import id.far.diqot.core.preferences.withEffect
import id.far.diqot.core.sholawat.MajmukPackActions
import id.far.diqot.core.sholawat.MajmukPacksUiState
import id.far.diqot.core.sholawat.SholawatCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun SettingsScreen(
    settings: UserSettings,
    catalog: SholawatCatalog?,
    sholawatPacks: MajmukPacksUiState,
    majmukPackActions: MajmukPackActions,
    onUpdateLocation: (LocationSettings) -> Unit,
    onUpdatePrayer: (PrayerCalculationSettings) -> Unit,
    onUpdateNotifications: (PrayerNotificationSettings) -> Unit,
    onUpdateAppearance: (AppearanceSettings) -> Unit,
    onUpdateGeneral: (GeneralSettings) -> Unit,
    onUpdatePerformance: (PerformanceSettings) -> Unit,
    onUpdateData: (DataSettings) -> Unit,
    onClearReadingHistory: () -> Unit,
    onClearPrayerTracker: () -> Unit,
    onExportBackup: () -> String,
    onRestoreBackup: suspend (String, Boolean) -> Result<String>,
    onReplayOnboarding: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pageMirror = rememberDiqotPageMirror()
    val animationsEnabled = LocalDiqotEffects.current.tab
    var page by remember { mutableStateOf(SettingsPage.Root) }
    var query by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf<UiMessage?>(null) }
    var noticeToken by remember { mutableIntStateOf(0) }
    val popoverHost = remember { DiqotPopoverHostState() }
    val deviceTier = remember {
        val activityManager = context.getSystemService(ActivityManager::class.java)
        detectDeviceTier(
            memoryClassMb = activityManager?.memoryClass ?: 256,
            isLowRamDevice = activityManager?.isLowRamDevice ?: false,
        )
    }

    fun showNotice(message: UiMessage) {
        notice = message
        noticeToken++
    }

    var pendingSettingsOnly by remember { mutableStateOf(false) }
    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val snapshot = runCatching { onExportBackup() }
            snapshot.onFailure {
                showNotice(UiMessage("Gagal menyiapkan cadangan: ${it.message ?: "kesalahan tidak diketahui"}", isError = true))
            }
            snapshot.onSuccess { json ->
                scope.launch {
                    val result = runCatching {
                        withContext(Dispatchers.IO) {
                            context.contentResolver.openOutputStream(uri)?.use { stream ->
                                stream.write(json.toByteArray(Charsets.UTF_8))
                            } ?: error("File tujuan tidak dapat dibuka.")
                        }
                    }
                    if (result.isSuccess) {
                        showNotice(UiMessage("Cadangan tersimpan ke file.", isError = false))
                    } else {
                        showNotice(
                            UiMessage(
                                "Gagal menyimpan cadangan: ${result.exceptionOrNull()?.message ?: "kesalahan tidak diketahui"}",
                                isError = true,
                            )
                        )
                    }
                }
            }
        }
    }
    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val settingsOnly = pendingSettingsOnly
            scope.launch {
                val result = runCatching {
                    val text = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)
                            ?.bufferedReader(Charsets.UTF_8)
                            ?.use { it.readText() } ?: error("File tidak dapat dibaca.")
                    }
                    onRestoreBackup(text, settingsOnly).getOrThrow()
                }
                result
                    .onSuccess { showNotice(UiMessage(it, isError = false)) }
                    .onFailure { showNotice(UiMessage("Gagal memulihkan: ${it.message ?: "file tidak valid"}", isError = true)) }
            }
        }
    }

    fun launchBackup() {
        val stamp = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
        createBackupLauncher.launch("diqot-cadangan-$stamp.json")
    }

    fun launchRestore(settingsOnly: Boolean) {
        pendingSettingsOnly = settingsOnly
        openBackupLauncher.launch(arrayOf("*/*"))
    }

    BackHandler {
        if (page == SettingsPage.Root) onBack() else page = SettingsPage.Root
    }
    LaunchedEffect(notice, noticeToken) {
        if (notice != null) {
            delay(2600L)
            notice = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        CompositionLocalProvider(LocalDiqotPopoverHost provides popoverHost) {
            // Mirror halaman untuk tombol kembali kaca melayang & popover (konten tidak memakai
            // mirror yang sama agar tidak self-inclusion).
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .diqotMirrorSource(pageMirror)
                    .background(colors.canvas),
            ) {
                CompositionLocalProvider(LocalSettingsBack provides { page = SettingsPage.Root }) {
                    AnimatedContent(
                        targetState = page,
                        transitionSpec = { settingsPageTransition(animationsEnabled) },
                        contentKey = { it },
                        modifier = Modifier.fillMaxSize(),
                        label = "settingsPage",
                    ) { currentPage ->
                        when (currentPage) {
                            SettingsPage.Root -> SettingsHubPage(
                                query = query,
                                onQueryChange = { query = it },
                                onOpenPage = { page = it },
                                catalog = catalog,
                                onBackup = { launchBackup() },
                            )

                            SettingsPage.Location -> SettingsSubpage(title = "Lokasi") {
                                SettingsLocationSection(
                                    location = settings.location,
                                    onUpdateLocation = onUpdateLocation,
                                )
                            }

                            SettingsPage.Prayer -> SettingsSubpage(title = "Waktu Sholat") {
                                SettingsPrayerSection(
                                    settings = settings,
                                    onUpdatePrayer = onUpdatePrayer,
                                )
                            }

                            SettingsPage.Notifications -> SettingsSubpage(title = "Notifikasi & Adzan") {
                                SettingsNotificationsSection(
                                    notifications = settings.notifications,
                                    onUpdateNotifications = onUpdateNotifications,
                                )
                            }

                            SettingsPage.Diagnostics -> SettingsSubpage(title = "Diagnostik") {
                                SettingsDiagnosticsSection()
                            }

                            SettingsPage.Appearance -> SettingsAppearancePage(
                                appearance = settings.appearance,
                                effects = settings.performance.effective(deviceTier).effects,
                                performanceLabel = performanceModeSummary(settings.performance.effective(deviceTier)),
                                onUpdateAppearance = onUpdateAppearance,
                                onUpdateEffect = { key, enabled ->
                                    onUpdatePerformance(settings.performance.withEffect(deviceTier, key, enabled))
                                },
                                onOpenPerformance = { page = SettingsPage.Performance },
                            )

                            SettingsPage.General -> SettingsGeneralPage(
                                settings = settings,
                                onUpdateGeneral = onUpdateGeneral,
                                onUpdateAppearance = onUpdateAppearance,
                                onUpdatePrayer = onUpdatePrayer,
                                onOpenHelp = { page = SettingsPage.Help },
                            )

                            SettingsPage.Performance -> SettingsPerformancePage(
                                performance = settings.performance,
                                tier = deviceTier,
                                onUpdatePerformance = onUpdatePerformance,
                            )

                            SettingsPage.Data -> SettingsDataPage(
                                dataSettings = settings.data,
                                catalog = catalog,
                                onUpdateData = onUpdateData,
                                onOpenPackage = { page = SettingsPage.PackageDetail },
                                onClearHistory = {
                                    onClearReadingHistory()
                                    showNotice(UiMessage("Riwayat bacaan dihapus.", isError = false))
                                },
                                onClearPrayerTracker = {
                                    onClearPrayerTracker()
                                    showNotice(UiMessage("Catatan sholat harian dihapus.", isError = false))
                                },
                                onBackup = { launchBackup() },
                                onRestore = { settingsOnly -> launchRestore(settingsOnly) },
                                onNotice = { showNotice(it) },
                            )

                            SettingsPage.About -> SettingsAboutPage(
                                onOpenPage = { page = it },
                                onReplayOnboarding = onReplayOnboarding,
                            )
                            SettingsPage.Help -> SettingsHelpPage()
                            SettingsPage.PackageDetail -> SettingsMajmukPackPage(
                                catalog = catalog,
                                packs = sholawatPacks,
                                actions = majmukPackActions,
                                onOpenSources = { page = SettingsPage.Sources },
                            )
                            SettingsPage.Sources -> SettingsSourcesPage()
                            SettingsPage.Privacy -> SettingsPrivacyPage()
                            SettingsPage.Licenses -> SettingsLicensesPage()
                        }
                    }
                }
            }

            // Tombol kembali kaca melayang hanya untuk hub (root); subhalaman memakai top bar kanonik.
            if (page == SettingsPage.Root) {
                CompositionLocalProvider(LocalDiqotPageMirror provides pageMirror) {
                    DiqotGlassCircleButton(
                        icon = DiqotIcons.ArrowLeft,
                        contentDescription = "Kembali",
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .statusBarsPadding()
                            .padding(start = DiqotSpacing.ScreenMargin, top = 4.dp),
                    )
                }
            }

            // Popover kaca in-tree: sibling di luar mirror halaman, tetapi memakai mirror yang
            // sama sebagai backdrop agar konten di belakangnya benar-benar diburamkan/direfraksi.
            CompositionLocalProvider(LocalDiqotPageMirror provides pageMirror) {
                DiqotPopoverHost(
                    state = popoverHost,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Pesan hasil aksi (berhasil/gagal) di bagian bawah layar.
        notice?.let { message ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = DiqotSpacing.Xl, end = DiqotSpacing.Xl, bottom = DiqotSpacing.Xl)
                    .widthIn(max = 360.dp)
                    .clip(DiqotShapes.Lg)
                    .background(if (message.isError) colors.error else colors.primary)
                    .padding(horizontal = DiqotSpacing.Lg, vertical = DiqotSpacing.Md),
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (message.isError) colors.onError else colors.onPrimary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
