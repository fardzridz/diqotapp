package id.far.diqot.feature.music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotPlainIconButton
import id.far.diqot.platform.media.MusicPlayerState

/** Mini player persisten di atas bottom bar selama ada lagu aktif (tampil di 3 tab Alhan). */
@Composable
internal fun MiniPlayer(
    state: MusicPlayerState,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = state.current ?: return
    val colors = DiqotTheme.colors
    DiqotCard(
        onClick = onOpenNowPlaying,
        modifier = modifier,
        shape = DiqotShapes.Lg,
        contentPadding = PaddingValues(
            start = DiqotSpacing.Md,
            end = DiqotSpacing.Xs,
            top = DiqotSpacing.Sm,
            bottom = DiqotSpacing.Sm,
        ),
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MusicArtwork(
                url = current.thumbnailUrl,
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                shape = DiqotShapes.Md,
                iconSize = 20.dp,
            )
            Spacer(Modifier.width(DiqotSpacing.Md))
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = current.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = when {
                        state.preparing -> "Menyiapkan lagu…"
                        state.errorMessage != null -> "Gagal memutar · ketuk untuk detail"
                        else -> current.artists.joinToString(", ").ifBlank { "Tanpa artis" }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.errorMessage != null) colors.error else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (state.preparing || state.isBuffering) {
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = colors.primary,
                        strokeWidth = 2.dp,
                    )
                }
            } else {
                DiqotPlainIconButton(
                    icon = if (state.isPlaying) DiqotIcons.Pause else DiqotIcons.Play,
                    contentDescription = if (state.isPlaying) "Jeda" else "Putar",
                    onClick = onTogglePlayPause,
                )
            }
            DiqotPlainIconButton(
                icon = DiqotIcons.SkipForward,
                contentDescription = "Berikutnya",
                onClick = onNext,
            )
        }
        val fraction = (state.positionMs.toFloat() / maxOf(state.durationMs, 1L).toFloat()).coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(DiqotShapes.Pill)
                .background(colors.surfaceInset),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(colors.primary),
            )
        }
    }
}
