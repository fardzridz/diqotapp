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
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import id.far.diqot.core.music.formatMusicDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
private fun MediaPreview(file: DownloadItem, modifier: Modifier) {
    val context = LocalContext.current
    val colors = DiqotTheme.colors
    val image by produceState<ImageBitmap?>(null, file) {
        value = withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            runCatching {
                when {
                    Build.VERSION.SDK_INT >= 29 -> resolver.loadThumbnail(file.uri, Size(480, 480), null)
                    file.mime.startsWith("image/") -> {
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        resolver.openInputStream(file.uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                        opts.inJustDecodeBounds = false
                        while (maxOf(opts.outWidth, opts.outHeight) / opts.inSampleSize.coerceAtLeast(1) > 960) {
                            opts.inSampleSize = opts.inSampleSize.coerceAtLeast(1) * 2
                        }
                        resolver.openInputStream(file.uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                    }
                    else -> null
                }?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(modifier.clip(DiqotShapes.Md).background(colors.primaryContainer), contentAlignment = Alignment.Center) {
        val bitmap = image
        if (bitmap != null) Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(when {
            file.mime.startsWith("audio/") -> DiqotIcons.Music
            file.mime.startsWith("video/") -> DiqotIcons.Play
            else -> DiqotIcons.Folder
        }, null, tint = colors.onPrimaryContainer)
        if (file.duration > 0 && file.mime.startsWith("video/")) {
            Text(formatMusicDuration((file.duration / 1000).toInt()),
                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
                    .background(Color.Black.copy(alpha = .7f), RoundedCornerShape(6.dp)).padding(horizontal = 5.dp),
                color = Color.White, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun SelectionMark(checked: Boolean) {
    val colors = DiqotTheme.colors
    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(23.dp).clip(RoundedCornerShape(7.dp))
            .background(if (checked) colors.primary else colors.surface)
            .border(1.dp, if (checked) colors.primary else colors.textTertiary, RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center) {
            if (checked) Icon(DiqotIcons.Check, "Dipilih", Modifier.size(18.dp), tint = colors.onPrimary)
        }
    }
}

@Composable
internal fun PhotoTile(file: DownloadItem, selecting: Boolean, checked: Boolean, click: () -> Unit,
    more: () -> Unit, modifier: Modifier) {
    Box(modifier.aspectRatio(1.1f).clip(DiqotShapes.Md).clickable(onClick = click)
        .semantics { contentDescription = file.name }) {
        MediaPreview(file, Modifier.matchParentSize())
        Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) {
            if (selecting) SelectionMark(checked)
            else DiqotPlainIconButton(DiqotIcons.More, "Opsi ${file.title}", more,
                modifier = Modifier.background(Color.Black.copy(alpha = .46f), DiqotShapes.Circle),
                tint = Color.White)
        }
    }
}

@Composable
internal fun DownloadRow(
    file: DownloadItem, first: Boolean, last: Boolean, isCurrent: Boolean,
    selecting: Boolean, checked: Boolean, click: () -> Unit, more: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val top = if (first) 20.dp else 0.dp
    val bottom = if (last) 20.dp else 0.dp
    val video = file.mime.startsWith("video/")
    val song = file.song
    val ext = file.name.substringAfterLast('.', "").uppercase()
    val meta = listOf(ext, formatMusicFileSize(file.size)).filter { it.isNotBlank() }.joinToString(" · ")
    Column(Modifier.clip(RoundedCornerShape(top, top, bottom, bottom))
        .background(if (checked) colors.primaryContainer else colors.surface)) {
        AlhanRow(
            file.title, song?.artists?.joinToString(", ")?.ifBlank { meta } ?: meta, click,
            highlighted = isCurrent,
            leading = {
                if (song != null) MusicArtwork(song.thumbnailUrl, null, Modifier.size(48.dp))
                else MediaPreview(file, if (video) Modifier.size(100.dp, 66.dp) else Modifier.size(48.dp))
            },
            trailing = {
                if (selecting) SelectionMark(checked)
                else DiqotPlainIconButton(DiqotIcons.More, "Opsi ${file.title}", more, tint = colors.textSecondary)
            },
        )
        if (!last) DiqotSettingsDivider(start = if (video) 124.dp else 72.dp)
    }
}

@Composable
internal fun FileMenu(file: DownloadItem, ask: Boolean, dismiss: () -> Unit, delete: () -> Unit) {
    val context = LocalContext.current
    var detail by remember(file) { mutableStateOf(false) }
    DiqotBottomSheet(onDismissRequest = dismiss, scrollable = true) {
        Text(if (detail) file.name else file.title, style = MaterialTheme.typography.titleLarge,
            color = DiqotTheme.colors.textPrimary)
        if (detail) {
            MusicInfoRow("Format", file.mime)
            MusicInfoRow("Ukuran", formatMusicFileSize(file.size))
            MusicInfoRow("Disimpan", formatMusicTimestamp(file.added))
            if (file.duration > 0) MusicInfoRow("Durasi", formatMusicDuration((file.duration / 1000).toInt()))
            Text(file.folder, style = MaterialTheme.typography.bodyMedium, color = DiqotTheme.colors.textSecondary)
            DiqotTonalButton("Kembali", { detail = false }, modifier = Modifier.fillMaxWidth())
        } else {
            Text(formatMusicFileSize(file.size), color = DiqotTheme.colors.textSecondary)
            DiqotSettingsGroupCard {
                DiqotSettingsNavRow(DiqotIcons.External, "Buka di aplikasi lain", {
                    dismiss()
                    context.launchMedia(file, share = false, ask = ask)
                })
                DiqotSettingsDivider()
                DiqotSettingsNavRow(DiqotIcons.Share, "Bagikan", {
                    dismiss()
                    context.launchMedia(file, share = true, ask = true)
                })
                DiqotSettingsDivider()
                DiqotSettingsNavRow(DiqotIcons.Info, "Detail file", { detail = true })
                DiqotSettingsDivider()
                DiqotSettingsNavRow(DiqotIcons.Trash, "Hapus dari perangkat", delete, destructive = true)
            }
        }
    }
}
