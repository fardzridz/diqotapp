package id.far.diqot.feature.music

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotPlainIconButton
import id.far.diqot.core.music.formatMusicDuration
import id.far.diqot.core.nativebridge.MusicSong

/** Ruang bawah tab Alhan: ruang bottom nav + ruang mini player bila ada lagu aktif. */
internal fun musicTabBottomInset(hasMiniPlayer: Boolean): Dp =
    DiqotSpacing.BottomNavSpace + if (hasMiniPlayer) 78.dp else 0.dp

/** Baris lagu ringkas: cover, judul, artis · durasi (+ info tambahan), aksi favorit/ekstra. */
@Composable
internal fun MusicSongRow(
    song: MusicSong,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    isCurrent: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    meta: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = DiqotTheme.colors
    val parts = buildList {
        if (isCurrent) add("Sedang diputar")
        val artists = song.artists.joinToString(", ")
        if (artists.isNotBlank()) add(artists)
        if (song.durationSeconds > 0) add(formatMusicDuration(song.durationSeconds))
        if (!meta.isNullOrBlank()) add(meta)
    }
    DiqotCard(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(DiqotSpacing.Md),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MusicArtwork(
                url = song.thumbnailUrl,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                shape = id.far.diqot.core.designsystem.DiqotShapes.Md,
                iconSize = 20.dp,
            )
            Spacer(Modifier.width(DiqotSpacing.Md))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) colors.primary else colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = parts.joinToString(" · ").ifBlank { "Tanpa artis" },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            when {
                trailing != null -> trailing()
                onToggleFavorite != null || onAddToPlaylist != null -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onToggleFavorite != null) {
                        DiqotPlainIconButton(
                            icon = if (isFavorite) DiqotIcons.HeartFilled else DiqotIcons.HeartOutline,
                            contentDescription = if (isFavorite) "Hapus dari favorit" else "Tambah ke favorit",
                            onClick = onToggleFavorite,
                            tint = if (isFavorite) colors.primary else colors.textSecondary,
                        )
                    }
                    if (onAddToPlaylist != null) {
                        DiqotPlainIconButton(
                            icon = DiqotIcons.Plus,
                            contentDescription = "Tambah ke playlist",
                            onClick = onAddToPlaylist,
                            tint = colors.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

/** Kartu informasi dengan label + nilai (dipakai di tab Pengaturan). */
@Composable
internal fun MusicInfoRow(label: String, value: String) {
    val colors = DiqotTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
        )
    }
}
