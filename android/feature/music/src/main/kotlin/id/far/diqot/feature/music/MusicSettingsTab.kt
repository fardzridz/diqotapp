package id.far.diqot.feature.music

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotBottomSheet
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotChoice
import id.far.diqot.core.designsystem.components.DiqotConfirmDialog
import id.far.diqot.core.designsystem.components.DiqotGroupCard
import id.far.diqot.core.designsystem.components.DiqotLazyScaffold
import id.far.diqot.core.designsystem.components.DiqotSettingsDestructiveRow
import id.far.diqot.core.designsystem.components.DiqotSettingsDivider
import id.far.diqot.core.designsystem.components.DiqotSettingsGroupCard
import id.far.diqot.core.designsystem.components.DiqotSettingsNavRow
import id.far.diqot.core.designsystem.components.DiqotSettingsSectionHeader
import id.far.diqot.core.designsystem.components.DiqotSettingsSwitchRow
import id.far.diqot.core.designsystem.components.DiqotSingleChoiceSheet
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.music.MusicModuleInfo
import id.far.diqot.core.music.MusicSettings
import id.far.diqot.core.music.formatMusicFileSize
import id.far.diqot.core.nativebridge.MusicAudioTier
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class MusicSettingsNotice(val text: String, val isError: Boolean = false)

private fun qualityDescription(tier: MusicAudioTier): String = when (tier) {
    MusicAudioTier.Hemat -> "Ukuran kecil, unduhan cepat"
    MusicAudioTier.Sedang -> "Seimbang"
    MusicAudioTier.Tinggi -> "Paling jernih"
}

