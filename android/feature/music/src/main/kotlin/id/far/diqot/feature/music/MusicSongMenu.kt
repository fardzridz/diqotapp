package id.far.diqot.feature.music

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import id.far.diqot.core.designsystem.components.DiqotConfirmDialog
import id.far.diqot.core.music.formatMusicFileSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotBottomSheet
import id.far.diqot.core.designsystem.components.DiqotSettingsDivider
import id.far.diqot.core.designsystem.components.DiqotSettingsNavRow
import id.far.diqot.core.music.MusicUserState
import id.far.diqot.core.nativebridge.MusicQueueMove
import id.far.diqot.core.nativebridge.MusicSong
import id.far.diqot.platform.media.MusicPlayerState

@Composable
internal fun MusicSongMenu(
    song: MusicSong,
    user: MusicUserState,
    player: MusicPlayerState,
    actions: MusicActions,
    offline: Boolean,
    downloading: Boolean,
    onPlaylist: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val online = remember(song.videoId) { uniffi.diqot_core.musicOnlineTrack(song.videoId) }
    val favorite = user.favorites.any { it.videoId == song.videoId }
    val download = user.downloads.firstOrNull { it.videoId == song.videoId }
    var confirm by remember(song) { mutableStateOf(false) }
    if (confirm && download != null) {
        DiqotConfirmDialog("Hapus dari perangkat?", "${song.title} dan salinan publiknya akan dihapus.",
            "Hapus lagu", onConfirm = { actions.deleteSongs(listOf(download)); onDismiss() },
            onDismiss = { confirm = false }, destructive = true)
    }
    val queued = song.videoId in player.queueIds
    fun enqueue(mode: MusicQueueMove) {
        actions.enqueue(song, mode, offline)
        onDismiss()
        val message = if (mode == MusicQueueMove.Next) "Diputar setelah lagu ini" else "Ditambahkan ke antrean"
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
    DiqotBottomSheet(onDismissRequest = onDismiss, scrollable = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MusicArtwork(song.thumbnailUrl, null, modifier = Modifier.size(52.dp))
            Spacer(Modifier.width(DiqotSpacing.Md))
            Column {
                Text(song.title, style = MaterialTheme.typography.titleMedium,
                    color = DiqotTheme.colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(song.artists.joinToString(", "), style = MaterialTheme.typography.bodySmall,
                    color = DiqotTheme.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        DiqotSettingsDivider()
        if (online && !offline) {
            DiqotSettingsNavRow(DiqotIcons.Music, "Putar sebagai lagu", onClick = {
                actions.playYoutube(song, false)
                onDismiss()
            })
        }
        if (player.current == null && (offline || !online)) {
            DiqotSettingsNavRow(DiqotIcons.Play, "Putar sekarang", onClick = {
                actions.enqueue(song, MusicQueueMove.Next, offline)
                onDismiss()
            })
        } else if (player.current?.videoId != song.videoId) {
            if (player.current != null) DiqotSettingsNavRow(
                DiqotIcons.SkipForward, "Putar setelah ini",
                subtitle = if (player.shuffleEnabled) "Menonaktifkan mode acak" else null,
                onClick = { enqueue(MusicQueueMove.Next) },
            )
            DiqotSettingsNavRow(
                DiqotIcons.List, if (queued) "Pindahkan ke akhir" else "Tambah ke antrean",
                subtitle = if (player.shuffleEnabled) "Menonaktifkan mode acak" else null,
                onClick = { enqueue(MusicQueueMove.End) },
            )
        }
        if (online) DiqotSettingsNavRow(
            DiqotIcons.Music,
            "Putar lagu serupa",
            onClick = {
                actions.playSimilar(song)
                onDismiss()
            },
        )
        DiqotSettingsNavRow(
            if (favorite) DiqotIcons.HeartFilled else DiqotIcons.HeartOutline,
            if (favorite) "Hapus dari favorit" else "Tambah ke favorit",
            onClick = { actions.toggleFavorite(song); onDismiss() },
        )
        DiqotSettingsNavRow(DiqotIcons.Plus, "Simpan ke playlist", onClick = { onDismiss(); onPlaylist() })
        if (download != null) {
            DiqotSettingsNavRow(DiqotIcons.Share, "Bagikan unduhan", onClick = {
                actions.shareDownload(download)
                onDismiss()
            })
            DiqotSettingsNavRow(DiqotIcons.Trash, "Hapus dari perangkat", { confirm = true },
                trailingText = formatMusicFileSize(download.sizeBytes), destructive = true)
        } else if (online) {
            DiqotSettingsNavRow(
                DiqotIcons.Download, if (downloading) "Sedang mengunduh" else "Unduh",
                enabled = !downloading,
                onClick = { actions.downloadSong(song); onDismiss() },
            )
        }
    }
}
