package id.far.diqot.feature.music

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import android.Manifest
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat

private data class DownloaderSiteInfo(val title: String, val partialNote: String? = null)

private val DownloaderSupportedSites = listOf(
    DownloaderSiteInfo("YouTube"),
    DownloaderSiteInfo("Twitch"),
    DownloaderSiteInfo("Vimeo"),
    DownloaderSiteInfo("Pinterest"),
    DownloaderSiteInfo("Bluesky"),
    DownloaderSiteInfo("Snapchat"),
)

private val DownloaderPartialSites = listOf(
    DownloaderSiteInfo(
        "Instagram",
        "Story dan postingan privat butuh akun yang sudah masuk, jadi tidak bisa diunduh.",
    ),
    DownloaderSiteInfo(
        "TikTok",
        "Postingan foto belum didukung; hanya video yang bisa diunduh.",
    ),
    DownloaderSiteInfo(
        "X",
        "Hanya video yang disimpan; gambar di postingan belum didukung.",
    ),
    DownloaderSiteInfo(
        "Reddit",
        "Sebagian postingan butuh login atau memakai format yang belum didukung.",
    ),
    DownloaderSiteInfo(
        "Facebook",
        "Facebook sering memblokir akses tanpa login; hanya video publik yang menampilkan tautan media yang bisa diunduh.",
    ),
    DownloaderSiteInfo(
        "Threads",
        "Hanya postingan publik yang halamannya menampilkan berkas video yang bisa diunduh.",
    ),
)

@Composable
internal fun DownloaderInput(controller: VideoDownloaderController) {
    val context = LocalContext.current
    val colors = DiqotTheme.colors
    val download = controller.downloadState
    val running = download is DownloaderDownloadState.Running
    val probe = controller.probeState
    val addon = controller.addonState
    var cancel by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DiqotCard(contentPadding = PaddingValues(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(DiqotIcons.Link, null, Modifier.size(20.dp), tint = colors.textSecondary)
                BasicTextField(
                    value = if (running) "" else controller.linkText,
                    onValueChange = controller::onLinkTextChange,
                    enabled = !running, singleLine = true,
                    modifier = Modifier.weight(1f).semantics { contentDescription = "Tautan unduhan" },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.primary),
                    decorationBox = { input ->
                        Box(Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.CenterStart) {
                            if (controller.linkText.isBlank() || running) {
                                Text("Tempel tautan", color = colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
                            }
                            input()
                        }
                    },
                )
                if (controller.linkText.isNotEmpty() && !running) {
                    DiqotPlainIconButton(DiqotIcons.Close, "Bersihkan tautan", controller::clearLink)
                } else {
                    DiqotCircleIconButton(DiqotIcons.Clipboard, "Tempel tautan", {
                        val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip
                        val value = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        val link = findSupportedDownloaderLink(value)
                        if (link == null) controller.showNotice("Tidak ada tautan yang didukung di papan klip.")
                        else controller.onLinkTextChange(link)
                    }, enabled = !running, containerColor = colors.primary, contentColor = colors.onPrimary)
                }
            }
        }
        if (addon !is DownloaderAddonState.Ready) AddonControls(controller)
        if (probe is DownloaderProbeState.Checking) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(18.dp), color = colors.primary, strokeWidth = 2.dp)
                Text("Membaca tautan…", Modifier.padding(start = 10.dp), color = colors.textSecondary)
            }
        }
        if (probe is DownloaderProbeState.Failed) {
            Text(probe.message, color = colors.error, style = MaterialTheme.typography.bodySmall)
            if (findSupportedDownloaderLink(controller.linkText) != null)
                DiqotTextButton("Coba lagi", controller::retryProbe, icon = DiqotIcons.Refresh)
        }
        val data = (probe as? DownloaderProbeState.Ready)?.info
        when (download) {
            is DownloaderDownloadState.Running -> {
                val progress = download.percent?.let { it / 100f }
                val label = when {
                    download.finalizing -> "Menyimpan ke perangkat…"
                    controller.cancelRequested -> "Membatalkan…"
                    download.percent == null -> "Mengunduh · ${formatMusicFileSize(download.done)}"
                    else -> "${download.percent}% dari ${formatMusicFileSize(download.total)}"
                }
                val quality = controller.qualities.find { it.key == controller.selectedQualityKey }
                DownloadProgress(data?.title.orEmpty(), data?.thumbnail.orEmpty(),
                    listOfNotNull(quality?.label, label).joinToString(" · "), progress,
                    cancellable = !controller.cancelRequested && !download.finalizing) { cancel = true }
            }
            is DownloaderDownloadState.Error -> DownloadProgress(data?.title.orEmpty(), data?.thumbnail.orEmpty(),
                download.message, null, failed = true, onRetry = controller::clearDownloadState, onCancel = controller::clearLink)
            is DownloaderDownloadState.Done -> DiqotTextButton("Tersimpan · ${download.files.size} file",
                { controller.clearLink() }, icon = DiqotIcons.Check)
            else -> Unit
        }
    }
    LaunchedEffect(running) { if (!running) cancel = false }
    if (cancel && running) DiqotConfirmDialog("Batalkan unduhan?", "Progres unduhan ini akan hilang.",
        "Batalkan unduhan", onConfirm = { cancel = false; controller.cancelDownload() },
        onDismiss = { cancel = false }, dismissLabel = "Lanjutkan")
}

