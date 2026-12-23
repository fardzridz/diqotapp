package id.far.diqot.feature.music

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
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
    moduleState: MusicModuleState?,
    installProgress: MusicModuleInstallProgress?,
    installError: String?,
    userState: MusicUserState,
    playerState: MusicPlayerState,
    downloadTasks: Map<String, MusicDownloadTask>,
    actions: MusicActions,
    onOpenNowPlaying: () -> Unit,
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
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { musicTabTransition(animationsEnabled) },
                    contentKey = { it },
                    modifier = Modifier.fillMaxSize(),
                    label = "musicTab",
                ) { tab ->
                    when (tab) {
                        MusicTab.Alhan -> MusicTabScreen(
                            userState = userState,
                            homeQueries = moduleState.pack.home.queries,
                            playerState = playerState,
                            actions = actions,
                        )

                        MusicTab.Download -> MusicDownloadsTab(
                            downloads = userState.downloads,
                            tasks = downloadTasks,
                            playerState = playerState,
                            actions = actions,
                        )

                        MusicTab.Pengaturan -> MusicSettingsTab(
                            settings = userState.settings,
                            moduleInfo = moduleState.info,
                            downloadsCount = userState.downloads.size,
                            downloadsTotalBytes = userState.downloads.sumOf { it.sizeBytes },
                            searchHistoryCount = userState.searchHistory.size,
                            hasMiniPlayer = playerState.current != null,
                            actions = actions,
                        )
                    }
                }
                if (playerState.current != null) {
                    MiniPlayer(
                        state = playerState,
                        onTogglePlayPause = actions.togglePlayPause,
                        onNext = actions.next,
                        onOpenNowPlaying = onOpenNowPlaying,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(
                                start = DiqotSpacing.ScreenMargin,
                                end = DiqotSpacing.ScreenMargin,
                                bottom = 84.dp,
                            ),
                    )
                }
            }
        }
    }
}
