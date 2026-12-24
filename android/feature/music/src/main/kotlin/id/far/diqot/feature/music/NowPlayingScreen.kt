package id.far.diqot.feature.music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotEmptyState
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.music.MusicDownload
import id.far.diqot.core.music.MusicPlaylist
import id.far.diqot.platform.media.MusicPlayerState

/**
 * Wrapper publik halaman Sedang Diputar. Di aplikasi, overlay ini dirender lewat
 * [NowPlayingMorphHost] di level DiqotApp agar transisi morph interaktif Mini Player ↔
 * halaman penuh memakai satu nilai progress.
 */
@Composable
fun NowPlayingScreen(
    state: MusicPlayerState,
    isFavorite: Boolean,
    downloaded: MusicDownload?,
    downloadTask: MusicDownloadTask?,
    playlists: List<MusicPlaylist>,
    actions: MusicActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = state.current
    if (current == null) {
        val colors = DiqotTheme.colors
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.canvas)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = DiqotSpacing.Xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                DiqotEmptyState(
                    icon = id.far.diqot.core.designsystem.DiqotIcons.Music,
                    title = "Belum ada lagu yang diputar",
                    description = "Pilih lagu dari tab Alhan untuk mulai mendengarkan.",
                )
                DiqotTonalButton(text = "Kembali", onClick = onBack)
            }
        }
        return
    }
    NowPlayingMorphHost(
        progress = 1f,
        fromCollapsed = false,
        state = state,
        isFavorite = isFavorite,
        downloaded = downloaded,
        downloadTask = downloadTask,
        playlists = playlists,
        actions = actions,
        onBack = onBack,
        modifier = modifier,
    )
}
