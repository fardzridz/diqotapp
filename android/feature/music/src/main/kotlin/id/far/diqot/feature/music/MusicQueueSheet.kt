package id.far.diqot.feature.music

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotBottomSheet
import id.far.diqot.core.designsystem.components.DiqotFilterChip
import id.far.diqot.core.designsystem.components.DiqotRadioDot
import id.far.diqot.core.designsystem.components.DiqotSettingsDivider
import id.far.diqot.core.designsystem.components.DiqotSettingsGroupCard
import id.far.diqot.core.designsystem.components.DiqotTextButton
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.designsystem.components.rememberHapticTick
import id.far.diqot.core.music.musicQueueFilteredIndices
import id.far.diqot.core.nativebridge.MusicQueueFilter
import id.far.diqot.core.nativebridge.MusicQueueMove
import id.far.diqot.platform.media.MusicNowPlaying

/**
 * Sheet "Antrean" gaya Auvalys: filter Semua / Belum diputar / Sudah diputar, mode Ubah untuk
 * memilih lagu (Pilih semua / Pilih yang sudah diputar), lalu Putar berikutnya / Nanti /
 * Keluarkan. Logika filter & urutan baru dihitung Rust music-engine.
 */
@Composable
internal fun MusicQueueSheet(
    queue: List<MusicNowPlaying>,
    currentVideoId: String?,
    playedIds: List<String>,
    onJump: (Int) -> Unit,
    onReorder: (Collection<String>, MusicQueueMove) -> Unit,
    onRemove: (Collection<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DiqotTheme.colors
    var filter by remember { mutableStateOf(MusicQueueFilter.All) }
    var editing by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    val playedSet = remember(playedIds) { playedIds.toSet() }
    val queueIds = remember(queue) { queue.map { it.videoId } }
    val visibleIndices = remember(queueIds, playedSet, currentVideoId, filter) {
        musicQueueFilteredIndices(queueIds, playedSet, currentVideoId, filter)
    }
    val visibleIds = remember(visibleIndices, queueIds) {
        visibleIndices.mapNotNull { index -> queueIds.getOrNull(index) }
    }
    val allVisibleSelected = visibleIds.isNotEmpty() && visibleIds.all { it in selectedIds }
    val hasPlayed = remember(queueIds, playedSet) { queueIds.any { it in playedSet } }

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
                    text = "Antrean",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Text(
                    text = if (editing) {
                        if (selectedIds.isEmpty()) "Pilih lagu" else "${selectedIds.size} dipilih"
                    } else {
                        "${queue.size} lagu"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            if (queue.isNotEmpty()) {
                DiqotTextButton(
                    text = if (editing) "Selesai" else "Ubah",
                    onClick = {
                        editing = !editing
                        selectedIds = emptySet()
                    },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
        ) {
            QueueFilterChip(
                label = "Semua",
                selected = filter == MusicQueueFilter.All,
                onClick = { filter = MusicQueueFilter.All },
                modifier = Modifier.weight(1f),
            )
            QueueFilterChip(
                label = "Belum diputar",
                selected = filter == MusicQueueFilter.Upcoming,
                onClick = { filter = MusicQueueFilter.Upcoming },
                modifier = Modifier.weight(1f),
            )
            QueueFilterChip(
                label = "Sudah diputar",
                selected = filter == MusicQueueFilter.Played,
                onClick = { filter = MusicQueueFilter.Played },
                modifier = Modifier.weight(1f),
            )
        }

        if (editing) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DiqotTextButton(
                    text = if (allVisibleSelected) "Batalkan semua" else "Pilih semua",
                    enabled = visibleIds.isNotEmpty(),
                    onClick = {
                        selectedIds = if (allVisibleSelected) {
                            selectedIds - visibleIds.toSet()
                        } else {
                            selectedIds + visibleIds
                        }
                    },
                )
                DiqotTextButton(
                    text = "Pilih yang sudah diputar",
                    enabled = hasPlayed,
                    onClick = {
                        selectedIds = queueIds.filter { it in playedSet }.toSet()
                    },
                )
            }
        }

        if (visibleIndices.isEmpty()) {
            Text(
                text = if (queue.isEmpty()) "Antrean kosong." else "Tidak ada lagu di filter ini.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(vertical = DiqotSpacing.Lg),
            )
        } else {
            DiqotSettingsGroupCard {
                visibleIndices.forEachIndexed { position, index ->
                    val song = queue.getOrNull(index) ?: return@forEachIndexed
                    val isCurrent = song.videoId == currentVideoId
                    val isPlayed = song.videoId in playedSet
                    val isSelected = song.videoId in selectedIds
                    QueueSongRow(
                        song = song,
                        isCurrent = isCurrent,
                        isPlayed = isPlayed,
                        editing = editing,
                        selected = isSelected,
                        onClick = {
                            if (editing) {
                                selectedIds = if (isSelected) {
                                    selectedIds - song.videoId
                                } else {
                                    selectedIds + song.videoId
                                }
                            } else {
                                onJump(index)
                            }
                        },
                    )
                    if (position < visibleIndices.lastIndex) {
                        DiqotSettingsDivider(start = DiqotSpacing.CardPadding)
                    }
                }
            }
        }

        if (editing) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
            ) {
                DiqotTonalButton(
                    text = "Berikutnya",
                    enabled = selectedIds.isNotEmpty(),
                    horizontalPadding = DiqotSpacing.Sm,
                    onClick = {
                        onReorder(selectedIds, MusicQueueMove.Next)
                        selectedIds = emptySet()
                    },
                    modifier = Modifier.weight(1f),
                )
                DiqotTonalButton(
                    text = "Nanti",
                    enabled = selectedIds.isNotEmpty(),
                    horizontalPadding = DiqotSpacing.Sm,
                    onClick = {
                        onReorder(selectedIds, MusicQueueMove.End)
                        selectedIds = emptySet()
                    },
                    modifier = Modifier.weight(1f),
                )
                DiqotTonalButton(
                    text = "Keluarkan",
                    enabled = selectedIds.isNotEmpty(),
                    horizontalPadding = DiqotSpacing.Sm,
                    containerColor = colors.surfaceMuted,
                    contentColor = colors.error,
                    onClick = {
                        onRemove(selectedIds)
                        selectedIds = emptySet()
                    },
                    modifier = Modifier.weight(1f),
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

@Composable
private fun QueueFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DiqotFilterChip(
        text = label,
        onClick = onClick,
        selected = selected,
        modifier = modifier,
        fillWidth = true,
    )
}

@Composable
private fun QueueSongRow(
    song: MusicNowPlaying,
    isCurrent: Boolean,
    isPlayed: Boolean,
    editing: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val haptic = rememberHapticTick()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptic()
                onClick()
            }
            .padding(horizontal = DiqotSpacing.Md, vertical = DiqotSpacing.Sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (editing) {
            DiqotRadioDot(selected = selected)
            Spacer(Modifier.width(DiqotSpacing.Md))
        }
        MusicArtwork(
            url = song.thumbnailUrl,
            contentDescription = null,
            modifier = Modifier.size(42.dp),
            shape = DiqotShapes.Md,
            iconSize = 18.dp,
        )
        Spacer(Modifier.width(DiqotSpacing.Md))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isCurrent) colors.primary else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = buildString {
                append(song.artists.joinToString(", ").ifBlank { "Tanpa artis" })
                when {
                    isCurrent -> append(" · Sedang diputar")
                    isPlayed -> append(" · Sudah diputar")
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (isCurrent) colors.primary else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