@Composable
internal fun DownloadProgress(
    title: String, cover: String, label: String, progress: Float?, failed: Boolean = false,
    cancellable: Boolean = true, onRetry: () -> Unit = {}, onCancel: () -> Unit,
) {
    val colors = DiqotTheme.colors
    DiqotCard(contentPadding = PaddingValues(12.dp), elevated = false) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MusicArtwork(cover, null, Modifier.size(54.dp))
            Column(Modifier.weight(1f).padding(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                Text(label, style = MaterialTheme.typography.bodySmall, color = if (failed) colors.error else colors.textSecondary)
                if (!failed) {
                    val bar = Modifier.fillMaxWidth().height(4.dp).clip(DiqotShapes.Pill)
                    if (progress == null) LinearProgressIndicator(bar, color = colors.primary)
                    else LinearProgressIndicator({ progress }, bar, color = colors.primary, trackColor = colors.surfaceInset,
                        gapSize = 0.dp, drawStopIndicator = {})
                }
            }
            if (failed) DiqotPlainIconButton(DiqotIcons.Refresh, "Coba lagi", onRetry)
            if (cancellable) DiqotPlainIconButton(DiqotIcons.Close, if (failed) "Tutup" else "Batalkan unduhan", onCancel)
        }
    }
}

@Composable
internal fun DownloaderDialogs(controller: VideoDownloaderController, info: Boolean, closeInfo: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val focus = LocalFocusManager.current
    val state = controller.downloadState
    val running = state is DownloaderDownloadState.Running
    DisposableEffect(running) {
        val previous = view.keepScreenOn
        if (running) view.keepScreenOn = true
        onDispose { if (running) view.keepScreenOn = previous }
    }
    LaunchedEffect(controller) { controller.start() }
    LaunchedEffect(controller.notice) {
        controller.notice?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            controller.dismissNotice()
        }
    }
    LaunchedEffect(state is DownloaderDownloadState.Cancelled) {
        if (state is DownloaderDownloadState.Cancelled) {
            controller.clearLink()
            controller.showNotice(state.message)
        }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        controller.startDownload()
    }
    if (info) {
        DiqotBottomSheet(onDismissRequest = closeInfo, scrollable = true) {
            Text("Situs yang didukung", style = MaterialTheme.typography.titleLarge, color = DiqotTheme.colors.textPrimary)
            Text(DownloaderSupportedSites.joinToString(" · ") { it.title }, color = DiqotTheme.colors.textPrimary)
            DownloaderPartialSites.forEach { site ->
                Text("${site.title} · ${site.partialNote}", style = MaterialTheme.typography.bodySmall,
                    color = DiqotTheme.colors.textSecondary)
            }
            Text(VideoDownloaderDefaults.LEGAL_NOTE, color = DiqotTheme.colors.primary)
            AddonControls(controller)
        }
    } else if (state is DownloaderDownloadState.Idle) {
        val data = (controller.probeState as? DownloaderProbeState.Ready)?.info ?: return
        LaunchedEffect(data) { focus.clearFocus() }
        FormatSheet(data, controller) {
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                    Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                runCatching { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    .onFailure { controller.startDownload() }
            } else controller.startDownload()
        }
    }
}

