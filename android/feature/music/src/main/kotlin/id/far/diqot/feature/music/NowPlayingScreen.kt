package id.far.diqot.feature.music

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.catalog.utils.InteractiveHighlight
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotAnimatedIcon
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotEmptyState
import id.far.diqot.core.designsystem.components.DiqotGlassCircleButton
import id.far.diqot.core.designsystem.components.DiqotGlassRecipe
import id.far.diqot.core.designsystem.components.DiqotGlassSurface
import id.far.diqot.core.designsystem.components.DiqotPlainIconButton
import id.far.diqot.core.designsystem.components.DiqotSlider
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.designsystem.components.rememberHapticTick
import id.far.diqot.core.music.MusicDownload
import id.far.diqot.core.music.formatMusicDuration
import id.far.diqot.core.nativebridge.MusicRepeatMode
import id.far.diqot.platform.media.MusicPlayerState
import kotlin.math.roundToInt

/**
 * Overlay layar penuh "Sedang Diputar": cover besar, judul/artis, favorit, slider seek,
 * kontrol prev/play/next + acak + ulang, tombol unduh/hapus unduhan, dan pesan error.
 */
@Composable
fun NowPlayingScreen(
    state: MusicPlayerState,
    isFavorite: Boolean,
    downloaded: MusicDownload?,
    downloadTask: MusicDownloadTask?,
    actions: MusicActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val current = state.current
    BackHandler(onBack = onBack)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        if (current == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = DiqotSpacing.Xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                DiqotEmptyState(
                    icon = DiqotIcons.Music,
                    title = "Belum ada lagu yang diputar",
                    description = "Pilih lagu dari tab Alhan untuk mulai mendengarkan.",
                )
                DiqotTonalButton(text = "Kembali", onClick = onBack)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = DiqotSpacing.ScreenMargin, vertical = DiqotSpacing.Sm),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DiqotGlassCircleButton(
                        icon = DiqotIcons.ArrowLeft,
                        contentDescription = "Kembali",
                        onClick = onBack,
                    )
                    Text(
                        text = "Sedang Diputar",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.size(DiqotSpacing.TouchTargetMin))
                }
                Spacer(Modifier.height(DiqotSpacing.Xl))
                MusicArtwork(
                    url = current.thumbnailUrl,
                    contentDescription = current.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = DiqotSpacing.Sm)
                        .aspectRatio(1f),
                    shape = DiqotShapes.Xl,
                    iconSize = 64.dp,
                )
                Spacer(Modifier.height(DiqotSpacing.Xl))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = current.artists.joinToString(", ").ifBlank { "Tanpa artis" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    DiqotPlainIconButton(
                        icon = if (isFavorite) DiqotIcons.HeartFilled else DiqotIcons.HeartOutline,
                        contentDescription = if (isFavorite) "Hapus dari favorit" else "Tambah ke favorit",
                        tint = if (isFavorite) colors.primary else colors.textSecondary,
                        onClick = { actions.toggleFavorite(current.toSong()) },
                    )
                }
                Spacer(Modifier.height(DiqotSpacing.Sm))
                var dragMs by remember(current.videoId) { mutableStateOf<Float?>(null) }
                val durationMs = maxOf(
                    state.durationMs,
                    current.durationSeconds * 1000L,
                    1L,
                )
                val sliderValue = (dragMs ?: state.positionMs.toFloat()).coerceIn(0f, durationMs.toFloat())
                DiqotSlider(
                    value = sliderValue,
                    onValueChange = { dragMs = it },
                    valueRange = 0f..durationMs.toFloat(),
                    onValueChangeFinished = {
                        dragMs?.let { actions.seekTo(it.toLong()) }
                        dragMs = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatMusicDuration((sliderValue / 1000L).toInt()),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Text(
                        text = formatMusicDuration((durationMs / 1000L).toInt()),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                val errorMessage = state.errorMessage
                if (errorMessage != null) {
                    Spacer(Modifier.height(DiqotSpacing.Md))
                    DiqotCard(
                        contentPadding = PaddingValues(DiqotSpacing.CardPadding),
                        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                        )
                        DiqotTonalButton(
                            text = "Coba lagi",
                            icon = DiqotIcons.Refresh,
                            onClick = actions.retryPlayback,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Spacer(Modifier.height(DiqotSpacing.Md))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DiqotPlainIconButton(
                        icon = DiqotIcons.Shuffle,
                        contentDescription = if (state.shuffleEnabled) "Matikan acak" else "Putar acak",
                        tint = if (state.shuffleEnabled) colors.primary else colors.textSecondary,
                        onClick = actions.toggleShuffle,
                    )
                    DiqotGlassCircleButton(
                        icon = DiqotIcons.SkipBack,
                        contentDescription = "Sebelumnya",
                        onClick = actions.previous,
                        size = 48.dp,
                        iconSize = 24.dp,
                    )
                    PlayPauseCircleButton(
                        isPlaying = state.isPlaying,
                        loading = state.preparing || state.isBuffering,
                        onClick = actions.togglePlayPause,
                    )
                    DiqotGlassCircleButton(
                        icon = DiqotIcons.SkipForward,
                        contentDescription = "Berikutnya",
                        onClick = actions.next,
                        size = 48.dp,
                        iconSize = 24.dp,
                    )
                    DiqotPlainIconButton(
                        icon = if (state.repeatMode == MusicRepeatMode.One) DiqotIcons.Repeat1 else DiqotIcons.Repeat,
                        contentDescription = when (state.repeatMode) {
                            MusicRepeatMode.Off -> "Ulang mati"
                            MusicRepeatMode.All -> "Ulang semua lagu"
                            MusicRepeatMode.One -> "Ulang satu lagu"
                        },
                        tint = if (state.repeatMode == MusicRepeatMode.Off) colors.textSecondary else colors.primary,
                        onClick = actions.cycleRepeat,
                    )
                }
                Spacer(Modifier.height(DiqotSpacing.Lg))
                DownloadSection(
                    current = current,
                    downloaded = downloaded,
                    downloadTask = downloadTask,
                    actions = actions,
                )
                Spacer(Modifier.height(DiqotSpacing.Lg))
                Text(
                    text = "Sumber lagu: YouTube Music (tidak resmi).",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(DiqotSpacing.Xl))
            }
        }
    }
}

