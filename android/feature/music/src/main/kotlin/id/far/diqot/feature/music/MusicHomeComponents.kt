package id.far.diqot.feature.music

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotBottomSheet
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.nativebridge.MusicCollectionDetail
import id.far.diqot.core.nativebridge.MusicSong
import id.far.diqot.platform.media.MusicPlayerState

/** Kartu sampul untuk baris horizontal beranda (lagu Islami). */
@Composable
internal fun MusicCoverCard(
    title: String,
    subtitle: String,
    artworkUrl: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    Column(
        modifier = modifier
            .width(126.dp)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Xs),
    ) {
        MusicArtwork(
            url = artworkUrl,
            contentDescription = title,
            modifier = Modifier.size(126.dp),
            iconSize = 32.dp,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Sheet detail daftar lagu beranda: putar semua atau pilih lagu. */
@Composable
internal fun MusicCollectionSheet(
    detail: MusicCollectionDetail,
    playerState: MusicPlayerState,
    actions: MusicActions,
    onMore: (MusicSong) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DiqotTheme.colors
    DiqotBottomSheet(onDismissRequest = onDismiss, scrollable = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MusicArtwork(
                url = detail.thumbnailUrl.ifBlank { detail.songs.firstOrNull()?.thumbnailUrl.orEmpty() },
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                iconSize = 26.dp,
            )
            Spacer(Modifier.width(DiqotSpacing.Md))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = detail.title.ifBlank { "Koleksi" },
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = buildList {
                    if (detail.artist.isNotBlank()) add(detail.artist)
                    if (detail.subtitle.isNotBlank()) add(detail.subtitle)
                    add("${detail.songs.size} lagu")
                }.joinToString(" · ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (detail.songs.isEmpty()) {
            Text(
                text = "Belum ada lagu di koleksi ini.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        } else {
            DiqotTonalButton(
                text = "Putar semua",
                icon = DiqotIcons.Play,
                onClick = {
                    actions.playSongs(detail.songs, 0)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                minHeight = 52.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
                detail.songs.forEachIndexed { index, song ->
                    MusicSongRow(
                        song = song,
                        onClick = {
                            actions.playSongs(detail.songs, index)
                            onDismiss()
                        },
                        isCurrent = playerState.current?.videoId == song.videoId,
                        onMore = onMore,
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
}
