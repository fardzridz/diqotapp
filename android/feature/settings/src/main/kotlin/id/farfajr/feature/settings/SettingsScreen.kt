package id.farfajr.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrGlassCircleButton
import id.farfajr.core.designsystem.components.LocalFarFajrPageMirror
import id.farfajr.core.designsystem.components.farFajrMirrorSource
import id.farfajr.core.designsystem.components.rememberFarFajrPageMirror
import id.farfajr.core.preferences.LocationSettings
import id.farfajr.core.preferences.PrayerCalculationSettings
import id.farfajr.core.preferences.PrayerNotificationSettings
import id.farfajr.core.preferences.UserSettings
import kotlinx.coroutines.delay

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onUpdateLocation: (LocationSettings) -> Unit,
    onUpdatePrayer: (PrayerCalculationSettings) -> Unit,
    onUpdateNotifications: (PrayerNotificationSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val pageMirror = rememberFarFajrPageMirror()
    var page by remember { mutableStateOf(SettingsPage.Root) }
    var query by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf<String?>(null) }
    val uiState = remember { PlaceholderSettingsState() }
    val popoverHost = remember { SettingsPopoverHostState() }

    BackHandler {
        if (page == SettingsPage.Root) onBack() else page = SettingsPage.Root
    }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(2400L)
            notice = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        CompositionLocalProvider(LocalSettingsPopoverHost provides popoverHost) {
            // Mirror halaman untuk tombol kembali kaca melayang & popover (konten tidak memakai
            // mirror yang sama agar tidak self-inclusion).
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .farFajrMirrorSource(pageMirror),
            ) {
                when (page) {
                    SettingsPage.Root -> SettingsHubPage(
                        query = query,
                        onQueryChange = { query = it },
                        onOpenPage = { page = it },
                        onPlaceholder = { notice = it },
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
                        state = uiState,
                        onPlaceholder = { notice = it },
                        onOpenPerformance = { page = SettingsPage.Performance },
                    )
    
                    SettingsPage.General -> SettingsGeneralPage(
                        settings = settings,
                        state = uiState,
                        onUpdatePrayer = onUpdatePrayer,
                        onPlaceholder = { notice = it },
                    )
    
                    SettingsPage.Performance -> SettingsPerformancePage(
                        state = uiState,
                        onPlaceholder = { notice = it },
                    )
    
                    SettingsPage.Data -> SettingsDataPage(
                        state = uiState,
                        onPlaceholder = { notice = it },
                    )
    
                    SettingsPage.About -> SettingsAboutPage(onPlaceholder = { notice = it })
                }
            }
    
            // Tombol kembali kaca melayang di kiri atas (sama untuk hub & semua subhalaman).
            CompositionLocalProvider(LocalFarFajrPageMirror provides pageMirror) {
                FarFajrGlassCircleButton(
                    icon = FarFajrIcons.ArrowLeft,
                    contentDescription = "Kembali",
                    onClick = {
                        if (page == SettingsPage.Root) {
                            onBack()
                        } else {
                            page = SettingsPage.Root
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(start = FarFajrSpacing.ScreenMargin, top = 4.dp),
                )
            }
    
            // Popover kaca in-tree: sibling di luar mirror halaman, tetapi memakai mirror yang
            // sama sebagai backdrop agar konten di belakangnya benar-benar diburamkan/direfraksi.
            CompositionLocalProvider(LocalFarFajrPageMirror provides pageMirror) {
                SettingsPopoverHost(
                    state = popoverHost,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Pesan placeholder untuk fitur yang belum punya backend nyata.
        notice?.let { message ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = FarFajrSpacing.Xl, end = FarFajrSpacing.Xl, bottom = FarFajrSpacing.Xl)
                    .widthIn(max = 360.dp)
                    .clip(RoundedCornerShape(FarFajrRadius.Lg))
                    .background(colors.primary)
                    .padding(horizontal = FarFajrSpacing.Lg, vertical = FarFajrSpacing.Md),
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onPrimary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
