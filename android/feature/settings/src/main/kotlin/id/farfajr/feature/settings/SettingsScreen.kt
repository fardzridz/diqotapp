package id.farfajr.feature.settings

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
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrShapes
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrGlassCircleButton
import id.farfajr.core.designsystem.components.FarFajrPopoverHost
import id.farfajr.core.designsystem.components.FarFajrPopoverHostState
import id.farfajr.core.designsystem.components.LocalFarFajrEffects
import id.farfajr.core.designsystem.components.LocalFarFajrPageMirror
import id.farfajr.core.designsystem.components.LocalFarFajrPopoverHost
import id.farfajr.core.designsystem.components.farFajrMirrorSource
import id.farfajr.core.designsystem.components.rememberFarFajrPageMirror
import id.farfajr.core.preferences.AppearanceSettings
import id.farfajr.core.preferences.DataSettings
import id.farfajr.core.preferences.GeneralSettings
import id.farfajr.core.preferences.LocationSettings
import id.farfajr.core.preferences.PerformanceSettings
import id.farfajr.core.preferences.PrayerCalculationSettings
import id.farfajr.core.preferences.PrayerNotificationSettings
import id.farfajr.core.preferences.UserSettings
import id.farfajr.core.preferences.detectDeviceTier
import id.farfajr.core.preferences.effective
import id.farfajr.core.preferences.withEffect
import id.farfajr.core.sholawat.SholawatCatalog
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
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pageMirror = rememberFarFajrPageMirror()
    val animationsEnabled = LocalFarFajrEffects.current.tab
    var page by remember { mutableStateOf(SettingsPage.Root) }
    var query by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf<UiMessage?>(null) }
    var noticeToken by remember { mutableIntStateOf(0) }
    val popoverHost = remember { FarFajrPopoverHostState() }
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
        createBackupLauncher.launch("far-fajr-cadangan-$stamp.json")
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
        CompositionLocalProvider(LocalFarFajrPopoverHost provides popoverHost) {
            // Mirror halaman untuk tombol kembali kaca melayang & popover (konten tidak memakai
            // mirror yang sama agar tidak self-inclusion).
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .farFajrMirrorSource(pageMirror)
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

                            SettingsPage.About -> SettingsAboutPage(onOpenPage = { page = it })
                            SettingsPage.Help -> SettingsHelpPage()
                            SettingsPage.PackageDetail -> SettingsPackagePage(
                                catalog = catalog,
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
                CompositionLocalProvider(LocalFarFajrPageMirror provides pageMirror) {
                    FarFajrGlassCircleButton(
                        icon = FarFajrIcons.ArrowLeft,
                        contentDescription = "Kembali",
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .statusBarsPadding()
                            .padding(start = FarFajrSpacing.ScreenMargin, top = 4.dp),
                    )
                }
            }

            // Popover kaca in-tree: sibling di luar mirror halaman, tetapi memakai mirror yang
            // sama sebagai backdrop agar konten di belakangnya benar-benar diburamkan/direfraksi.
            CompositionLocalProvider(LocalFarFajrPageMirror provides pageMirror) {
                FarFajrPopoverHost(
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
                    .padding(start = FarFajrSpacing.Xl, end = FarFajrSpacing.Xl, bottom = FarFajrSpacing.Xl)
                    .widthIn(max = 360.dp)
                    .clip(FarFajrShapes.Lg)
                    .background(if (message.isError) colors.error else colors.primary)
                    .padding(horizontal = FarFajrSpacing.Lg, vertical = FarFajrSpacing.Md),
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
