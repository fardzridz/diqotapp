package id.far.diqot.platform.media

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import id.far.diqot.core.music.MusicDefaults
import id.far.diqot.core.music.MusicDownload
import id.far.diqot.core.music.MusicResolvedStream
import id.far.diqot.core.music.musicQueueRemove
import id.far.diqot.core.music.musicQueueReorder
import id.far.diqot.core.nativebridge.MusicAudioTier
import id.far.diqot.core.nativebridge.MusicQueueMove
import id.far.diqot.core.nativebridge.MusicRepeatMode
import id.far.diqot.core.nativebridge.MusicSong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Metadata lagu yang sedang diputar (dibaca dari MediaItem). */
data class MusicNowPlaying(
    val videoId: String,
    val title: String,
    val artists: List<String>,
    val durationSeconds: Int,
    val thumbnailUrl: String,
) {
    fun toSong(): MusicSong = MusicSong(
        videoId = videoId,
        title = title,
        artists = artists,
        durationSeconds = durationSeconds,
        thumbnailUrl = thumbnailUrl,
    )
}

/** State pemutar yang diamati UI (mini player, halaman Sedang Diputar). */
data class MusicPlayerState(
    val connected: Boolean = false,
    val preparing: Boolean = false,
    val current: MusicNowPlaying? = null,
    val queueIds: List<String> = emptyList(),
    val queue: List<MusicNowPlaying> = emptyList(),
    val playedQueueIds: List<String> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val repeatMode: MusicRepeatMode = MusicRepeatMode.Off,
    val shuffleEnabled: Boolean = false,
    val sleepTimerRemainingMs: Long? = null,
    val sleepTimerSelectedMinutes: Int? = null,
    val sleepTimerStopAfterCurrent: Boolean = false,
    val errorMessage: String? = null,
)

/** Resolver stream audio untuk satu videoId (diiisi lapisan app dari klien Innertube). */
fun interface MusicStreamResolver {
    suspend fun resolveStream(videoId: String, tier: MusicAudioTier): Result<MusicResolvedStream>
}

/**
 * Pengendali pemutaran Modul Musik di atas Media3 `MediaController` → [MusicPlaybackService].
 *
 * Alur: daftar lagu di-resolve stream-nya secara paralel (format audio sesuai tier), lagu yang
 * sudah diunduh memakai berkas lokal, lalu playlist dimasukkan ke ExoPlayer lewat sesi media.
 * Queue, acak, ulang, notifikasi, dan pemutaran latar ditangani Media3; kelas ini memetakan
 * state pemutar ke [MusicPlayerState] dan menyediakan aksi sederhana untuk UI.
 */
