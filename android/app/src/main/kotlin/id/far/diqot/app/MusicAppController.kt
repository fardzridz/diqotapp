package id.far.diqot.app

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import id.far.diqot.core.music.MusicApiClient
import id.far.diqot.core.music.MusicDefaults
import id.far.diqot.core.music.MusicDownload
import id.far.diqot.core.music.MusicDownloader
import id.far.diqot.core.music.MusicLastPlayed
import id.far.diqot.core.music.MusicModuleInstallProgress
import id.far.diqot.core.music.MusicModuleInstaller
import id.far.diqot.core.music.MusicModuleState
import id.far.diqot.core.music.MusicPublicStore
import id.far.diqot.core.music.MusicRepository
import id.far.diqot.core.music.MusicUserState
import id.far.diqot.core.music.canStartMusicDownload
import id.far.diqot.core.music.musicDownloadFileName
import id.far.diqot.core.nativebridge.MusicSong
import id.far.diqot.feature.music.MusicActions
import id.far.diqot.feature.music.MusicDownloadTask
import id.far.diqot.feature.music.MusicHomeDefaults
import id.far.diqot.feature.music.MusicHomeState
import id.far.diqot.feature.music.MusicTab
import id.far.diqot.platform.media.MusicDownloadService
import id.far.diqot.platform.media.MusicPlayerController
import id.far.diqot.platform.media.MusicPlayerState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

/** Kumpulkan lagu Islami dari beberapa kueri beranda; pindah kueri bila hasil masih sedikit. */
private suspend fun loadIslamicSongs(
    api: MusicApiClient,
    queries: List<String>,
): Result<List<MusicSong>> {
    var lastError: Throwable? = null
    val collected = LinkedHashMap<String, MusicSong>()
    for (query in queries) {
        val result = api.searchIslamic(query)
        result.onSuccess { songs ->
            // Kartu beranda untuk lagu individual; kompilasi/mix panjang (>20 menit) dilewati.
            songs.forEach { song ->
                if (song.durationSeconds <= 1_200) {
                    collected.putIfAbsent(song.videoId, song)
                }
            }
        }.onFailure { error -> lastError = error }
        if (collected.size >= 12) break
    }
    return if (collected.isNotEmpty()) {
        Result.success(collected.values.toList())
    } else {
        Result.failure(lastError ?: IllegalStateException("Belum ada lagu islami."))
    }
}

/** State & aksi Modul Alhan yang dirakit sekali di [DiqotApp] agar file root tetap ringkas. */
internal class MusicAppController(
    val repository: MusicRepository,
    val userState: MusicUserState,
    val moduleState: MusicModuleState?,
    val installProgress: MusicModuleInstallProgress?,
    val installError: String?,
    val playerState: MusicPlayerState,
    val downloadTasks: Map<String, MusicDownloadTask>,
    val homeState: MusicHomeState,
    val actions: MusicActions,
)

/**
 * Merakit seluruh wiring Modul Alhan:
 * - repository, installer, downloader, pemutar Media3 (`MusicPlayerController`);
 * - resolver stream & kualitas/lokal file mengikuti paket modul + pengaturan pengguna;
 * - simpan sesi terakhir untuk "Lanjut putar";
 * - [MusicActions] lengkap (pasang/hapus modul, cari, putar, unduh/batal/hapus, pengaturan).
 */
