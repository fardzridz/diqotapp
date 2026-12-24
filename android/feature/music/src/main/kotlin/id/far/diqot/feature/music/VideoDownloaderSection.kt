package id.far.diqot.feature.music

import android.Manifest
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotConfirmDialog
import id.far.diqot.core.designsystem.components.DiqotField
import id.far.diqot.core.designsystem.components.DiqotIconCircle
import id.far.diqot.core.designsystem.components.DiqotInfoDialog
import id.far.diqot.core.designsystem.components.DiqotPrimaryButton
import id.far.diqot.core.designsystem.components.DiqotRadioRow
import id.far.diqot.core.designsystem.components.DiqotSegmentedPill
import id.far.diqot.core.designsystem.components.DiqotTextButton
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.music.formatMusicFileSize
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val PASTE_MISSED_MESSAGE = "Tidak ada link yang bisa ditempel di clipboard."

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

/** Bagian Pengunduh Video di halaman Download (tab Download Modul Alhan). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VideoDownloaderSection(
    controller: VideoDownloaderController,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val context = LocalContext.current
    val view = LocalView.current
    var showInstallDialog by remember { mutableStateOf(false) }
    var showRemoveDialog by remember { mutableStateOf(false) }
    var whySite by remember { mutableStateOf<Pair<String, String>?>(null) }
    val downloadRunning = controller.downloadState is DownloaderDownloadState.Running
    DisposableEffect(downloadRunning) {
        view.keepScreenOn = downloadRunning
        onDispose { view.keepScreenOn = false }
    }
    LaunchedEffect(Unit) { controller.start() }
    val notice = controller.notice
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(3_200L)
            controller.dismissNotice()
        }
    }
    // Setara NotifyAsk AbsentMotion: minta izin notifikasi sekali sebelum unduhan pertama.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { controller.startDownload() }
    val startDownloadWithPermission: () -> Unit = {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            val launched = runCatching {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }.isSuccess
            if (!launched) controller.startDownload()
        } else {
            controller.startDownload()
        }
    }
    val addonBytes = controller.addonSizeBytes ?: VideoDownloaderDefaults.FALLBACK_ADDON_BYTES
    val addonMb = (addonBytes / (1024f * 1024f)).roundToInt().coerceAtLeast(1)

    DiqotCard(
        modifier = modifier,
        contentPadding = PaddingValues(DiqotSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DiqotIconCircle(
                icon = DiqotIcons.Download,
                size = 44.dp,
                containerColor = colors.primaryContainer,
                tint = colors.onPrimaryContainer,
                iconSize = 22.dp,
            )
            Spacer(Modifier.width(DiqotSpacing.Md))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "Pengunduh Video",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = VideoDownloaderDefaults.SUPPORTED_SITES,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        when (val addon = controller.addonState) {
            DownloaderAddonState.Checking -> {
                AddonStatusRow(text = "Memuat add-on…", loading = true)
            }

            DownloaderAddonState.Unsupported -> {
                Text(
                    text = "Pengunduh video membutuhkan HP dengan prosesor 64-bit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            DownloaderAddonState.NotInstalled -> {
                Text(
                    text = "Unduhan butuh add-on. Sekali unduh ±$addonMb MB berisi mesin pengunduh Rust murni (tanpa Python). Setelah terpasang, video dan audio bisa disimpan dari YouTube, TikTok, Instagram, X, dan Reddit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                DiqotPrimaryButton(
                    text = "Unduh add-on (±$addonMb MB)",
                    icon = DiqotIcons.Download,
                    onClick = { showInstallDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            is DownloaderAddonState.Downloading -> {
                val fraction = addon.fraction
                val percent = fraction?.let { (it * 100f).roundToInt() }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (percent != null) "Mengunduh add-on… $percent%" else "Mengunduh add-on…",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    if (fraction != null) {
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(DiqotShapes.Pill),
                            color = colors.primary,
                            trackColor = colors.surfaceInset,
                            strokeCap = StrokeCap.Round,
                            gapSize = 0.dp,
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(DiqotShapes.Pill),
                            color = colors.primary,
                            trackColor = colors.surfaceInset,
                            strokeCap = StrokeCap.Round,
                            gapSize = 0.dp,
                        )
                    }
                    Text(
                        text = "${formatMusicFileSize(addon.bytesRead)} / ${formatMusicFileSize(addon.totalBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            is DownloaderAddonState.Ready -> {
                ReadyAddonContent(
                    controller = controller,
                    onDownloadClick = startDownloadWithPermission,
                    onPaste = {
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        val pasted = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        val link = findSupportedDownloaderLink(pasted)
                        if (link != null) {
                            controller.onLinkTextChange(link)
                        } else {
                            controller.onLinkTextChange("")
                            controller.showNotice(PASTE_MISSED_MESSAGE)
                        }
                    },
                    onWhySite = { site, reason -> whySite = site to reason },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Add-on v${addon.version}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                    )
                    DiqotTextButton(
                        text = "Hapus add-on",
                        onClick = { showRemoveDialog = true },
                        color = colors.error,
                    )
                }
            }

            is DownloaderAddonState.Error -> {
                Text(
                    text = addon.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                )
                DiqotTonalButton(
                    text = "Coba lagi",
                    icon = DiqotIcons.Refresh,
                    onClick = controller::retryAddonAction,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (notice != null) {
            Text(
                text = notice,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }

    if (showInstallDialog) {
        val isUpdate = controller.addonState is DownloaderAddonState.Ready
        DiqotConfirmDialog(
            title = if (isUpdate) "Perbarui add-on?" else "Unduh add-on Pengunduh Video?",
            message = "Sekali unduh ±$addonMb MB berisi mesin pengunduh Rust murni (tanpa Python/yt-dlp). " +
                "Setelah terpasang, video/audio bisa disimpan dari YouTube, TikTok, Instagram, X, dan Reddit. " +
                "Add-on bisa dihapus kapan saja di bagian ini.",
            confirmLabel = "Download",
            onConfirm = {
                showInstallDialog = false
                controller.installAddon()
            },
            onDismiss = { showInstallDialog = false },
        )
    }
    if (showRemoveDialog) {
        DiqotConfirmDialog(
            title = "Hapus add-on?",
            message = "Add-on Pengunduh Video akan dihapus dari perangkat. Pengunduh Video tidak bisa dipakai sampai add-on diunduh lagi.",
            confirmLabel = "Hapus",
            destructive = true,
            onConfirm = {
                showRemoveDialog = false
                controller.removeAddon()
            },
            onDismiss = { showRemoveDialog = false },
        )
    }
    whySite?.let { (site, reason) ->
        DiqotInfoDialog(
            title = site,
            message = reason,
            onDismiss = { whySite = null },
            buttonLabel = "OK",
        )
    }
}

@Composable
private fun AddonStatusRow(text: String, loading: Boolean) {
    val colors = DiqotTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = colors.primary,
                strokeWidth = 2.dp,
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadyAddonContent(
    controller: VideoDownloaderController,
    onDownloadClick: () -> Unit,
    onPaste: () -> Unit,
    onWhySite: (String, String) -> Unit,
) {
    val colors = DiqotTheme.colors
    val isPictureProbe = (controller.probeState as? DownloaderProbeState.Ready)?.info?.picturesOnly == true
    DiqotField(
        value = controller.linkText,
        onValueChange = controller::onLinkTextChange,
        label = "Link video",
        placeholder = "Tempel link video atau postingan (YouTube, TikTok, Instagram, X, Pinterest, Bluesky…)",
        modifier = Modifier.fillMaxWidth(),
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiqotTonalButton(
            text = "Tempel",
            icon = DiqotIcons.Folder,
            onClick = onPaste,
            minHeight = 44.dp,
            horizontalPadding = DiqotSpacing.Lg,
        )
        if (controller.linkText.isNotBlank()) {
            DiqotTextButton(text = "Hapus link", onClick = controller::clearLink)
        }
    }

    when (val probe = controller.probeState) {
        DownloaderProbeState.Idle -> Unit
        DownloaderProbeState.Checking -> AddonStatusRow(text = "Membaca link…", loading = true)
        is DownloaderProbeState.Failed -> {
            Text(
                text = probe.message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.error,
            )
            if (findSupportedDownloaderLink(controller.linkText) != null) {
                DiqotTextButton(text = "Coba lagi", icon = DiqotIcons.Refresh, onClick = controller::retryProbe)
            }
        }

        is DownloaderProbeState.Ready -> {
            val info = probe.info
            val picturesOnly = info.picturesOnly
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MusicArtwork(
                    url = info.thumbnail,
                    contentDescription = info.title,
                    modifier = Modifier.size(84.dp),
                    shape = DiqotShapes.Md,
                    iconSize = 26.dp,
                )
                Spacer(Modifier.width(DiqotSpacing.Md))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = info.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val duration = formatDownloaderDuration(info.durationSeconds)
                    val kindLabel = when {
                        picturesOnly -> "Foto"
                        info.kind == "video" -> "Video"
                        else -> "Media"
                    }
                    Text(
                        text = listOfNotNull(info.site, duration.takeIf { it.isNotBlank() }, kindLabel).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Text(
                        text = if (picturesOnly) "${info.first.pictures.size} foto" else "${info.first.formats.size} format tersedia",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                    )
                }
            }

            if (picturesOnly) {
                // Setara AbsentMotion: postingan foto disimpan apa adanya tanpa pilihan mode/kualitas.
                Text(
                    text = "Postingan ini berisi foto. Semua foto disimpan ke galeri tanpa pilihan kualitas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DiqotShapes.Md)
                        .background(colors.surfaceInset)
                        .padding(16.dp),
                )
            } else {
                Text(
                    text = "Yang disimpan",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                DiqotSegmentedPill(
                    options = VideoDownloadMode.entries.map { it.label },
                    selectedIndex = controller.mode.ordinal,
                    onSelect = { index ->
                        controller.setMode(VideoDownloadMode.entries.getOrNull(index) ?: VideoDownloadMode.Both)
                    },
                    enabled = controller.downloadState !is DownloaderDownloadState.Running,
                )

                Text(
                    text = "Kualitas",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                if (controller.qualities.isEmpty()) {
                    Text(
                        text = "Tidak ada pilihan kualitas untuk mode ini. Coba mode lain.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        controller.qualities.forEach { quality ->
                            DiqotRadioRow(
                                title = quality.label,
                                description = "${quality.detail} · ${quality.sizeLabel()}",
                                selected = controller.selectedQualityKey == quality.key,
                                enabled = controller.downloadState !is DownloaderDownloadState.Running,
                                onClick = { controller.selectQuality(quality.key) },
                            )
                        }
                    }
                }
            }
        }
    }

    when (val download = controller.downloadState) {
        DownloaderDownloadState.Idle -> Unit
        is DownloaderDownloadState.Running -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = when {
                        download.finalizing -> if (isPictureProbe) "Menyimpan ke galeri…" else "Menggabungkan & menyimpan ke galeri…"
                        controller.cancelRequested -> "Membatalkan unduhan…"
                        download.percent != null -> "Mengunduh… ${download.percent}%"
                        else -> "Mengunduh…"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                val fraction = if (download.total > 0L) {
                    (download.done.toFloat() / download.total.toFloat()).coerceIn(0f, 1f)
                } else {
                    null
                }
                if (fraction != null || download.finalizing) {
                    LinearProgressIndicator(
                        progress = { fraction ?: 1f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(DiqotShapes.Pill),
                        color = colors.primary,
                        trackColor = colors.surfaceInset,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(DiqotShapes.Pill),
                        color = colors.primary,
                        trackColor = colors.surfaceInset,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                    )
                }
                if (!download.finalizing && download.done > 0L) {
                    Text(
                        text = if (download.total > 0L) {
                            "${formatMusicFileSize(download.done)} / ${formatMusicFileSize(download.total)}"
                        } else {
                            formatMusicFileSize(download.done)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                if (!download.finalizing) {
                    DiqotTonalButton(
                        text = if (controller.cancelRequested) "Membatalkan…" else "Batal",
                        onClick = controller::cancelDownload,
                        enabled = !controller.cancelRequested,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        is DownloaderDownloadState.Done -> {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                download.files.forEach { file ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = DiqotIcons.Check,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = file.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Tersimpan di ${file.location} · ${formatMusicFileSize(file.sizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
                DiqotTextButton(text = "Selesai", onClick = controller::clearDownloadState)
            }
        }

        is DownloaderDownloadState.Error -> {
            Text(
                text = download.message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.error,
            )
            DiqotTextButton(text = "Tutup", onClick = controller::clearDownloadState)
        }

        is DownloaderDownloadState.Cancelled -> {
            Text(
                text = download.message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            DiqotTextButton(text = "Tutup", onClick = controller::clearDownloadState)
        }
    }

    val readyInfo = (controller.probeState as? DownloaderProbeState.Ready)?.info
    val canDownload = readyInfo != null &&
        (readyInfo.picturesOnly || controller.selectedQualityKey != null) &&
        controller.downloadState !is DownloaderDownloadState.Running
    DiqotPrimaryButton(
        text = if (controller.downloadState is DownloaderDownloadState.Running) "Mengunduh…" else "Download",
        icon = DiqotIcons.Download,
        enabled = canDownload,
        onClick = onDownloadClick,
        modifier = Modifier.fillMaxWidth(),
    )

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (DownloaderSupportedSites.isNotEmpty()) {
            Text(
                text = "Didukung: " + DownloaderSupportedSites.joinToString(", ") { it.title },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                color = colors.textSecondary,
            )
        }
        if (DownloaderPartialSites.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                Text(
                    text = "Dukungan sebagian:",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                DownloaderPartialSites.forEachIndexed { index, site ->
                    Text(
                        text = site.title + if (index < DownloaderPartialSites.lastIndex) "," else "",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            textDecoration = TextDecoration.Underline,
                        ),
                        color = colors.textPrimary,
                        modifier = Modifier
                            .clickable { site.partialNote?.let { onWhySite(site.title, it) } }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                    )
                }
            }
        }
        Text(
            text = VideoDownloaderDefaults.LEGAL_NOTE,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
            color = colors.textTertiary,
        )
    }
}