class MusicPlayerController(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(MusicPlayerState())
    val state: StateFlow<MusicPlayerState> = _state.asStateFlow()

    /** Diisi lapisan app (klien Innertube dari paket modul). */
    var resolver: MusicStreamResolver? = null

    /** Kualitas audio yang dipakai saat resolve stream. */
    var qualityProvider: () -> MusicAudioTier = { MusicDefaults.DEFAULT_QUALITY }

    /** Berkas lokal lagu yang sudah diunduh (null bila belum ada). */
    var localFileProvider: (String) -> File? = { null }

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var syncJob: Job? = null
    private var playJob: Job? = null
    private var lastPlayRequest: PlayRequest? = null
    private var queueSongs: List<MusicSong> = emptyList()
    private var queueItems: List<MediaItem> = emptyList()
    private val playedQueueIds = linkedSetOf<String>()
    private var lastObservedVideoId: String? = null
    private var sleepTimerJob: Job? = null
    private var sleepEndsAtMs: Long? = null
    private var sleepStopAfterCurrent = false

    private data class PlayRequest(
        val songs: List<MusicSong>,
        val startIndex: Int,
        val startPositionMs: Long,
        val localOnly: Boolean,
    )

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromController()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (sleepStopAfterCurrent && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                sleepStopAfterCurrent = false
                controller?.pause()
                MusicSleepNotifier.cancel(appContext)
                _state.update { it.copy(sleepTimerStopAfterCurrent = false) }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (sleepStopAfterCurrent && playbackState == Player.STATE_ENDED) {
                sleepStopAfterCurrent = false
                MusicSleepNotifier.cancel(appContext)
                _state.update { it.copy(sleepTimerStopAfterCurrent = false) }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val message = when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                -> "Tidak ada koneksi internet saat memutar lagu."

                PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
                PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE,
                -> "Stream lagu kedaluwarsa atau ditolak server. Coba lagi."

                else -> "Gagal memutar lagu. Coba lagi."
            }
            _state.update {
                it.copy(
                    errorMessage = message,
                    isBuffering = false,
                    preparing = false,
                    isPlaying = false,
                )
            }
        }
    }

    /** Hubungkan ke layanan pemutar; aman dipanggil berulang. */
    fun connect() {
        MusicSleepNotifier.onCancel = { cancelSleepTimer() }
        if (controller != null || controllerFuture != null) return
        val token = SessionToken(appContext, ComponentName(appContext, MusicPlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                val built = runCatching { future.get() }.getOrNull()
                if (built == null) {
                    controllerFuture = null
                    _state.update {
                        it.copy(connected = false, errorMessage = "Pemutar musik belum siap. Coba lagi.")
                    }
                    return@addListener
                }
                controller = built
                built.addListener(playerListener)
                _state.update { it.copy(connected = true) }
                syncFromController()
                startSyncLoop()
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    fun release() {
        syncJob?.cancel()
        syncJob = null
        playJob?.cancel()
        playJob = null
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        controller?.removeListener(playerListener)
        controller = null
        controllerFuture?.let { future -> runCatching { MediaController.releaseFuture(future) } }
        controllerFuture = null
        MusicSleepNotifier.onCancel = null
        _state.update { it.copy(connected = false, isPlaying = false) }
    }

    /** Putar daftar lagu mulai dari [startIndex] (stream di-resolve paralel; unduhan memakai file lokal). */
    fun playSongs(songs: List<MusicSong>, startIndex: Int, startPositionMs: Long = 0L) {
        playInternal(PlayRequest(songs, startIndex.coerceIn(0, (songs.size - 1).coerceAtLeast(0)), startPositionMs, localOnly = false))
    }

    /** Putar antrean dari tab Download (hanya berkas lokal, tanpa jaringan). */
    fun playDownloads(downloads: List<MusicDownload>, startIndex: Int) {
        if (downloads.isEmpty()) return
        playInternal(
            PlayRequest(
                songs = downloads.map { it.toSong() },
                startIndex = startIndex.coerceIn(0, downloads.lastIndex),
                startPositionMs = 0L,
                localOnly = true,
            ),
        )
    }

    /** Ulangi permintaan putar terakhir (mis. setelah error stream). */
    fun retry() {
        val request = lastPlayRequest ?: return
        val current = _state.value
        val index = current.currentIndex.takeIf { it >= 0 } ?: request.startIndex
        playInternal(request.copy(startIndex = index, startPositionMs = current.positionMs))
    }

    fun togglePlayPause() {
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                player.prepare()
            }
            player.play()
        }
    }

    fun next() {
        val player = controller ?: return
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
            player.play()
        }
    }

    fun previous() {
        val player = controller ?: return
        if (player.currentPosition > 3_000L) {
            player.seekTo(0L)
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
            player.play()
        } else {
            player.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun toggleShuffle() {
        val player = controller ?: return
        player.shuffleModeEnabled = !player.shuffleModeEnabled
    }

    fun cycleRepeat() {
        val player = controller ?: return
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    /** Lompat ke lagu tertentu di antrean (indeks timeline saat ini). */
    fun seekToQueueIndex(index: Int) {
        val player = controller ?: return
        if (index !in queueSongs.indices) return
        player.seekTo(index, 0L)
        player.play()
    }

    /** Pindahkan lagu terpilih ke setelah lagu aktif atau ke akhir antrean (logika Rust). */
    fun reorderQueue(selectedIds: Collection<String>, mode: MusicQueueMove) {
        if (selectedIds.isEmpty() || queueSongs.isEmpty()) return
        val ids = queueSongs.map { it.videoId }
        val nextIds = musicQueueReorder(ids, _state.value.current?.videoId, selectedIds, mode)
        applyQueueOrder(nextIds)
    }

    /** Keluarkan lagu terpilih dari antrean (logika Rust). */
    fun removeQueueItems(selectedIds: Collection<String>) {
        if (selectedIds.isEmpty() || queueSongs.isEmpty()) return
        val ids = queueSongs.map { it.videoId }
        val nextIds = musicQueueRemove(ids, selectedIds)
        if (nextIds.isEmpty()) {
            stop()
            return
        }
        applyQueueOrder(nextIds)
    }

    /** Timer tidur: hentikan pemutaran setelah [minutes] menit. */
    fun setSleepTimer(minutes: Int) {
        val safeMinutes = minutes.coerceIn(1, 24 * 60)
        cancelSleepTimer()
        val durationMs = safeMinutes * 60_000L
        val endsAt = System.currentTimeMillis() + durationMs
        sleepEndsAtMs = endsAt
        sleepStopAfterCurrent = false
        MusicSleepNotifier.show(
            appContext,
            "Berhenti pukul ${formatSleepEndTime(endsAt)}",
        )
        _state.update {
            it.copy(
                sleepTimerRemainingMs = durationMs,
                sleepTimerSelectedMinutes = safeMinutes,
                sleepTimerStopAfterCurrent = false,
            )
        }
        sleepTimerJob = scope.launch {
            while (isActive) {
                val remaining = (endsAt - System.currentTimeMillis()).coerceAtLeast(0L)
                _state.update { it.copy(sleepTimerRemainingMs = remaining) }
                if (remaining <= 0L) {
                    controller?.pause()
                    MusicSleepNotifier.cancel(appContext)
                    sleepTimerJob = null
                    sleepEndsAtMs = null
                    _state.update {
                        it.copy(
                            sleepTimerRemainingMs = null,
                            sleepTimerSelectedMinutes = null,
                            sleepTimerStopAfterCurrent = false,
                        )
                    }
                    break
                }
                delay(minOf(remaining, 500L))
            }
        }
    }

    /** Timer tidur: berhenti setelah lagu yang sedang diputar selesai. */
    fun setSleepAfterCurrent() {
        cancelSleepTimer()
        sleepStopAfterCurrent = true
        MusicSleepNotifier.show(appContext, "Berhenti setelah lagu ini selesai")
        _state.update {
            it.copy(
                sleepTimerRemainingMs = null,
                sleepTimerSelectedMinutes = 0,
                sleepTimerStopAfterCurrent = true,
            )
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepEndsAtMs = null
        sleepStopAfterCurrent = false
        MusicSleepNotifier.cancel(appContext)
        _state.update {
            it.copy(
                sleepTimerRemainingMs = null,
                sleepTimerSelectedMinutes = null,
                sleepTimerStopAfterCurrent = false,
            )
        }
    }

    private fun formatSleepEndTime(endsAtMs: Long): String {
        val formatter = DateTimeFormatter.ofPattern("HH:mm")
        return Instant.ofEpochMilli(endsAtMs).atZone(ZoneId.systemDefault()).format(formatter)
    }

    fun stop() {
        cancelSleepTimer()
        controller?.let { player ->
            player.stop()
            player.clearMediaItems()
        }
        queueSongs = emptyList()
        queueItems = emptyList()
        playedQueueIds.clear()
        lastObservedVideoId = null
        lastPlayRequest = null
        _state.update {
            it.copy(
                current = null,
                queueIds = emptyList(),
                queue = emptyList(),
                playedQueueIds = emptyList(),
                currentIndex = -1,
                isPlaying = false,
                isBuffering = false,
                preparing = false,
                positionMs = 0L,
                durationMs = 0L,
                errorMessage = null,
            )
        }
    }

    private fun applyQueueOrder(newIds: List<String>) {
        val byIdSongs = queueSongs.associateBy { it.videoId }
        val byIdItems = queueItems.associateBy { it.mediaId }
        val newSongs = newIds.mapNotNull { byIdSongs[it] }
        val newItems = newIds.mapNotNull { byIdItems[it] }
        if (newItems.isEmpty()) {
            stop()
            return
        }
        val player = controller ?: return
        val currentId = _state.value.current?.videoId
        val currentIndex = newIds.indexOf(currentId)
        val oldIndex = _state.value.currentIndex.coerceAtLeast(0)
        val newIndex = if (currentIndex >= 0) currentIndex else oldIndex.coerceIn(0, newIds.lastIndex)
        val position = if (currentIndex >= 0) player.currentPosition.coerceAtLeast(0L) else 0L
        val wasPlaying = player.isPlaying
        queueSongs = newSongs
        queueItems = newItems
        player.setMediaItems(newItems, newIndex, position)
        player.prepare()
        if (wasPlaying) player.play()
        _state.update {
            it.copy(
                queueIds = newIds,
                queue = newSongs.map { song -> song.toNowPlaying() },
                currentIndex = newIndex,
                positionMs = position,
            )
        }
        syncFromController()
    }

    private fun playInternal(request: PlayRequest) {
        if (request.songs.isEmpty()) return
        lastPlayRequest = request
        playJob?.cancel()
        playedQueueIds.clear()
        lastObservedVideoId = null
        playJob = scope.launch {
            _state.update { it.copy(preparing = true, errorMessage = null) }
            val tier = qualityProvider()
            val resolved = request.songs
                .map { song -> async { song to resolveMediaItem(song, tier, request.localOnly) } }
                .awaitAll()
            val valid = resolved.mapNotNull { (song, item) -> if (item == null) null else song to item }
            if (valid.isEmpty()) {
                _state.update {
                    it.copy(
                        preparing = false,
                        errorMessage = if (request.localOnly) {
                            "File unduhan tidak ditemukan."
                        } else {
                            "Lagu tidak dapat diputar. Periksa koneksi internet."
                        },
                    )
                }
                return@launch
            }
            val targetVideoId = request.songs[request.startIndex].videoId
            val startPlaylistIndex = valid.indexOfFirst { it.first.videoId == targetVideoId }
            if (startPlaylistIndex < 0) {
                _state.update {
                    it.copy(preparing = false, errorMessage = "Stream lagu ini tidak tersedia. Coba lagu lain.")
                }
                return@launch
            }
            val player = awaitController()
            if (player == null) {
                _state.update {
                    it.copy(preparing = false, errorMessage = "Pemutar musik belum siap. Coba lagi.")
                }
                return@launch
            }
            queueSongs = valid.map { it.first }
            queueItems = valid.map { it.second }
            player.setMediaItems(queueItems, startPlaylistIndex, request.startPositionMs.coerceAtLeast(0L))
            player.prepare()
            player.play()
            _state.update {
                it.copy(
                    preparing = false,
                    queueIds = queueSongs.map { song -> song.videoId },
                    queue = queueSongs.map { song -> song.toNowPlaying() },
                    playedQueueIds = emptyList(),
                    errorMessage = null,
                )
            }
            syncFromController()
        }
    }

    private suspend fun resolveMediaItem(song: MusicSong, tier: MusicAudioTier, localOnly: Boolean): MediaItem? {
        val localFile = localFileProvider(song.videoId)
        if (localFile != null && localFile.exists() && localFile.length() > 0L) {
            return song.toMediaItem(Uri.fromFile(localFile).toString(), local = true)
        }
        if (localOnly) return null
        val stream = withContext(Dispatchers.IO) { resolver?.resolveStream(song.videoId, tier)?.getOrNull() }
            ?: return null
        return song.toMediaItem(stream.format.url, local = false)
    }

    private suspend fun awaitController(): MediaController? {
        controller?.let { return it }
        connect()
        repeat(80) {
            controller?.let { return it }
            delay(50L)
        }
        return controller
    }

    private fun startSyncLoop() {
        syncJob?.cancel()
        syncJob = scope.launch {
            while (isActive) {
                syncPosition()
                delay(500L)
            }
        }
    }

    private fun syncPosition() {
        val player = controller ?: return
        val position = player.currentPosition.coerceAtLeast(0L)
        val duration = effectiveDurationMs(player)
        if (position != _state.value.positionMs || duration != _state.value.durationMs) {
            _state.update { it.copy(positionMs = position, durationMs = duration) }
        }
    }

    private fun syncFromController() {
        val player = controller ?: return
        val item = if (player.mediaItemCount > 0 && player.currentMediaItemIndex in 0 until player.mediaItemCount) {
            player.currentMediaItem
        } else {
            null
        }
        val nowPlaying = item?.toNowPlaying()
        if (nowPlaying != null && nowPlaying.videoId != lastObservedVideoId) {
            lastObservedVideoId = nowPlaying.videoId
            playedQueueIds += nowPlaying.videoId
        }
        _state.update { current ->
            current.copy(
                connected = true,
                current = nowPlaying,
                queueIds = queueSongs.map { song -> song.videoId },
                queue = queueSongs.map { song -> song.toNowPlaying() },
                playedQueueIds = playedQueueIds.toList(),
                currentIndex = if (player.mediaItemCount > 0) player.currentMediaItemIndex else -1,
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = effectiveDurationMs(player, nowPlaying),
                repeatMode = player.repeatMode.toRepeatMode(),
                shuffleEnabled = player.shuffleModeEnabled,
            )
        }
    }

    private fun MusicSong.toNowPlaying(): MusicNowPlaying = MusicNowPlaying(
        videoId = videoId,
        title = title,
        artists = artists,
        durationSeconds = durationSeconds,
        thumbnailUrl = thumbnailUrl,
    )

    private fun effectiveDurationMs(player: Player, nowPlaying: MusicNowPlaying? = _state.value.current): Long {
        val playerDuration = player.duration
        if (playerDuration != C.TIME_UNSET && playerDuration > 0L) return playerDuration
        return (nowPlaying?.durationSeconds ?: 0) * 1000L
    }

    private fun MusicSong.toMediaItem(uri: String, local: Boolean): MediaItem {
        val extras = Bundle().apply {
            putStringArrayList(EXTRA_ARTISTS, ArrayList(artists))
            putInt(EXTRA_DURATION, durationSeconds)
            putBoolean(EXTRA_LOCAL, local)
        }
        return MediaItem.Builder()
            .setMediaId(videoId)
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artists.joinToString(", "))
                    .setArtworkUri(thumbnailUrl.takeIf { it.isNotBlank() }?.let(Uri::parse))
                    .setExtras(extras)
                    .build(),
            )
            .build()
    }

    private fun MediaItem.toNowPlaying(): MusicNowPlaying? {
        val metadata = mediaMetadata
        val title = metadata.title?.toString().orEmpty()
        if (mediaId.isBlank() && title.isBlank()) return null
        val extras = metadata.extras
        val artists = extras?.getStringArrayList(EXTRA_ARTISTS).orEmpty().ifEmpty {
            listOfNotNull(metadata.artist?.toString()?.takeIf { it.isNotBlank() })
        }
        return MusicNowPlaying(
            videoId = mediaId,
            title = title.ifBlank { mediaId },
            artists = artists,
            durationSeconds = extras?.getInt(EXTRA_DURATION, 0) ?: 0,
            thumbnailUrl = metadata.artworkUri?.toString().orEmpty(),
        )
    }

    private fun Int.toRepeatMode(): MusicRepeatMode = when (this) {
        Player.REPEAT_MODE_ALL -> MusicRepeatMode.All
        Player.REPEAT_MODE_ONE -> MusicRepeatMode.One
        else -> MusicRepeatMode.Off
    }

    private companion object {
        const val EXTRA_ARTISTS = "diqot.music.artists"
        const val EXTRA_DURATION = "diqot.music.duration"
        const val EXTRA_LOCAL = "diqot.music.local"
    }
}