@Composable
private fun DownloadSection(
    current: id.far.diqot.platform.media.MusicNowPlaying,
    downloaded: MusicDownload?,
    downloadTask: MusicDownloadTask?,
    actions: MusicActions,
) {
    val colors = DiqotTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
    ) {
        when {
            downloadTask != null && downloadTask.active -> {
                val fraction = downloadTask.fraction
                Text(
                    text = if (fraction != null) {
                        "Mengunduh… ${(fraction * 100f).roundToInt()}%"
                    } else {
                        "Mengunduh…"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                val barModifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(DiqotShapes.Pill)
                if (fraction != null) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = barModifier,
                        color = colors.primary,
                        trackColor = colors.surfaceInset,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = barModifier,
                        color = colors.primary,
                        trackColor = colors.surfaceInset,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                    )
                }
                DiqotTonalButton(
                    text = "Batal mengunduh",
                    onClick = { actions.cancelDownload(current.videoId) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            downloadTask != null && !downloadTask.error.isNullOrBlank() -> {
                Text(
                    text = downloadTask.error,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                )
                DiqotTonalButton(
                    text = "Coba unduh lagi",
                    icon = DiqotIcons.Download,
                    onClick = { actions.downloadSong(current.toSong()) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            downloaded != null -> {
                DiqotTonalButton(
                    text = "Terunduh · Hapus dari perangkat",
                    icon = DiqotIcons.Trash,
                    containerColor = colors.surfaceMuted,
                    contentColor = colors.error,
                    onClick = { actions.deleteDownload(downloaded) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            else -> {
                DiqotTonalButton(
                    text = "Unduh untuk offline",
                    icon = DiqotIcons.Download,
                    onClick = { actions.downloadSong(current.toSong()) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun PlayPauseCircleButton(
    isPlaying: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val haptic = rememberHapticTick()
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(scope) }
    var trigger by remember { mutableIntStateOf(0) }
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(DiqotShapes.Circle)
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = {
                    if (!loading) {
                        trigger++
                        haptic()
                        onClick()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        DiqotGlassSurface(
            modifier = Modifier.size(72.dp),
            shape = DiqotShapes.Circle,
            recipe = DiqotGlassRecipe.Control,
            interactiveHighlight = highlight,
            surfaceColor = colors.primary,
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    color = colors.onPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(26.dp),
                )
            } else {
                DiqotAnimatedIcon(
                    imageVector = if (isPlaying) DiqotIcons.Pause else DiqotIcons.Play,
                    contentDescription = if (isPlaying) "Jeda" else "Putar",
                    tint = colors.onPrimary,
                    modifier = Modifier.size(28.dp),
                    trigger = trigger,
                )
            }
        }
    }
}
