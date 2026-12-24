package id.far.diqot.feature.music

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.*
import id.far.diqot.core.music.formatMusicFileSize
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import id.far.diqot.core.nativebridge.MusicSong
import id.far.diqot.platform.media.MusicPlayerState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
internal fun MusicDownloadsTab(
    groups: List<MediaGroup>,
    libraryError: Boolean,
    onRefresh: () -> Unit,
    order: LibraryOrder,
    onOrder: (LibraryOrder) -> Unit,
    ask: Boolean,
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var category by rememberSaveable { mutableStateOf(MediaCategory.Songs) }
    var info by remember { mutableStateOf(false) }
    var sort by remember { mutableStateOf(false) }
    var selecting by remember(category) { mutableStateOf(false) }
    var selected by remember(category) { mutableStateOf(emptySet<String>()) }
    var confirm by remember { mutableStateOf(emptyList<DownloadItem>()) }
    var menu by remember { mutableStateOf<DownloadItem?>(null) }
    var cancel by remember { mutableStateOf<MusicDownloadTask?>(null) }
    val current = groups[category.ordinal]
    val items = current.items
    val photoRows = remember(items, category) { if (category == MediaCategory.Photos) items.chunked(2) else emptyList() }
    val songs = remember(items) { items.mapNotNull { it.song } }
    val label = category.title.lowercase()
    val hasMiniPlayer = playerState.current != null
    val listState = rememberLazyListState()
    val collapse = rememberBarCollapseScrollConnection(
        listState = listState, isCollapsed = isBarCollapsed, enabled = hasMiniPlayer,
        onCollapsedChange = onBarCollapsedChange,
    )
    LaunchedEffect(items) {
        selected = selected.intersect(items.map { it.key }.toSet())
        if (items.isEmpty()) selecting = false
    }
    fun finishSelection() {
        selected = emptySet()
        selecting = false
    }
    BackHandler(enabled = selecting && confirm.isEmpty()) { finishSelection() }
    fun open(file: DownloadItem, index: Int) {
        when {
            selecting -> selected = if (file.key in selected) selected - file.key else selected + file.key
            file.song != null -> actions.playDownloads(songs, index)
            else -> context.launchMedia(file, share = false, ask = ask)
        }
    }

    DiqotLazyScaffold(
        modifier = modifier,
        bottomInset = musicTabBottomInset(hasMiniPlayer),
        applyNavigationBarInset = false,
        jadeTopGradient = true,
        state = listState,
        nestedScrollConnection = collapse,
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item(key = "header") {
            AlhanHeader("Download") {
                DiqotPlainIconButton(DiqotIcons.Info, "Info pengunduh", { info = true }, tint = colors.primary)
            }
        }
        item(key = "downloader") {
            Spacer(Modifier.height(14.dp))
            DownloaderInput(videoDownloader)
        }
        itemsIndexed(tasks.values.toList(), key = { _, task -> "task-${task.videoId}" }) { _, task ->
            Spacer(Modifier.height(12.dp))
            DownloadProgress(task.song.title, task.song.thumbnailUrl, task.error ?: taskProgressLabel(task),
                task.fraction, failed = !task.active, onRetry = { actions.downloadSong(task.song) }) {
                if (task.active) cancel = task else actions.cancelDownload(task.videoId)
            }
        }
        item(key = "categories") {
            Spacer(Modifier.height(16.dp))
            AlhanTabs(MediaCategory.entries.map { it.title }, category.ordinal) {
                category = MediaCategory.entries[it]
            }
        }
        item(key = "summary") {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                val text = if (selecting) "${selected.size} dipilih"
                    else "${items.size} $label · ${formatMusicFileSize(current.bytes)}"
                Text(text, Modifier.weight(1f).padding(start = 4.dp), color = colors.textSecondary,
                    style = MaterialTheme.typography.bodySmall)
                if (selecting) {
                    DiqotPlainIconButton(DiqotIcons.Select, "Pilih semua", {
                        selected = if (selected.size == items.size) emptySet() else items.map { it.key }.toSet()
                    }, tint = colors.primary)
                    DiqotPlainIconButton(DiqotIcons.Trash, "Hapus pilihan", {
                        confirm = items.filter { it.key in selected }
                    }, enabled = selected.isNotEmpty(), tint = colors.error)
                    DiqotPlainIconButton(DiqotIcons.Close, "Batal memilih", ::finishSelection)
                } else if (items.isNotEmpty()) {
                    DiqotPlainIconButton(DiqotIcons.Sort, "Urutkan", { sort = true }, tint = colors.primary)
                    DiqotPlainIconButton(DiqotIcons.Select, "Pilih file", { selecting = true }, tint = colors.primary)
                }
            }
        }
        if (libraryError && category != MediaCategory.Songs) {
            item { DiqotTonalButton("Muat ulang file", onRefresh, icon = DiqotIcons.Refresh) }
        } else if (items.isEmpty()) {
            item {
                DiqotEmptyState(
                    icon = if (category == MediaCategory.Songs) DiqotIcons.Music else DiqotIcons.Download,
                    title = "Belum ada $label",
                    description = if (category == MediaCategory.Songs) "Unduh dari menu lagu untuk memutarnya tanpa internet."
                        else "Tempel tautan untuk mengunduh $label.",
                )
            }
        } else if (category == MediaCategory.Photos) {
            itemsIndexed(photoRows, key = { _, pair -> pair.first().key }) { _, pair ->
                Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { file ->
                        PhotoTile(file, selecting, file.key in selected, { open(file, 0) }, { menu = file }, Modifier.weight(1f))
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            itemsIndexed(items, key = { _, file -> file.key }) { index, file ->
                DownloadRow(file, first = index == 0, last = index == items.lastIndex,
                    isCurrent = file.song != null && playerState.current?.videoId == file.song.videoId,
                    selecting = selecting, checked = file.key in selected,
                    click = { open(file, index) },
                    more = { if (file.song != null) onMore(file.song.toSong()) else menu = file })
            }
        }
    }
    DownloaderDialogs(videoDownloader, info, { info = false })
    val completed = videoDownloader.downloadState as? DownloaderDownloadState.Done
    LaunchedEffect(completed, groups) {
        val saved = completed?.files?.firstOrNull() ?: return@LaunchedEffect
        val index = groups.indexOfFirst { group -> group.items.any { it.key == saved.uri } }
        if (index >= 0) {
            category = MediaCategory.entries[index]
            finishSelection()
            videoDownloader.clearLink()
            videoDownloader.clearDownloadState()
            listState.scrollToItem(0)
        }
    }
    if (sort) DiqotSingleChoiceSheet(
        title = "Urutkan", options = LibraryOrder.entries.map { DiqotChoice(it, it.label) },
        selected = order, onSelect = onOrder, onDismiss = { sort = false },
    )
    menu?.let { file ->
        FileMenu(file, ask, dismiss = { menu = null }, delete = { menu = null; confirm = listOf(file) })
    }
    cancel?.let { task ->
        DiqotConfirmDialog("Batalkan unduhan?", task.song.title, "Batalkan unduhan", onConfirm = {
            actions.cancelDownload(task.videoId)
            cancel = null
        }, onDismiss = { cancel = null }, dismissLabel = "Lanjutkan")
    }
    if (confirm.isNotEmpty()) {
        val pending = confirm
        val count = "${pending.size} $label"
        DiqotConfirmDialog(
            title = "Hapus dari perangkat?",
            message = "${pending.singleOrNull()?.title ?: count} akan dihapus dari penyimpanan perangkat.",
            confirmLabel = "Hapus $count", destructive = true,
            onDismiss = { confirm = emptyList() },
            onConfirm = {
                confirm = emptyList()
                finishSelection()
                if (category == MediaCategory.Songs) actions.deleteSongs(pending.mapNotNull { it.song })
                else scope.launch {
                    val removed = withContext(Dispatchers.IO) { context.removePublicDownloads(pending) }
                    onRefresh()
                    val message = if (removed == pending.size) "$count dihapus." else "$removed dari $count berhasil dihapus."
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            },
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