@Composable
private fun FormatSheet(data: DownloaderLinkInfo, controller: VideoDownloaderController, start: () -> Unit) {
    val colors = DiqotTheme.colors
    val quality = controller.qualities.firstOrNull { it.key == controller.selectedQualityKey }
    var expanded by remember(data, controller.mode) { mutableStateOf(false) }
    DiqotBottomSheet(onDismissRequest = controller::clearLink, scrollable = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pilihan unduhan", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            DiqotPlainIconButton(DiqotIcons.Close, "Tutup", controller::clearLink)
        }
        DiqotSettingsGroupCard {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                MusicArtwork(data.thumbnail, null, Modifier.size(96.dp, 64.dp))
                Column(Modifier.padding(start = 12.dp)) {
                    Text(data.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val meta = if (data.picturesOnly) "${data.items.sumOf { it.pictures.size }} foto"
                        else formatDownloaderDuration(data.durationSeconds)
                    Text(listOf(data.site, meta).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
        }
        if (!data.picturesOnly) {
            AlhanTabs(VideoDownloadMode.entries.map { it.label }, controller.mode.ordinal) {
                controller.setMode(VideoDownloadMode.entries[it])
            }
            if (quality == null) Text("Format ini tidak tersedia. Pilih mode lain.", color = colors.textSecondary)
            else DiqotSettingsGroupCard {
                Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("Kualitas", Modifier.weight(1f), color = colors.textPrimary)
                    Text(quality.label, color = colors.primary)
                    Icon(if (expanded) DiqotIcons.ChevronUp else DiqotIcons.ChevronDown, "Pilihan kualitas",
                        Modifier.padding(start = 8.dp).size(18.dp), tint = colors.textSecondary)
                }
                if (expanded) controller.qualities.forEach { option ->
                    DiqotRadioRow(title = option.label, selected = option.key == quality.key,
                        description = "${option.detail} · ${option.sizeLabel()}",
                        onClick = { controller.selectQuality(option.key); expanded = false })
                }
            }
        }
        val estimate = quality?.sizeBytes?.let { " · ±${formatMusicFileSize(it)}" }.orEmpty()
        DiqotPrimaryButton("Unduh$estimate", start, Modifier.fillMaxWidth(),
            enabled = data.picturesOnly || quality != null, icon = DiqotIcons.Download)
    }
}

@Composable
internal fun AddonControls(controller: VideoDownloaderController) {
    val colors = DiqotTheme.colors
    var remove by remember { mutableStateOf(false) }
    val size = formatMusicFileSize(controller.addonSizeBytes ?: VideoDownloaderDefaults.FALLBACK_ADDON_BYTES)
    when (val addon = controller.addonState) {
        DownloaderAddonState.Checking -> Text("Memeriksa add-on…", color = colors.textSecondary)
        DownloaderAddonState.Unsupported -> Text("Add-on belum tersedia untuk perangkat ini.", color = colors.textSecondary)
        DownloaderAddonState.NotInstalled -> DiqotTonalButton("Pasang pengunduh · $size", controller::installAddon,
            modifier = Modifier.fillMaxWidth(), icon = DiqotIcons.Download)
        is DownloaderAddonState.Downloading -> {
            Text("Memasang pengunduh · ${formatMusicFileSize(addon.bytesRead)} / $size", color = colors.textSecondary)
            LinearProgressIndicator({ addon.fraction ?: 0f }, Modifier.fillMaxWidth(), color = colors.primary)
        }
        is DownloaderAddonState.Error -> {
            Text(addon.message, color = colors.error, style = MaterialTheme.typography.bodySmall)
            DiqotTextButton("Coba lagi", controller::retryAddonAction)
        }
        is DownloaderAddonState.Ready -> DiqotSettingsGroupCard {
            DiqotSettingsNavRow(DiqotIcons.Trash, "Hapus add-on", { remove = true },
                subtitle = "Pengunduh ${addon.version} · $size", destructive = true,
                enabled = controller.downloadState !is DownloaderDownloadState.Running)
        }
    }
    if (remove) DiqotConfirmDialog("Hapus add-on?", "File yang sudah diunduh tetap tersimpan.", "Hapus",
        onConfirm = { remove = false; controller.removeAddon() }, onDismiss = { remove = false }, destructive = true)
}
