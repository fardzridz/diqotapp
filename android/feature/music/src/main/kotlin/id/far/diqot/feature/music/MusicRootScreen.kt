package id.far.diqot.feature.music

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import id.far.diqot.core.nativebridge.MusicSong
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.LocalDiqotEffects
import id.far.diqot.core.music.MusicModuleInstallProgress
import id.far.diqot.core.music.MusicModuleState
import id.far.diqot.core.music.MusicUserState
import id.far.diqot.platform.media.MusicPlayerState

/**
 * Root layer Modul Alhan (ditampilkan di atas bottom bar morph, bukan overlay):
 * - saat modul belum terpasang: [MusicGateScreen];
 * - setelah terpasang: konten tab `Alhan · Download · Pengaturan` + mini player persisten.
 */
@Composable
fun MusicRootScreen(
    selectedTab: MusicTab,
    onOpenDownloads: () -> Unit,
    moduleState: MusicModuleState?,
    installProgress: MusicModuleInstallProgress?,
    installError: String?,
    userState: MusicUserState,
    playerState: MusicPlayerState,
    downloadTasks: Map<String, MusicDownloadTask>,
    homeState: MusicHomeState,
    actions: MusicActions,
    videoDownloader: VideoDownloaderController,
    onOpenNowPlaying: () -> Unit,
    isBarCollapsed: Boolean,
    onBarCollapsedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val animationsEnabled = LocalDiqotEffects.current.tab
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        when (moduleState) {
            null -> Unit
            MusicModuleState.NotInstalled -> MusicGateScreen(
                installProgress = installProgress,
                installError = installError,
                onInstallModule = actions.installModule,
            )

            is MusicModuleState.Installed -> {
                var menuSong by remember { mutableStateOf<MusicSong?>(null) }
                var playlistSong by remember { mutableStateOf<MusicSong?>(null) }
                val context = LocalContext.current
                var order by remember { mutableStateOf(LibraryOrder.Latest) }
                var groups by remember { mutableStateOf(List(MediaCategory.entries.size) { MediaGroup() }) }
                var refresh by remember { mutableStateOf(0) }
                var libraryError by remember { mutableStateOf(false) }
                SideEffect { videoDownloader.preferences = userState.settings }
                LifecycleResumeEffect(Unit) {
                    refresh++
                    onPauseOrDispose { }
                }
                val busy by remember(videoDownloader) {
                    androidx.compose.runtime.derivedStateOf { videoDownloader.downloadState is DownloaderDownloadState.Running }
                }
                var media by remember { mutableStateOf(emptyList<DownloadItem>()) }
                LaunchedEffect(selectedTab, refresh, userState.downloads, busy) {
                    if (selectedTab == MusicTab.Alhan) return@LaunchedEffect
                    val files = withContext(Dispatchers.IO) { runCatching { context.readPublicDownloads() } }
                    libraryError = files.isFailure
                    media = files.getOrDefault(emptyList())
                }
                LaunchedEffect(media, order, userState.downloads) {
                    groups = withContext(Dispatchers.Default) { groupDownloads(userState.downloads, media, order) }
                }
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { musicTabTransition(animationsEnabled) },
                    contentKey = { it },
                    modifier = Modifier.fillMaxSize(),
                    label = "musicTab",
                ) { tab ->
                    when (tab) {
                        MusicTab.Alhan -> MusicTabScreen(
                            onOpenNowPlaying = onOpenNowPlaying,
                            onMore = { menuSong = it },
                            userState = userState,
                            onOpenDownloads = onOpenDownloads,
                            homeQueries = moduleState.pack.home.queries,
                            homeState = homeState,
                            playerState = playerState,
                            actions = actions,
                            isBarCollapsed = isBarCollapsed,
                            onBarCollapsedChange = onBarCollapsedChange,
                        )

                        MusicTab.Download -> MusicDownloadsTab(
                            onMore = { menuSong = it },
                            groups = groups,
                            libraryError = libraryError,
                            onRefresh = { refresh++ },
                            order = order,
                            onOrder = { order = it },
                            ask = userState.settings.askBeforeOpening,
                            tasks = downloadTasks,
                            playerState = playerState,
                            actions = actions,
                            videoDownloader = videoDownloader,
                            isBarCollapsed = isBarCollapsed,
                            onBarCollapsedChange = onBarCollapsedChange,
                        )

                        MusicTab.Pengaturan -> MusicSettingsTab(
                            settings = userState.settings,
                            moduleInfo = moduleState.info,
                            groups = groups,
                            libraryError = libraryError,
                            controller = videoDownloader,
                            searchHistoryCount = userState.searchHistory.size,
                            hasMiniPlayer = playerState.current != null,
                            isBarCollapsed = isBarCollapsed,
                            onBarCollapsedChange = onBarCollapsedChange,
                            actions = actions,
                        )
                    }
                }
                menuSong?.let { song ->
                    MusicSongMenu(
                        song = song,
                        user = userState,
                        player = playerState,
                        actions = actions,
                        offline = selectedTab == MusicTab.Download,
                        downloading = downloadTasks[song.videoId]?.active == true,
                        onPlaylist = { playlistSong = song },
                        onDismiss = { menuSong = null },
                    )
                }
                playlistSong?.let { song ->
                    AddToPlaylistSheet(
                        song = song,
                        playlists = userState.playlists,
                        onAdd = actions.addSongToPlaylist,
                        onCreate = actions.createPlaylist,
                        onDismiss = { playlistSong = null },
                    )
                }
            }
        }
    }
}