/** Tab Pengaturan Modul Alhan: kualitas audio, unduhan, data, dan info/pembaruan modul. */
@Composable
internal fun MusicSettingsTab(
    settings: MusicSettings,
    moduleInfo: MusicModuleInfo,
    downloadsCount: Int,
    downloadsTotalBytes: Long,
    searchHistoryCount: Int,
    hasMiniPlayer: Boolean,
    isBarCollapsed: Boolean,
    onBarCollapsedChange: (Boolean) -> Unit,
    actions: MusicActions,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val listState = rememberLazyListState()
    val collapseScroll = rememberBarCollapseScrollConnection(
        listState = listState,
        isCollapsed = isBarCollapsed,
        enabled = hasMiniPlayer,
        onCollapsedChange = onBarCollapsedChange,
    )
    val scope = rememberCoroutineScope()
    var notice by remember { mutableStateOf<MusicSettingsNotice?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var showModuleInfoSheet by remember { mutableStateOf(false) }
    var confirmClearDownloads by remember { mutableStateOf(false) }
    var confirmRemoveModule by remember { mutableStateOf(false) }

    fun showNotice(text: String, isError: Boolean = false) {
        notice = MusicSettingsNotice(text = text, isError = isError)
    }

    LaunchedEffect(notice) {
        if (notice != null) {
            delay(4_000L)
            notice = null
        }
    }

    DiqotLazyScaffold(
        modifier = modifier,
        bottomInset = musicTabBottomInset(hasMiniPlayer),
        applyNavigationBarInset = false,
        jadeTopGradient = true,
        state = listState,
        nestedScrollConnection = collapseScroll,
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Lg),
    ) {
        item(key = "header") {
            Text(
                text = "Pengaturan",
                style = MaterialTheme.typography.displayLarge,
                color = colors.textPrimary,
            )
        }

        notice?.let { current ->
            item(key = "notice") {
                DiqotCard(
                    color = if (current.isError) colors.surface else colors.primaryContainer,
                    elevated = false,
                    contentPadding = PaddingValues(horizontal = DiqotSpacing.CardPadding, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    Text(
                        text = current.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (current.isError) colors.error else colors.onPrimaryContainer,
                    )
                }
            }
        }

        item(key = "audio-header") {
            DiqotSettingsSectionHeader(title = "Audio")
        }
        item(key = "audio") {
            DiqotSettingsGroupCard {
                DiqotSettingsNavRow(
                    icon = DiqotIcons.Music,
                    title = "Kualitas audio",
                    subtitle = "Streaming & unduhan",
                    trailingText = settings.quality.label,
                    onClick = { showQualitySheet = true },
                )
            }
        }

        item(key = "preferences-header") {
            DiqotSettingsSectionHeader(title = "Pemutaran & unduhan")
        }
        item(key = "preferences") {
            DiqotSettingsGroupCard {
                DiqotSettingsSwitchRow(
                    icon = DiqotIcons.Play,
                    title = "Putar otomatis lagu serupa",
                    subtitle = "Lanjutkan saat antrean habis",
                    checked = settings.autoplaySimilar,
                    onCheckedChange = actions.setAutoplaySimilar,
                )
                DiqotSettingsDivider()
                DiqotSettingsSwitchRow(
                    icon = DiqotIcons.Download,
                    title = "Hanya unduh lewat Wi-Fi",
                    subtitle = "Hemat data seluler",
                    checked = settings.wifiOnlyDownload,
                    onCheckedChange = actions.setWifiOnlyDownload,
                )
                DiqotSettingsDivider()
                DiqotSettingsSwitchRow(
                    icon = DiqotIcons.History,
                    title = "Simpan riwayat pencarian",
                    subtitle = "10 pencarian terakhir",
                    checked = settings.saveSearchHistory,
                    onCheckedChange = actions.setSaveSearchHistory,
                )
            }
        }

        item(key = "data-header") {
            DiqotSettingsSectionHeader(title = "Data")
        }
        item(key = "data") {
            DiqotSettingsGroupCard {
                DiqotSettingsDestructiveRow(
                    icon = DiqotIcons.Trash,
                    title = "Hapus riwayat pencarian",
                    subtitle = "$searchHistoryCount pencarian",
                    enabled = searchHistoryCount > 0,
                    onClick = {
                        actions.clearSearchHistory()
                        showNotice("Riwayat pencarian dihapus.")
                    },
                )
                DiqotSettingsDivider()
                DiqotSettingsDestructiveRow(
                    icon = DiqotIcons.Trash,
                    title = "Hapus cache cover",
                    subtitle = "Gambar sampul lagu",
                    onClick = { showNotice(actions.clearCoverCache()) },
                )
                DiqotSettingsDivider()
                DiqotSettingsDestructiveRow(
                    icon = DiqotIcons.Trash,
                    title = "Hapus semua unduhan",
                    subtitle = if (downloadsCount == 0) {
                        "Belum ada unduhan"
                    } else {
                        "$downloadsCount lagu · ${formatMusicFileSize(downloadsTotalBytes)}"
                    },
                    enabled = downloadsCount > 0,
                    onClick = { confirmClearDownloads = true },
                )
            }
        }

        item(key = "module-header") {
            DiqotSettingsSectionHeader(title = "Modul Alhan")
        }
        item(key = "module") {
            DiqotSettingsGroupCard {
                DiqotSettingsNavRow(
                    icon = DiqotIcons.Info,
                    title = "Info modul",
                    subtitle = "Versi ${moduleInfo.version} · ${formatMusicFileSize(moduleInfo.sizeBytes)}",
                    onClick = { showModuleInfoSheet = true },
                )
                DiqotSettingsDivider()
                DiqotSettingsNavRow(
                    icon = DiqotIcons.Refresh,
                    title = "Cek pembaruan modul",
                    subtitle = if (checkingUpdate) "Memeriksa…" else null,
                    enabled = !checkingUpdate,
                    onClick = {
                        if (checkingUpdate) return@DiqotSettingsNavRow
                        checkingUpdate = true
                        scope.launch {
                            val result = actions.checkModuleUpdate()
                            checkingUpdate = false
                            result.fold(
                                onSuccess = { message -> showNotice(message) },
                                onFailure = { error ->
                                    showNotice(
                                        text = error.message?.takeIf { it.isNotBlank() }
                                            ?: "Gagal memeriksa pembaruan modul.",
                                        isError = true,
                                    )
                                },
                            )
                        }
                    },
                )
                DiqotSettingsDivider()
                DiqotSettingsDestructiveRow(
                    icon = DiqotIcons.Trash,
                    title = "Hapus modul",
                    subtitle = "Termasuk semua unduhan",
                    onClick = { confirmRemoveModule = true },
                )
            }
        }

        item(key = "footnote") {
            Text(
                text = "Sumber lagu: YouTube Music (tidak resmi).",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )
        }
    }

    if (showQualitySheet) {
        DiqotSingleChoiceSheet(
            title = "Kualitas audio",
            options = MusicAudioTier.entries.map { tier ->
                DiqotChoice(
                    value = tier,
                    title = tier.label,
                    description = qualityDescription(tier),
                )
            },
            selected = settings.quality,
            onSelect = { tier -> actions.setQuality(tier) },
            onDismiss = { showQualitySheet = false },
        )
    }

    if (showModuleInfoSheet) {
        DiqotBottomSheet(onDismissRequest = { showModuleInfoSheet = false }) {
            Text(
                text = "Info modul",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            DiqotGroupCard {
                ModuleInfoRow(label = "Versi", value = moduleInfo.version)
                DiqotSettingsDivider(start = DiqotSpacing.CardPadding)
                ModuleInfoRow(label = "Rilis", value = moduleInfo.releasedAt.ifBlank { "—" })
                DiqotSettingsDivider(start = DiqotSpacing.CardPadding)
                ModuleInfoRow(label = "Ukuran", value = formatMusicFileSize(moduleInfo.sizeBytes))
                DiqotSettingsDivider(start = DiqotSpacing.CardPadding)
                ModuleInfoRow(
                    label = "Min. aplikasi",
                    value = moduleInfo.minAppVersion.ifBlank { "—" },
                )
                DiqotSettingsDivider(start = DiqotSpacing.CardPadding)
                ModuleInfoRow(label = "Dipasang", value = formatMusicTimestamp(moduleInfo.installedAtEpochMs))
            }
            DiqotTonalButton(
                text = "Tutup",
                onClick = { showModuleInfoSheet = false },
                modifier = Modifier.fillMaxWidth(),
                minHeight = 52.dp,
            )
        }
    }

    if (confirmClearDownloads) {
        DiqotConfirmDialog(
            title = "Hapus semua unduhan?",
            message = "$downloadsCount lagu (${formatMusicFileSize(downloadsTotalBytes)}) akan dihapus.",
            confirmLabel = "Hapus semua",
            destructive = true,
            onConfirm = {
                confirmClearDownloads = false
                actions.clearAllDownloads()
                showNotice("Semua unduhan dihapus.")
            },
            onDismiss = { confirmClearDownloads = false },
        )
    }
    if (confirmRemoveModule) {
        DiqotConfirmDialog(
            title = "Hapus modul Alhan?",
            message = "Modul & semua unduhan akan dihapus. Unduh ulang modul untuk memakai Alhan.",
            confirmLabel = "Hapus modul",
            destructive = true,
            onConfirm = {
                confirmRemoveModule = false
                actions.removeModule()
            },
            onDismiss = { confirmRemoveModule = false },
        )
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