@Composable
internal fun rememberMusicAppController(
    context: Context,
    scope: CoroutineScope,
    nav: AppNavigationState,
): MusicAppController {
    val repository = remember { MusicRepository(context) }
    val moduleInstaller = remember { MusicModuleInstaller() }
    val downloader = remember { MusicDownloader(File(context.filesDir, MusicDefaults.AUDIO_DIR)) }
    val publicStore = remember { MusicPublicStore(context) }
    val playerController = remember { MusicPlayerController(context, scope) }
    val userState by repository.userState.collectAsState(initial = MusicUserState())
    val moduleState by repository.moduleState.collectAsState(initial = null)
    val installProgressFlow = remember { MutableStateFlow<MusicModuleInstallProgress?>(null) }
    val installProgress by installProgressFlow.collectAsState()
    var installError by remember { mutableStateOf<String?>(null) }
    var installing by remember { mutableStateOf(false) }
    val playerState by playerController.state.collectAsState()
    val downloadTasksFlow = remember { MutableStateFlow<Map<String, MusicDownloadTask>>(emptyMap()) }
    val downloadTasks by downloadTasksFlow.collectAsState()
    val downloadJobs = remember { mutableMapOf<String, Job>() }
    val downloadNotifyClock = remember { longArrayOf(0L) }
    val apiClientHolder = remember { mutableStateOf<MusicApiClient?>(null) }
    val homeStateFlow = remember { MutableStateFlow(MusicHomeState()) }
    val homeState by homeStateFlow.collectAsState()
    val homeJob = remember { arrayOfNulls<Job>(1) }

    // Beranda khusus Islami: Populer & Rilis terbaru diambil dari pencarian bertema Islami
    // lalu disaring lagi oleh Rust. Kegagalan satu bagian tidak mengosongkan bagian lain.
    fun refreshHome(force: Boolean) {
        val api = apiClientHolder.value ?: return
        if (homeJob[0]?.isActive == true) return
        if (!force && homeStateFlow.value.loadedOnce) return
        homeStateFlow.update {
            it.copy(popularLoading = true, releaseLoading = true, popularError = null, releaseError = null)
        }
        homeJob[0] = scope.launch {
            val popularJob = launch {
                val result = loadIslamicSongs(api, MusicHomeDefaults.PopularQueries)
                homeStateFlow.update { state ->
                    result.fold(
                        onSuccess = { songs ->
                            state.copy(
                                popularSongs = songs,
                                popularLoading = false,
                                popularError = if (songs.isEmpty()) "Belum ada lagu islami." else null,
                            )
                        },
                        onFailure = { error ->
                            state.copy(
                                popularLoading = false,
                                popularError = error.message?.takeIf { it.isNotBlank() } ?: "Gagal memuat musik islami.",
                            )
                        },
                    )
                }
            }
            val releaseJob = launch {
                val result = loadIslamicSongs(api, MusicHomeDefaults.ReleaseQueries)
                homeStateFlow.update { state ->
                    result.fold(
                        onSuccess = { songs ->
                            state.copy(
                                releaseSongs = songs,
                                releaseLoading = false,
                                releaseError = if (songs.isEmpty()) "Belum ada rilisan islami terbaru." else null,
                            )
                        },
                        onFailure = { error ->
                            state.copy(
                                releaseLoading = false,
                                releaseError = error.message?.takeIf { it.isNotBlank() }
                                    ?: "Gagal memuat rilisan terbaru islami.",
                            )
                        },
                    )
                }
            }
            popularJob.join()
            releaseJob.join()
            homeStateFlow.update { it.copy(loadedOnce = true) }
        }
    }

    DisposableEffect(playerController) {
        playerController.connect()
        onDispose { playerController.release() }
    }

    DisposableEffect(Unit) {
        MusicDownloadService.cancelAllListener = {
            val jobs = downloadJobs.values.toList()
            downloadJobs.clear()
            jobs.forEach { it.cancel() }
            downloadTasksFlow.value = emptyMap()
            MusicDownloadService.stop(context)
        }
        onDispose {
            MusicDownloadService.cancelAllListener = null
        }
    }

    LaunchedEffect(moduleState) {
        val installed = moduleState as? MusicModuleState.Installed
        apiClientHolder.value = installed?.let { MusicApiClient(it.pack.youtubeMusic) }
        if (installed != null) {
            refreshHome(false)
        } else {
            homeJob[0]?.cancel()
            homeJob[0] = null
            homeStateFlow.value = MusicHomeState()
        }
    }

    // Simpan sesi terakhir untuk kartu "Lanjut putar": segera saat lagu/antrean/mode berubah,
    // saat dijeda atau posisi melompat, lalu berkala tiap 5 detik selama lagu berjalan.
    LaunchedEffect(playerController) {
        var lastKey: String? = null
        var lastPositionMs = -1L
        var lastSavedAtMs = 0L
        playerController.state.collect { snapshot ->
            val current = snapshot.current ?: return@collect
            if (snapshot.preparing) return@collect
            val key = listOf(
                current.videoId,
                snapshot.queueIds.joinToString(","),
                snapshot.shuffleEnabled,
                snapshot.repeatMode.name,
            ).joinToString("|")
            val now = System.currentTimeMillis()
            val stateChanged = key != lastKey
            val pausedPositionChanged = !snapshot.isPlaying && snapshot.positionMs != lastPositionMs
            val jumped = snapshot.isPlaying && abs(snapshot.positionMs - lastPositionMs) > 2_000L
            val periodic = snapshot.isPlaying && now - lastSavedAtMs >= 5_000L
            if (!stateChanged && !pausedPositionChanged && !jumped && !periodic) return@collect
            lastKey = key
            lastPositionMs = snapshot.positionMs
            lastSavedAtMs = now
            repository.saveLastPlayed(
                MusicLastPlayed(
                    videoId = current.videoId,
                    title = current.title,
                    artists = current.artists,
                    durationSeconds = current.durationSeconds,
                    thumbnailUrl = current.thumbnailUrl,
                    queueIds = snapshot.queueIds.ifEmpty { listOf(current.videoId) },
                    queue = snapshot.queue.map { it.toSong() },
                    positionMs = if (snapshot.ended) 0L else snapshot.positionMs,
                    shuffleEnabled = snapshot.shuffleEnabled,
                    repeatMode = snapshot.repeatMode,
                    updatedAtEpochMs = now,
                ),
            )
        }
    }

    // Satu permintaan per kejadian akhir. Perubahan sesi membatalkan pekerjaan lama.
    val radioClient = apiClientHolder.value
    LaunchedEffect(playerState.endRevision, userState.settings.autoplaySimilar, radioClient) {
        val api = radioClient ?: return@LaunchedEffect
        val snapshot = playerController.state.value
        val request = snapshot.endRevision ?: return@LaunchedEffect
        val current = snapshot.current ?: return@LaunchedEffect
        if (!playerController.autoplayAllowed(request, userState.settings.autoplaySimilar)) return@LaunchedEffect
        val songs = api.similarSongs(current.videoId, snapshot.queueIds, snapshot.playedQueueIds)
            .getOrNull() ?: return@LaunchedEffect
        if (isActive && apiClientHolder.value === api) {
            playerController.appendRecommendations(request, userState.settings.autoplaySimilar, songs)
        }
    }

    // Bila modul belum terpasang, mode Alhan hanya punya tab Alhan; kembalikan tab lain ke Alhan.
    LaunchedEffect(moduleState, nav.rootMode) {
        val mode = nav.rootMode
        if (mode is RootMode.Music &&
            mode.tab != MusicTab.Alhan &&
            moduleState == MusicModuleState.NotInstalled
        ) {
            nav.selectMusicTab(MusicTab.Alhan)
        }
    }

    fun updateDownloadTask(videoId: String, transform: (MusicDownloadTask?) -> MusicDownloadTask?) {
        downloadTasksFlow.update { current ->
            val next = transform(current[videoId])
            if (next == null) current - videoId else current + (videoId to next)
        }
    }

    fun syncDownloadNotification(force: Boolean = false) {
        val active = downloadTasksFlow.value.values.filter { it.active }
        if (active.isEmpty()) {
            MusicDownloadService.stop(context)
            return
        }
        val now = System.currentTimeMillis()
        if (!force && now - downloadNotifyClock[0] < 400L) return
        downloadNotifyClock[0] = now
        val primary = active.first()
        val total = if (active.all { it.totalBytes > 0L }) active.sumOf { it.totalBytes } else 0L
        MusicDownloadService.update(
            context = context,
            title = primary.song.title,
            bytesRead = active.sumOf { it.bytesRead },
            totalBytes = total,
            count = active.size,
        )
    }

    fun canDownloadNow(): Boolean {
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val capabilities = connectivity.getNetworkCapabilities(connectivity.activeNetwork) ?: return false
        val connected = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val onWifi = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        return canStartMusicDownload(userState.settings.wifiOnlyDownload, connected, onWifi)
    }

    fun startDownload(song: MusicSong) {
        val videoId = song.videoId
        if (downloadJobs.containsKey(videoId)) return
        if (userState.downloads.any { it.videoId == videoId }) return
        val api = apiClientHolder.value
        if (api == null) {
            updateDownloadTask(videoId) { MusicDownloadTask(song, error = "Modul Alhan belum terpasang.") }
            return
        }
        if (!canDownloadNow()) {
            val message = if (userState.settings.wifiOnlyDownload) {
                "Sambungkan ke Wi-Fi untuk mengunduh, atau matikan \"Hanya unduh lewat Wi-Fi\" di Pengaturan."
            } else {
                "Tidak ada koneksi internet."
            }
            updateDownloadTask(videoId) { MusicDownloadTask(song, error = message) }
            return
        }
        updateDownloadTask(videoId) { MusicDownloadTask(song) }
        syncDownloadNotification(force = true)
        val tier = userState.settings.quality
        val job = scope.launch {
            try {
                val stream = api.resolveStream(videoId, tier).getOrThrow()
                val format = stream.format
                val fileName = musicDownloadFileName(videoId, format.mimeType)
                val estimated = format.contentLength.takeIf { it > 0L } ?: 0L
                val base = MusicDownload(
                    videoId = videoId,
                    title = song.title,
                    artists = song.artists,
                    durationSeconds = song.durationSeconds,
                    thumbnailUrl = song.thumbnailUrl,
                    fileName = fileName,
                    mimeType = format.mimeType,
                    bitrate = format.bitrate,
                    sizeBytes = estimated,
                    downloadedAtEpochMs = System.currentTimeMillis(),
                )
                val file = downloader.download(base, format.url) { read, total ->
                    // Hanya perbarui tugas yang masih ada; jangan hidupkan lagi tugas yang dibatalkan.
                    updateDownloadTask(videoId) { existing ->
                        existing?.copy(
                            bytesRead = read,
                            totalBytes = if (total > 0L) total else estimated,
                        )
                    }
                    syncDownloadNotification(force = false)
                }.getOrThrow()
                val size = file.length().takeIf { it > 0L } ?: estimated
                val saved = base.copy(sizeBytes = size, downloadedAtEpochMs = System.currentTimeMillis())
                // Salin ke Music/Diqot (MediaStore) agar terlihat di file manager, bisa diputar
                // aplikasi musik lain, dan bisa dibagikan. Kegagalan publikasi tidak menggagalkan unduhan.
                val publicUri = withContext(Dispatchers.IO) { publicStore.publish(saved, file) }
                repository.saveDownload(saved.copy(publicUri = publicUri))
                updateDownloadTask(videoId) { null }
                syncDownloadNotification(force = true)
                MusicDownloadService.notifyCompleted(context, song.title)
            } catch (cancel: CancellationException) {
                updateDownloadTask(videoId) { null }
                syncDownloadNotification(force = true)
                throw cancel
            } catch (error: Throwable) {
                if (!isActive) {
                    updateDownloadTask(videoId) { null }
                    syncDownloadNotification(force = true)
                    throw CancellationException("Unduhan dibatalkan.")
                }
                updateDownloadTask(videoId) { existing ->
                    (existing ?: MusicDownloadTask(song)).copy(
                        error = error.message?.takeIf { it.isNotBlank() } ?: "Gagal mengunduh lagu.",
                    )
                }
                syncDownloadNotification(force = true)
            } finally {
                downloadJobs.remove(videoId)
            }
        }
        downloadJobs[videoId] = job
    }

    val actions = MusicActions(
        installModule = {
            if (!installing) {
                installing = true
                installError = null
                installProgressFlow.value = MusicModuleInstallProgress.FetchingManifest
                scope.launch {
                    val result = moduleInstaller.prepareInstall { progress ->
                        installProgressFlow.value = progress
                    }
                    installProgressFlow.value = null
                    result.fold(
                        onSuccess = { prepared ->
                            runCatching {
                                repository.installModule(prepared.rawPackJson, prepared.info)
                            }.onFailure { error ->
                                installError = error.message?.takeIf { it.isNotBlank() }
                                    ?: "Gagal menyimpan modul."
                            }
                        },
                        onFailure = { error ->
                            installError = error.message?.takeIf { it.isNotBlank() }
                                ?: "Gagal mengunduh modul. Coba lagi."
                        },
                    )
                    installing = false
                }
            }
        },
        search = { query, filter ->
            val api = apiClientHolder.value
            if (api == null) {
                Result.failure(IllegalStateException("Modul Alhan belum terpasang."))
            } else {
                api.search(query, filter)
            }
        },
        suggestSearch = { query ->
            apiClientHolder.value?.suggest(query) ?: Result.success(emptyList())
        },
        refreshHome = { force -> refreshHome(force) },
        loadCollection = { browseId ->
            apiClientHolder.value?.browseCollection(browseId)
                ?: Result.failure(IllegalStateException("Modul Alhan belum terpasang."))
        },
        recordSearch = { query -> scope.launch { repository.recordSearch(query) } },
        clearSearchHistory = { scope.launch { repository.clearSearchHistory() } },
        toggleFavorite = { song -> scope.launch { repository.toggleFavorite(song) } },
        playSongs = { songs, index -> playerController.playSongs(songs, index) },
        playSimilar = { song ->
            val api = apiClientHolder.value
            if (api != null) {
                val request = playerController.beginRadioRequest()
                scope.launch {
                    api.similarSongs(song.videoId).onSuccess { songs ->
                        if (isActive && apiClientHolder.value === api &&
                            playerController.isCurrentRequest(request) && songs.isNotEmpty()
                        ) {
                            playerController.playSongs(listOf(song) + songs, 0)
                        }
                    }
                }
            }
        },
        enqueue = playerController::enqueue,
        playDownloads = { downloads, index -> playerController.playDownloads(downloads, index) },
        resumeLastPlayed = {
            val last = userState.lastPlayed
            if (last != null) {
                val index = last.queue.indexOfFirst { it.videoId == last.videoId }
                if (last.queue.isNotEmpty() && index >= 0) {
                    playerController.restoreSession(
                        songs = last.queue,
                        startIndex = index,
                        startPositionMs = last.positionMs,
                        shuffleEnabled = last.shuffleEnabled,
                        repeatMode = last.repeatMode,
                    )
                } else {
                    playerController.playSongs(listOf(last.toSong()), 0, last.positionMs)
                }
            }
        },
        togglePlayPause = { playerController.togglePlayPause() },
        next = { playerController.next() },
        previous = { playerController.previous() },
        setVolume = { volume -> playerController.setVolume(volume) },
        stopPlayback = {
            playerController.stop()
            scope.launch { repository.clearLastPlayed() }
        },
        seekTo = { positionMs -> playerController.seekTo(positionMs) },
        toggleShuffle = { playerController.toggleShuffle() },
        cycleRepeat = { playerController.cycleRepeat() },
        retryPlayback = { playerController.retry() },
        seekToQueueIndex = { index -> playerController.seekToQueueIndex(index) },
        reorderQueue = { ids, mode -> playerController.reorderQueue(ids, mode) },
        removeFromQueue = { ids -> playerController.removeQueueItems(ids) },
        setSleepTimer = { minutes -> playerController.setSleepTimer(minutes) },
        setSleepAfterCurrent = { playerController.setSleepAfterCurrent() },
        cancelSleepTimer = { playerController.cancelSleepTimer() },
        downloadSong = { song -> startDownload(song) },
        cancelDownload = { videoId ->
            downloadJobs.remove(videoId)?.cancel()
            updateDownloadTask(videoId) { null }
            syncDownloadNotification(force = true)
        },
        deleteDownload = { download ->
            scope.launch {
                downloader.delete(download.fileName)
                withContext(Dispatchers.IO) { publicStore.delete(download.publicUri) }
                MusicDownloadService.cancelCompleted(context)
                repository.removeDownload(download.videoId)
            }
        },
        clearAllDownloads = {
            scope.launch {
                val downloads = userState.downloads
                downloads.forEach { download ->
                    downloader.delete(download.fileName)
                    withContext(Dispatchers.IO) { publicStore.delete(download.publicUri) }
                }
                MusicDownloadService.cancelCompleted(context)
                repository.clearDownloads()
            }
        },
        shareDownload = { download ->
            val file = downloader.audioFile(download.fileName)
            if (file.exists() && file.length() > 0L) {
                runCatching {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.musicfiles",
                        file,
                    )
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = download.mimeType.substringBefore(';').ifBlank { "audio/mp4" }
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, download.title)
                        putExtra(Intent.EXTRA_TITLE, download.title)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(send, "Bagikan lagu").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(chooser)
                }
            }
        },
        createPlaylist = { name, song ->
            scope.launch { repository.createPlaylist(name, song) }
        },
        addSongToPlaylist = { playlistId, song ->
            scope.launch { repository.addSongToPlaylist(playlistId, song) }
        },
        removeSongFromPlaylist = { playlistId, videoId ->
            scope.launch { repository.removeSongFromPlaylist(playlistId, videoId) }
        },
        deletePlaylist = { playlistId ->
            scope.launch { repository.deletePlaylist(playlistId) }
        },
        setQuality = { tier -> scope.launch { repository.setQuality(tier) } },
        setWifiOnlyDownload = { enabled -> scope.launch { repository.setWifiOnlyDownload(enabled) } },
        setSaveSearchHistory = { enabled -> scope.launch { repository.setSaveSearchHistory(enabled) } },
        setAutoplaySimilar = { enabled -> scope.launch { repository.setAutoplaySimilar(enabled) } },
        clearCoverCache = {
            val removed = runCatching {
                File(context.cacheDir, MusicDefaults.COVER_CACHE_DIR).deleteRecursively()
            }.getOrDefault(false)
            if (removed) "Cache cover dihapus." else "Cache cover sudah bersih."
        },
        checkModuleUpdate = {
            val installed = (moduleState as? MusicModuleState.Installed)?.info
            moduleInstaller.checkUpdate(installed?.version).fold(
                onSuccess = { manifest ->
                    if (manifest == null) {
                        Result.success("Modul sudah versi terbaru (${installed?.version ?: "—"}).")
                    } else {
                        moduleInstaller.prepareInstall().fold(
                            onSuccess = { prepared ->
                                repository.installModule(prepared.rawPackJson, prepared.info)
                                Result.success("Modul diperbarui ke versi ${prepared.info.version}.")
                            },
                            onFailure = { Result.failure(it) },
                        )
                    }
                },
                onFailure = { Result.failure(it) },
            )
        },
        removeModule = {
            scope.launch {
                playerController.stop()
                downloadJobs.values.forEach { it.cancel() }
                downloadJobs.clear()
                downloadTasksFlow.value = emptyMap()
                MusicDownloadService.stop(context)
                MusicDownloadService.cancelCompleted(context)
                val downloads = userState.downloads
                downloads.forEach { download ->
                    downloader.delete(download.fileName)
                    withContext(Dispatchers.IO) { publicStore.delete(download.publicUri) }
                }
                repository.clearDownloads()
                repository.uninstallModule()
                homeJob[0]?.cancel()
                homeJob[0] = null
                homeStateFlow.value = MusicHomeState()
                nav.selectMusicTab(MusicTab.Alhan)
            }
        },
    )

    return MusicAppController(
        repository = repository,
        userState = userState,
        moduleState = moduleState,
        installProgress = installProgress,
        installError = installError,
        playerState = playerState,
        downloadTasks = downloadTasks,
        homeState = homeState,
        actions = actions,
    )
}
