package id.far.diqot.feature.music

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.components.LocalDiqotEffects
import id.far.diqot.platform.media.MusicPlayerState

/** Data ringan Mini Player yang diangkat ke level aplikasi agar sinkron dengan BottomNav. */
data class MusicMiniPlayerUiState(
    val videoId: String,
    val title: String,
    val artists: String,
    val artworkUrl: String,
    val isPlaying: Boolean,
    val isPreparing: Boolean,
    val isBuffering: Boolean,
    val hasError: Boolean,
    val progress: Float,
)

fun MusicPlayerState.toMiniPlayerUiState(): MusicMiniPlayerUiState? {
    val current = current ?: return null
    return MusicMiniPlayerUiState(
        videoId = current.videoId,
        title = current.title,
        artists = current.artists.joinToString(", ").ifBlank { "Tanpa artis" },
        artworkUrl = current.thumbnailUrl,
        isPlaying = isPlaying,
        isPreparing = preparing,
        isBuffering = isBuffering,
        hasError = errorMessage != null,
        progress = (positionMs.toFloat() / maxOf(durationMs, 1L).toFloat()).coerceIn(0f, 1f),
    )
}

/**
 * Latar kapsul Mini Player: cover ter-blur (downscale 32x32 + box blur CPU, API 26+),
 * scrim gelap 45% agar teks putih tetap terbaca, dengan fallback hijau gelap.
 * Border & bentuk pil diatur oleh pemilik kapsul (DiqotMorphBottomBar).
 */
@Composable
fun AlhanMiniPlayerBackground(
    artworkUrl: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val blurred by produceState<ImageBitmap?>(
        initialValue = MusicCoverCache.cachedBlurred(artworkUrl),
        key1 = artworkUrl,
    ) {
        value = MusicCoverCache.loadBlurred(context, artworkUrl)
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF24574A), Color(0xFF102F28)),
                ),
            ),
    ) {
        blurred?.let { bitmap ->
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f)),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AlhanMiniPlayerContent(
    state: MusicMiniPlayerUiState,
    collapsed: Boolean,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val marqueeEnabled = LocalDiqotEffects.current.marquee
    Row(
        modifier = modifier
            .fillMaxSize()
            .clickable(role = Role.Button, onClick = onOpenNowPlaying)
            .padding(
                PaddingValues(
                    start = if (collapsed) 10.dp else 12.dp,
                    end = 4.dp,
                    top = 8.dp,
                    bottom = 8.dp,
                ),
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MusicArtwork(
            url = state.artworkUrl,
            contentDescription = null,
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(10.dp),
            iconSize = 18.dp,
        )
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = state.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = Color.White,
                maxLines = 1,
                modifier = if (marqueeEnabled) {
                    Modifier.basicMarquee(initialDelayMillis = 1_200, velocity = 24.dp)
                } else {
                    Modifier
                },
            )
            Text(
                text = when {
                    state.isPreparing -> "Menyiapkan lagu…"
                    state.hasError -> "Gagal memutar · ketuk untuk detail"
                    else -> state.artists
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = Color.White.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (state.isPreparing || state.isBuffering) {
            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp,
                )
            }
        } else {
            MiniPlayerIconButton(
                icon = if (state.isPlaying) DiqotIcons.PauseFilled else DiqotIcons.PlayFilled,
                contentDescription = if (state.isPlaying) "Jeda" else "Putar",
                onClick = onTogglePlayPause,
            )
        }
        MiniPlayerIconButton(
            icon = DiqotIcons.SkipForwardFilled,
            contentDescription = "Berikutnya",
            onClick = onNext,
        )
    }
}

@Composable
private fun MiniPlayerIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(24.dp),
        )
    }
}
