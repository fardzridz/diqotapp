package id.far.diqot.feature.music

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotConfirmDialog
import id.far.diqot.core.designsystem.components.DiqotInsetDivider
import id.far.diqot.core.designsystem.components.DiqotLazyScaffold
import id.far.diqot.core.designsystem.components.DiqotOverline
import id.far.diqot.core.designsystem.components.DiqotSegmentedPill
import id.far.diqot.core.designsystem.components.DiqotSwitch
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.music.MusicModuleInfo
import id.far.diqot.core.music.MusicSettings
import id.far.diqot.core.music.formatMusicFileSize
import id.far.diqot.core.nativebridge.MusicAudioTier
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Tab Pengaturan Modul Alhan: kualitas audio, unduhan, data, dan info/pembaruan modul. */
@Composable
internal fun MusicSettingsTab(
    settings: MusicSettings,
    moduleInfo: MusicModuleInfo,
    downloadsCount: Int,
    downloadsTotalBytes: Long,
    searchHistoryCount: Int,
    hasMiniPlayer: Boolean,
    actions: MusicActions,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val scope = rememberCoroutineScope()
    var notice by remember { mutableStateOf<String?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var confirmClearDownloads by remember { mutableStateOf(false) }
    var confirmRemoveModule by remember { mutableStateOf(false) }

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
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Lg),
    ) {
        item(key = "header") {
            Text(
                text = "Pengaturan",
                style = MaterialTheme.typography.displayLarge,
                color = colors.textPrimary,
            )
        }

        if (notice != null) {
            item(key = "notice") {
                DiqotCard(
                    color = colors.primaryContainer,
                    elevated = false,
                    contentPadding = PaddingValues(DiqotSpacing.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    Text(
                        text = notice.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onPrimaryContainer,
                    )
                }
            }
        }

        item(key = "quality") {
            DiqotCard(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md)) {
                DiqotOverline(text = "Kualitas audio")
                Text(
                    text = "Hemat lebih kecil dan cepat; Tinggi lebih jernih.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                DiqotSegmentedPill(
                    options = MusicAudioTier.entries.map { it.label },
                    selectedIndex = settings.quality.ordinal,
                    onSelect = { index ->
                        actions.setQuality(MusicAudioTier.entries[index])
                    },
                )
            }
        }

        item(key = "preferences") {
            DiqotCard(
                contentPadding = PaddingValues(0.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                SwitchRow(
                    title = "Hanya unduh lewat Wi-Fi",
                    subtitle = "Hemat data seluler saat mengunduh lagu.",
                    checked = settings.wifiOnlyDownload,
                    onCheckedChange = actions.setWifiOnlyDownload,
                )
                DiqotInsetDivider(start = 16.dp, end = 16.dp)
                SwitchRow(
                    title = "Simpan riwayat pencarian",
                    subtitle = "Menyimpan 10 pencarian terakhir di perangkat.",
                    checked = settings.saveSearchHistory,
                    onCheckedChange = actions.setSaveSearchHistory,
                )
            }
        }

        item(key = "data-actions") {
            DiqotCard(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
                DiqotOverline(text = "Data Alhan")
                DiqotTonalButton(
                    text = "Hapus riwayat pencarian ($searchHistoryCount)",
                    icon = DiqotIcons.Trash,
                    enabled = searchHistoryCount > 0,
                    onClick = {
                        actions.clearSearchHistory()
                        notice = "Riwayat pencarian dihapus."
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                DiqotTonalButton(
                    text = "Hapus cache cover",
                    icon = DiqotIcons.Trash,
                    onClick = { notice = actions.clearCoverCache() },
                    modifier = Modifier.fillMaxWidth(),
                )
                DiqotTonalButton(
                    text = "Hapus semua unduhan ($downloadsCount)",
                    icon = DiqotIcons.Trash,
                    containerColor = colors.surfaceMuted,
                    contentColor = colors.error,
                    enabled = downloadsCount > 0,
                    onClick = { confirmClearDownloads = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item(key = "module-info") {
            DiqotCard(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md)) {
                DiqotOverline(text = "Info modul")
                MusicInfoRow(label = "Versi", value = moduleInfo.version)
                DiqotInsetDivider(start = 0.dp, end = 0.dp)
                MusicInfoRow(label = "Tanggal rilis", value = moduleInfo.releasedAt.ifBlank { "—" })
                DiqotInsetDivider(start = 0.dp, end = 0.dp)
                MusicInfoRow(label = "Versi aplikasi minimum", value = moduleInfo.minAppVersion.ifBlank { "—" })
                DiqotInsetDivider(start = 0.dp, end = 0.dp)
                MusicInfoRow(label = "Dipasang", value = formatMusicTimestamp(moduleInfo.installedAtEpochMs))
                DiqotTonalButton(
                    text = if (checkingUpdate) "Memeriksa pembaruan…" else "Cek pembaruan modul",
                    icon = DiqotIcons.Refresh,
                    enabled = !checkingUpdate,
                    onClick = {
                        if (checkingUpdate) return@DiqotTonalButton
                        checkingUpdate = true
                        scope.launch {
                            val result = actions.checkModuleUpdate()
                            checkingUpdate = false
                            notice = result.fold(
                                onSuccess = { it },
                                onFailure = { error ->
                                    error.message?.takeIf { it.isNotBlank() }
                                        ?: "Gagal memeriksa pembaruan modul."
                                },
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                DiqotTonalButton(
                    text = "Hapus modul",
                    icon = DiqotIcons.Trash,
                    containerColor = colors.surfaceMuted,
                    contentColor = colors.error,
                    onClick = { confirmRemoveModule = true },
                    modifier = Modifier.fillMaxWidth(),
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

    if (confirmClearDownloads) {
        DiqotConfirmDialog(
            title = "Hapus semua unduhan?",
            message = "$downloadsCount lagu (${formatMusicFileSize(downloadsTotalBytes)}) akan dihapus dari perangkat.",
            confirmLabel = "Hapus semua",
            destructive = true,
            onConfirm = {
                confirmClearDownloads = false
                actions.clearAllDownloads()
                notice = "Semua unduhan dihapus."
            },
            onDismiss = { confirmClearDownloads = false },
        )
    }
    if (confirmRemoveModule) {
        DiqotConfirmDialog(
            title = "Hapus modul Alhan?",
            message = "Paket modul dan semua lagu yang diunduh akan dihapus dari perangkat. " +
                "Kamu perlu mengunduh modul lagi untuk memakai Alhan.",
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
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = DiqotTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(
                    start = DiqotSpacing.CardPadding,
                    end = DiqotSpacing.Sm,
                    top = DiqotSpacing.Md,
                    bottom = DiqotSpacing.Md,
                ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        Spacer(Modifier.width(DiqotSpacing.Xs))
        DiqotSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.padding(end = DiqotSpacing.Md),
        )
    }
}
