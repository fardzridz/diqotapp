package id.far.diqot.feature.music

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.*
import id.far.diqot.core.music.formatMusicFileSize
import android.widget.Toast
import androidx.compose.foundation.lazy.rememberLazyListState
import id.far.diqot.core.music.MusicModuleInfo
import id.far.diqot.core.music.MusicSettings
import id.far.diqot.core.nativebridge.MusicAudioTier
import kotlinx.coroutines.launch

private enum class SettingsPage(val title: String) {
    Quality("Kualitas audio"), Resolution("Resolusi video"), Storage("Penyimpanan"),
    Open("Aplikasi pembuka"), Privacy("Privasi & riwayat"), Module("Modul & add-on"),
}

private enum class QualitySource(val title: String) {
    Wifi("Wi-Fi"), Mobile("Data seluler"), Offline("Lagu offline")
}

@Composable
internal fun MusicSettingsTab(
    settings: MusicSettings,
    moduleInfo: MusicModuleInfo,
    groups: List<MediaGroup>,
    libraryError: Boolean,
    controller: VideoDownloaderController,
    searchHistoryCount: Int,
    hasMiniPlayer: Boolean,
    isBarCollapsed: Boolean,
    onBarCollapsedChange: (Boolean) -> Unit,
    actions: MusicActions,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val collapse = rememberBarCollapseScrollConnection(
        listState = listState, isCollapsed = isBarCollapsed, enabled = hasMiniPlayer,
        onCollapsedChange = onBarCollapsedChange,
    )
    val colors = DiqotTheme.colors
    val offline = groups[MediaCategory.Songs.ordinal]
    var page by remember { mutableStateOf<SettingsPage?>(null) }
    var quality by remember { mutableStateOf<QualitySource?>(null) }
    var checking by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var confirmHistory by remember { mutableStateOf(false) }
    fun notice(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    fun resolution(value: Int) = if (value == 0) "Otomatis" else "${value}p"
    fun tier(source: QualitySource) = when (source) {
        QualitySource.Wifi -> settings.quality
        QualitySource.Mobile -> settings.mobileQuality
        QualitySource.Offline -> settings.downloadQuality
    }
    LaunchedEffect(controller) { controller.start() }
    DiqotLazyScaffold(
        modifier = modifier,
        bottomInset = musicTabBottomInset(hasMiniPlayer),
        applyNavigationBarInset = false,
        jadeTopGradient = true,
        state = listState,
        nestedScrollConnection = collapse,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item { AlhanHeader("Pengaturan") }
        item {
            SettingsGroup("Pemutaran") {
                DiqotSettingsNavRow(DiqotIcons.Tune, SettingsPage.Quality.title, { page = SettingsPage.Quality })
                DiqotSettingsDivider()
                DiqotSettingsSwitchRow(DiqotIcons.Repeat, "Putar lagu serupa", settings.autoplaySimilar, actions.setAutoplaySimilar)
                DiqotSettingsDivider()
                DiqotSettingsSwitchRow(DiqotIcons.Bell, "Jeda saat adzan", settings.pauseAtPrayer, { enabled ->
                    actions.changeSettings { it.copy(pauseAtPrayer = enabled) }
                })
            }
        }
        item {
            SettingsGroup("Unduhan") {
                DiqotSettingsSwitchRow(DiqotIcons.Wifi, "Hanya lewat Wi-Fi", settings.wifiOnlyDownload, actions.setWifiOnlyDownload)
                DiqotSettingsDivider()
                DiqotSettingsNavRow(DiqotIcons.Download, SettingsPage.Resolution.title, { page = SettingsPage.Resolution },
                    trailingText = resolution(settings.videoResolution))
                DiqotSettingsDivider()
                DiqotSettingsNavRow(DiqotIcons.Database, SettingsPage.Storage.title, { page = SettingsPage.Storage },
                    trailingText = if (libraryError) null else formatMusicFileSize(groups.sumOf { it.bytes }))
            }
        }
        item {
            SettingsGroup("Preferensi") {
                DiqotSettingsNavRow(DiqotIcons.External, SettingsPage.Open.title, { page = SettingsPage.Open })
                DiqotSettingsDivider()
                DiqotSettingsNavRow(DiqotIcons.Shield, SettingsPage.Privacy.title, { page = SettingsPage.Privacy })
                DiqotSettingsDivider()
                DiqotSettingsNavRow(DiqotIcons.Folder, SettingsPage.Module.title, { page = SettingsPage.Module })
            }
        }
    }

    val source = quality
    val active = page
    when {
        source != null -> DiqotSingleChoiceSheet(
            title = source.title,
            options = MusicAudioTier.entries.map { DiqotChoice(it, it.label) },
            selected = tier(source),
            onSelect = { value ->
                actions.changeSettings {
                    when (source) {
                        QualitySource.Wifi -> it.copy(quality = value)
                        QualitySource.Mobile -> it.copy(mobileQuality = value)
                        QualitySource.Offline -> it.copy(downloadQuality = value)
                    }
                }
            },
            onDismiss = { quality = null },
        )
        active == SettingsPage.Resolution -> DiqotSingleChoiceSheet(
            title = active.title,
            options = listOf(0, 1080, 720, 480).map { DiqotChoice(it, resolution(it)) },
            selected = settings.videoResolution,
            subtitle = "Pilihan awal saat mengunduh. Kualitas masih bisa diubah untuk setiap video.",
            onSelect = { value -> actions.changeSettings { it.copy(videoResolution = value) } },
            onDismiss = { page = null },
        )
        active == SettingsPage.Open -> DiqotSingleChoiceSheet(
            title = active.title, subtitle = "Untuk video, foto, dan audio. Lagu tetap diputar di Alhan.",
            options = listOf(DiqotChoice(false, "Sesuai sistem"), DiqotChoice(true, "Selalu tanya")),
            selected = settings.askBeforeOpening,
            onSelect = { value -> actions.changeSettings { it.copy(askBeforeOpening = value) } },
            onDismiss = { page = null },
        )
        active != null -> DiqotBottomSheet(onDismissRequest = { page = null }, scrollable = true) {
            Text(active.title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            when (active) {
                SettingsPage.Quality -> DiqotSettingsGroupCard {
                    QualitySource.entries.forEachIndexed { i, item ->
                        if (i > 0) DiqotSettingsDivider()
                        DiqotSettingsNavRow(
                            listOf(DiqotIcons.Wifi, DiqotIcons.Globe, DiqotIcons.Download)[i],
                            item.title, { quality = item }, trailingText = tier(item).label,
                        )
                    }
                    DiqotSettingsDivider()
                    DiqotSettingsSwitchRow(DiqotIcons.Volume, "Samakan volume", settings.normalizeVolume,
                        { enabled -> actions.changeSettings { it.copy(normalizeVolume = enabled) } })
                }
                SettingsPage.Storage -> {
                    DiqotSettingsGroupCard {
                        MediaCategory.entries.forEachIndexed { index, item ->
                            val group = groups[index]
                            val summary = if (libraryError && index > 0) "Tidak terbaca"
                                else "${group.items.size} · ${formatMusicFileSize(group.bytes)}"
                            if (index > 0) DiqotSettingsDivider(start = 16.dp)
                            ModuleInfoRow(item.title, summary)
                        }
                    }
                    DiqotSettingsGroupCard {
                        DiqotSettingsNavRow(DiqotIcons.Trash, "Bersihkan cache sampul", {
                            MusicCoverCache.clearMemory()
                            notice(actions.clearCoverCache())
                        })
                        DiqotSettingsDivider()
                        DiqotSettingsNavRow(DiqotIcons.Trash, "Hapus semua lagu offline", { confirmClear = true },
                            enabled = offline.items.isNotEmpty(), destructive = true)
                    }
                }
                SettingsPage.Privacy -> DiqotSettingsGroupCard {
                    DiqotSettingsSwitchRow(DiqotIcons.Play, "Tampilkan Lanjut putar", settings.showResume,
                        { enabled -> actions.changeSettings { it.copy(showResume = enabled) } })
                    DiqotSettingsDivider()
                    DiqotSettingsSwitchRow(DiqotIcons.History, "Simpan riwayat pencarian", settings.saveSearchHistory,
                        actions.setSaveSearchHistory)
                    DiqotSettingsDivider()
                    DiqotSettingsNavRow(DiqotIcons.Trash, "Hapus riwayat", { confirmHistory = true },
                        trailingText = "$searchHistoryCount", enabled = searchHistoryCount > 0, destructive = true)
                }
                SettingsPage.Module -> {
                    DiqotSettingsGroupCard {
                        ModuleInfoRow("Versi Alhan", moduleInfo.version)
                        ModuleInfoRow("Rilis", moduleInfo.releasedAt.ifBlank { "—" })
                        ModuleInfoRow("Ukuran", formatMusicFileSize(moduleInfo.sizeBytes))
                        ModuleInfoRow("Min. aplikasi", moduleInfo.minAppVersion.ifBlank { "—" })
                        ModuleInfoRow("Dipasang", formatMusicTimestamp(moduleInfo.installedAtEpochMs))
                    }
                    DiqotSettingsGroupCard {
                        DiqotSettingsNavRow(DiqotIcons.Refresh, if (checking) "Memeriksa…" else "Cek pembaruan modul", {
                            checking = true
                            scope.launch {
                                val result = actions.checkModuleUpdate()
                                checking = false
                                notice(result.getOrElse { it.message ?: "Gagal memeriksa pembaruan." })
                            }
                        }, enabled = !checking)
                        DiqotSettingsDivider()
                        DiqotSettingsNavRow(DiqotIcons.Trash, "Hapus modul", { confirmRemove = true },
                            enabled = !checking && controller.downloadState !is DownloaderDownloadState.Running,
                            destructive = true)
                    }
                    AddonControls(controller)
                    Text("Sumber lagu dari YouTube Music (tidak resmi).", style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary)
                }
                else -> Unit
            }
        }
    }
    if (confirmHistory) DiqotConfirmDialog("Hapus riwayat?", "$searchHistoryCount pencarian akan dihapus.",
        "Hapus", onConfirm = { confirmHistory = false; actions.clearSearchHistory() },
        onDismiss = { confirmHistory = false }, destructive = true)
    if (confirmClear) DiqotConfirmDialog("Hapus semua lagu offline?",
        "${offline.items.size} lagu dan salinan publiknya akan dihapus. Video, foto, dan audio tetap tersimpan.",
        "Hapus lagu", onConfirm = {
            confirmClear = false
            actions.deleteSongs(offline.items.mapNotNull { it.song })
        }, onDismiss = { confirmClear = false }, destructive = true)
    if (confirmRemove) DiqotConfirmDialog("Hapus modul Alhan?",
        "Modul dan semua lagu offline akan dihapus. File dari pengunduh tetap tersimpan.",
        "Hapus modul", onConfirm = { confirmRemove = false; actions.removeModule() },
        onDismiss = { confirmRemove = false }, destructive = true)
}

@Composable
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, Modifier.padding(start = 4.dp), style = MaterialTheme.typography.titleSmall,
            color = DiqotTheme.colors.textSecondary)
        DiqotSettingsGroupCard(content = content)
    }
}

@Composable
private fun ModuleInfoRow(label: String, value: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DiqotSpacing.CardPadding, vertical = 12.dp),
    ) {
        MusicInfoRow(label = label, value = value)
    }
}
