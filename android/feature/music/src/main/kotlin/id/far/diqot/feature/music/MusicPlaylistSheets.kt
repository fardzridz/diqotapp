package id.far.diqot.feature.music

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotBottomSheet
import id.far.diqot.core.designsystem.components.DiqotConfirmDialog
import id.far.diqot.core.designsystem.components.DiqotField
import id.far.diqot.core.designsystem.components.DiqotPlainIconButton
import id.far.diqot.core.designsystem.components.DiqotSettingsDestructiveRow
import id.far.diqot.core.designsystem.components.DiqotSettingsDivider
import id.far.diqot.core.designsystem.components.DiqotSettingsGroupCard
import id.far.diqot.core.designsystem.components.DiqotSettingsNavRow
import id.far.diqot.core.designsystem.components.DiqotTextButton
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.music.MusicPlaylist
import id.far.diqot.core.music.normalizePlaylistName
import id.far.diqot.core.nativebridge.MusicSong

/** Sheet buat playlist baru (opsional langsung berisi satu lagu). */
@Composable
internal fun CreatePlaylistSheet(
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DiqotTheme.colors
    var name by remember { mutableStateOf("") }
    val cleanName = normalizePlaylistName(name)
    DiqotBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = "Playlist baru",
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
        )
        DiqotField(
            value = name,
            onValueChange = { name = it.take(60) },
            label = "Nama playlist",
            placeholder = "Mis. Lagu santai",
        )
        DiqotTonalButton(
            text = "Simpan",
            enabled = cleanName.isNotEmpty(),
            onClick = {
                onCreate(cleanName)
                onDismiss()
            },
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
        DiqotTonalButton(
            text = "Batal",
            containerColor = colors.surfaceMuted,
            contentColor = colors.textPrimary,
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 48.dp,
        )
    }
}

/** Sheet pilih playlist untuk memasukkan [song], atau buat playlist baru berisi lagu itu. */
@Composable
internal fun AddToPlaylistSheet(
    song: MusicSong,
    playlists: List<MusicPlaylist>,
    onAdd: (String, MusicSong) -> Unit,
    onCreate: (String, MusicSong) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DiqotTheme.colors
    var creating by remember { mutableStateOf(playlists.isEmpty()) }
    var name by remember { mutableStateOf("") }
    val cleanName = normalizePlaylistName(name)
    DiqotBottomSheet(onDismissRequest = onDismiss, scrollable = true) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Tambah ke playlist",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = song.title,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (creating) {
            DiqotField(
                value = name,
                onValueChange = { name = it.take(60) },
                label = "Nama playlist",
                placeholder = "Mis. Lagu santai",
            )
            DiqotTonalButton(
                text = "Buat & masukkan",
                enabled = cleanName.isNotEmpty(),
                onClick = {
                    onCreate(cleanName, song)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                minHeight = 52.dp,
            )
            if (playlists.isNotEmpty()) {
                DiqotTonalButton(
                    text = "Kembali ke daftar",
                    containerColor = colors.surfaceMuted,
                    contentColor = colors.textPrimary,
                    onClick = { creating = false },
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = 48.dp,
                )
            }
        } else {
            DiqotSettingsGroupCard {
                playlists.forEachIndexed { index, playlist ->
                    DiqotSettingsNavRow(
                        icon = DiqotIcons.Folder,
                        title = playlist.name,
                        subtitle = "${playlist.songs.size} lagu",
                        onClick = {
                            onAdd(playlist.id, song)
                            onDismiss()
                        },
                    )
                    if (index < playlists.lastIndex) {
                        DiqotSettingsDivider()
                    }
                }
                if (playlists.isNotEmpty()) {
                    DiqotSettingsDivider()
                }
                DiqotSettingsNavRow(
                    icon = DiqotIcons.Plus,
                    title = "Playlist baru",
                    subtitle = "Buat dan masukkan lagu ini",
                    onClick = { creating = true },
                )
            }
        }
        DiqotTonalButton(
            text = "Tutup",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
    }
}

/** Sheet detail playlist: putar semua, putar per lagu, keluarkan lagu, atau hapus playlist. */
@Composable
internal fun PlaylistDetailSheet(
    playlist: MusicPlaylist,
    onPlay: (List<MusicSong>, Int) -> Unit,
    onMore: (MusicSong) -> Unit,
    onRemoveSong: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DiqotTheme.colors
    var confirmDelete by remember { mutableStateOf(false) }
    DiqotBottomSheet(onDismissRequest = onDismiss, scrollable = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${playlist.songs.size} lagu",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            DiqotTextButton(
                text = "Hapus",
                color = colors.error,
                onClick = { confirmDelete = true },
            )
        }
        if (playlist.songs.isEmpty()) {
            Text(
                text = "Belum ada lagu. Tambahkan dari hasil pencarian atau Sedang Diputar.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        } else {
            DiqotTonalButton(
                text = "Putar semua",
                icon = DiqotIcons.Play,
                onClick = {
                    onPlay(playlist.songs, 0)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                minHeight = 52.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
                playlist.songs.forEachIndexed { index, song ->
                    MusicSongRow(
                        onMore = onMore,
                        song = song,
                        onClick = {
                            onPlay(playlist.songs, index)
                            onDismiss()
                        },
                        trailing = {
                            DiqotPlainIconButton(
                                icon = DiqotIcons.Trash,
                                contentDescription = "Keluarkan ${song.title}",
                                tint = colors.error,
                                onClick = { onRemoveSong(playlist.id, song.videoId) },
                            )
                        },
                    )
                }
            }
        }
        DiqotTonalButton(
            text = "Tutup",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            minHeight = 52.dp,
        )
    }

    if (confirmDelete) {
        DiqotConfirmDialog(
            title = "Hapus playlist?",
            message = "\"${playlist.name}\" akan dihapus. Favorit dan unduhan tidak terpengaruh.",
            confirmLabel = "Hapus",
            destructive = true,
            onConfirm = {
                confirmDelete = false
                onDeletePlaylist(playlist.id)
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
