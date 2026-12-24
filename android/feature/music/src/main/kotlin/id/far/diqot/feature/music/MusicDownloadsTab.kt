package id.far.diqot.feature.music

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotConfirmDialog
import id.far.diqot.core.designsystem.components.DiqotEmptyState
import id.far.diqot.core.designsystem.components.DiqotLazyScaffold
import id.far.diqot.core.designsystem.components.DiqotOverline
import id.far.diqot.core.designsystem.components.DiqotPlainIconButton
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.music.MusicDownload
import id.far.diqot.core.music.formatMusicBitrate
import id.far.diqot.core.music.formatMusicFileSize
import id.far.diqot.core.nativebridge.MusicSong
import id.far.diqot.platform.media.MusicPlayerState
import kotlin.math.roundToInt

/** Tab Download: Pengunduh Video (add-on Rust), unduhan lagu berjalan/gagal, daftar lagu offline. */
@Composable
internal fun MusicDownloadsTab(
    downloads: List<MusicDownload>,
    tasks: Map<String, MusicDownloadTask>,
    playerState: MusicPlayerState,
    actions: MusicActions,
    videoDownloader: VideoDownloaderController,
    onMore: (MusicSong) -> Unit,
    isBarCollapsed: Boolean,
    onBarCollapsedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    var pendingDelete by remember { mutableStateOf<MusicDownload?>(null) }
    val hasMiniPlayer = playerState.current != null
    val listState = rememberLazyListState()
    val collapseScroll = rememberBarCollapseScrollConnection(
        listState = listState,
        isCollapsed = isBarCollapsed,
        enabled = hasMiniPlayer,
        onCollapsedChange = onBarCollapsedChange,
    )
    val totalBytes = remember(downloads) { downloads.sumOf { it.sizeBytes } }
    val taskList = tasks.values.toList()

    DiqotLazyScaffold(
        modifier = modifier,
        bottomInset = musicTabBottomInset(hasMiniPlayer),
        applyNavigationBarInset = false,
        jadeTopGradient = true,
        state = listState,
        nestedScrollConnection = collapseScroll,
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
    ) {
        item(key = "header") {
            Text(
                text = "Download",
                style = MaterialTheme.typography.displayLarge,
                color = colors.textPrimary,
            )
        }

        item(key = "video-downloader") {
            VideoDownloaderSection(controller = videoDownloader)
        }

        if (downloads.isNotEmpty()) {
            item(key = "summary") {
                DiqotCard(
                    contentPadding = PaddingValues(DiqotSpacing.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Xs),
                ) {
                    DiqotOverline(text = "Penyimpanan offline")
                    Text(
                        text = "${downloads.size} lagu · ${formatMusicFileSize(totalBytes)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "File publik di Music/Diqot · bisa dibagikan",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        itemsIndexed(taskList, key = { _, task -> "task-${task.videoId}" }) { _, task ->
            DiqotCard(
                contentPadding = PaddingValues(DiqotSpacing.CardPadding),
                verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = task.song.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                    Text(
                        text = task.error ?: taskProgressLabel(task),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (task.error != null) colors.error else colors.textSecondary,
                    )
                }
                if (task.active) {
                    val barModifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(DiqotShapes.Pill)
                    val fraction = task.fraction
                    if (fraction != null) {
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = barModifier,
                            color = colors.primary,
                            trackColor = colors.surfaceInset,
                            strokeCap = StrokeCap.Round,
                            gapSize = 0.dp,
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = barModifier,
                            color = colors.primary,
                            trackColor = colors.surfaceInset,
                            strokeCap = StrokeCap.Round,
                            gapSize = 0.dp,
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DiqotTonalButton(
                            text = "Batal",
                            onClick = { actions.cancelDownload(task.videoId) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DiqotTonalButton(
                            text = "Coba lagi",
                            icon = DiqotIcons.Download,
                            onClick = { actions.downloadSong(task.song) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        if (downloads.isNotEmpty()) {
            item(key = "downloads-title") {
                Text(
                    text = "Tersimpan di perangkat",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textSecondary,
                )
            }
            itemsIndexed(downloads, key = { _, download -> "dl-${download.videoId}" }) { index, download ->
                MusicSongRow(
                    onMore = onMore,
                    song = download.toSong(),
                    onClick = { actions.playDownloads(downloads, index) },
                    isCurrent = playerState.current?.videoId == download.videoId,
                    meta = "${formatMusicFileSize(download.sizeBytes)} · ${formatMusicBitrate(download.bitrate)}",
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DiqotPlainIconButton(
                                icon = DiqotIcons.Trash,
                                contentDescription = "Hapus unduhan ${download.title}",
                                tint = colors.error,
                                onClick = { pendingDelete = download },
                            )
                        }
                    },
                )
            }
        }

        if (downloads.isEmpty() && taskList.isEmpty()) {
            item(key = "empty") {
                DiqotEmptyState(
                    icon = DiqotIcons.Download,
                    title = "Belum ada unduhan",
                    description = "Unduh lagu dari halaman Sedang Diputar agar bisa didengar tanpa internet.",
                )
            }
        }
    }

    pendingDelete?.let { download ->
        DiqotConfirmDialog(
            title = "Hapus unduhan?",
            message = "\"${download.title}\" akan dihapus dari perangkat. Kamu perlu internet untuk memutarnya lagi.",
            confirmLabel = "Hapus",
            destructive = true,
            onConfirm = {
                actions.deleteDownload(download)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

private fun taskProgressLabel(task: MusicDownloadTask): String {
    val fraction = task.fraction
    return if (fraction != null) {
        "Mengunduh… ${(fraction * 100f).roundToInt()}% · " +
            "${formatMusicFileSize(task.bytesRead)} / ${formatMusicFileSize(task.totalBytes)}"
    } else {
        "Mengunduh… ${formatMusicFileSize(task.bytesRead)}"
    }
}
