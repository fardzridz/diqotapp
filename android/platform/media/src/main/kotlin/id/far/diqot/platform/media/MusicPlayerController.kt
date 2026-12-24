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
import id.far.diqot.core.music.MusicDownload
import id.far.diqot.core.music.musicQueueRemove
import id.far.diqot.core.music.musicQueueReorder
import id.far.diqot.core.nativebridge.MusicNativeBridge
import id.far.diqot.core.nativebridge.MusicQueueMove
import id.far.diqot.core.nativebridge.MusicRepeatMode
import id.far.diqot.core.nativebridge.MusicSong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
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
    val videoAvailable: Boolean = false,
    val videoMode: Boolean = false,
    val videoBuffering: Boolean = false,
    val videoRatio: Float = 16f / 9f,
    /** Antrean selesai tanpa lagu berikutnya (pemicu putar otomatis lagu serupa). */
    val ended: Boolean = false,
    val endRevision: Long? = null,
    /** Format sumber aktif, null selama belum diketahui. */
    val audioInfo: MusicAudioInfo? = null,
    val volume: Float = 1f,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val repeatMode: MusicRepeatMode = MusicRepeatMode.Off,
    val shuffleEnabled: Boolean = false,
    val sleepTimerRemainingMs: Long? = null,
    val sleepTimerSelectedMinutes: Int? = null,
    val sleepTimerStopAfterCurrent: Boolean = false,
    val errorMessage: String? = null,
)

/** Rust menentukan urutan. Media3 membuka audio sesuai kebutuhan di layanan pemutaran. */
class MusicPlayerController(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(MusicPlayerState())
    val state: StateFlow<MusicPlayerState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var syncJob: Job? = null
    private var playJob: Job? = null
    private val playedQueueIds = linkedSetOf<String>()
    private var lastObservedVideoId: String? = null
    private var sleepTimerJob: Job? = null
    private var sleepStopAfterCurrent = false

    // Semua operasi pemutar dan pemeriksaan respons berjalan pada main thread.
    private var revision = 0L
    private var endRevision: Long? = null
    private var stoppedByTimer = false

    fun beginRadioRequest(): Long = invalidateRadio()

    private fun invalidateRadio(): Long {
        endRevision = null
        return ++revision
    }

    fun isCurrentRequest(request: Long): Boolean = request == revision

    fun autoplayAllowed(request: Long, enabled: Boolean): Boolean {
        val player = controller ?: return false
        return MusicNativeBridge.autoplayAllowed(
            enabled = enabled,
            ended = player.playbackState == Player.STATE_ENDED,
            playWhenReady = player.playWhenReady,
            stoppedByTimer = stoppedByTimer || sleepStopAfterCurrent,
            repeat = player.repeatMode.toRepeatMode(),
            requestedRevision = request,
            activeRevision = revision,
        ).getOrDefault(false)
    }

    private fun pauseForSleep() {
        invalidateRadio()
        stoppedByTimer = true
        controller?.pause()
        cancelSleepTimer()
    }

    private data class PlayRequest(
        val songs: List<MusicSong>,
        val startIndex: Int,
        val startPositionMs: Long,
        val localOnly: Boolean,
        val startPlaying: Boolean = true,
        val shuffleEnabled: Boolean? = null,
        val repeatMode: MusicRepeatMode? = null,
    )

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromController()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            invalidateRadio()
            val finished = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
            if (sleepStopAfterCurrent && finished) pauseForSleep()
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            // Jeda dari headset atau layar kunci juga membatalkan permintaan yang masih berjalan.
            if (!playWhenReady) invalidateRadio()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) stoppedByTimer = false
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                if (sleepStopAfterCurrent) pauseForSleep()
                endRevision = ++revision
            } else {
                if (endRevision != null) invalidateRadio()
                stoppedByTimer = false
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val message = when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> "File unduhan tidak ditemukan."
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
        visuals.close()
        invalidateRadio()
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

    /** Kirim metadata seluruh daftar, mulai dari lagu yang dipilih. */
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

    /** Pulihkan sesi lengkap: antrean, lagu aktif, posisi, acak, dan mode ulang. */
    fun restoreSession(
        songs: List<MusicSong>,
        startIndex: Int,
        startPositionMs: Long,
        shuffleEnabled: Boolean,
        repeatMode: MusicRepeatMode,
    ) {
        if (songs.isEmpty()) return
        playInternal(
            PlayRequest(
                songs = songs,
                startIndex = startIndex.coerceIn(0, songs.lastIndex),
                startPositionMs = startPositionMs,
                localOnly = false,
                shuffleEnabled = shuffleEnabled,
                repeatMode = repeatMode,
            ),
        )
    }

    /** Atur volume pemutar (0..1). */
    fun setVolume(value: Float) {
        val safe = value.coerceIn(0f, 1f)
        _state.update { it.copy(volume = safe) }
        controller?.volume = safe
    }

    /** Buka ulang sumber item aktif, termasuk setelah antrean diedit. */
    fun retry() {
        invalidateRadio()
        val player = controller ?: return
        if (player.currentMediaItem == null) return
        _state.update { it.copy(errorMessage = null) }
        player.prepare()
        player.play()
    }

    private val visuals = ClipPlayback(appContext, scope, { controller }, _state)
    private var requestedVideo: String? = null
    private val watchedVideos = android.util.LruCache<String, Boolean>(64)

    fun bindVideo(view: android.view.TextureView?) = visuals.bind(view)
    fun setVideoMode(id: String, enabled: Boolean) = visuals.select(id, enabled)

    fun showClip(id: String, visible: Boolean) {
        if (!visible) {
            visuals.close(id)
            return
        }
        val track = _state.value.current?.takeIf { it.videoId == id } ?: return
        val direct = requestedVideo == id
        requestedVideo = null
        visuals.open(track.toSong(), watchedVideos.get(id) == true, direct)
    }

    /** Play the selected result without discarding other entries or duplicating a track. */
    fun playYoutube(song: MusicSong, video: Boolean) {
        requestedVideo = song.videoId.takeIf { video }
        if (video) watchedVideos.put(song.videoId, true)
        val player = controller
        if (player == null || player.mediaItemCount == 0) {
            playInternal(PlayRequest(listOf(song), 0, 0L, localOnly = false))
            return
        }
        invalidateRadio()
        playJob?.cancel()
        val ids = player.ids()
        val index = ids.indexOf(song.videoId)
        if (index == player.currentMediaItemIndex) {
            setVideoMode(song.videoId, video)
            if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
        } else if (index >= 0) {
            player.seekTo(index, 0L)
        } else {
            val insert = MusicNativeBridge.queueInsertIndex(
                ids, player.currentMediaItem?.mediaId, song.videoId, MusicQueueMove.Next,
            ).getOrNull() ?: return
            player.addMediaItem(insert, song.toMediaItem(false))
            player.seekTo(insert, 0L)
        }
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
        player.play()
        syncFromController()
    }

    fun togglePlayPause() {
        invalidateRadio()
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) player.seekTo(0L)
            if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                player.prepare()
            }
            player.play()
        }
    }

    fun next() {
        invalidateRadio()
        val player = controller ?: return
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
            player.play()
        }
    }

    fun previous() {
        invalidateRadio()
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
        invalidateRadio()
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
        invalidateRadio()
        val player = controller ?: return
        if (index !in 0 until player.mediaItemCount) return
        player.seekTo(index, 0L)
        player.play()
    }

    private fun Player.ids() = List(mediaItemCount) { getMediaItemAt(it).mediaId }

    /** Tambahkan dari luar atau pindahkan entri yang ada tanpa memulai ulang audio. */
    fun enqueue(song: MusicSong, mode: MusicQueueMove, localOnly: Boolean) {
        invalidateRadio()
        val player = controller
        if (player == null || player.mediaItemCount == 0) {
            playInternal(PlayRequest(listOf(song), 0, 0L, localOnly, startPlaying = mode != MusicQueueMove.End))
            return
        }
        val ids = player.ids()
        val index = MusicNativeBridge.queueInsertIndex(ids, player.currentMediaItem?.mediaId, song.videoId, mode)
            .getOrNull() ?: return
        val old = ids.indexOf(song.videoId)
        // Urutan manual harus juga menjadi urutan yang didengar.
        if (player.shuffleModeEnabled) player.shuffleModeEnabled = false
        if (old < 0) player.addMediaItem(index, song.toMediaItem(localOnly))
        else if (old != index) player.moveMediaItem(old, index)
        playedQueueIds.remove(song.videoId)
        syncFromController()
    }

    /** Hasil Rust sudah disaring untuk antrean saat permintaan dimulai. */
    fun appendRecommendations(request: Long, enabled: Boolean, songs: List<MusicSong>) {
        val player = controller ?: return
        if (songs.isEmpty() || !autoplayAllowed(request, enabled)) return
        invalidateRadio()
        val startIndex = player.mediaItemCount
        player.addMediaItems(songs.map { it.toMediaItem(localOnly = false) })
        player.seekTo(startIndex, 0L)
        player.play()
        syncFromController()
    }

    fun reorderQueue(selectedIds: Collection<String>, mode: MusicQueueMove) {
        invalidateRadio()
        val player = controller ?: return
        val ids = player.ids()
        val target = musicQueueReorder(ids, player.currentMediaItem?.mediaId, selectedIds, mode)
        if (target == ids) return
        if (player.shuffleModeEnabled) player.shuffleModeEnabled = false
        applyQueueOrder(player, ids, target)
    }

    fun removeQueueItems(selectedIds: Collection<String>) {
        invalidateRadio()
        val player = controller ?: return
        val ids = player.ids()
        val target = musicQueueRemove(ids, selectedIds)
        if (target.isEmpty()) return stop()
        applyQueueOrder(player, ids, target)
    }

    /** Timer tidur: hentikan pemutaran setelah [minutes] menit. */
    fun setSleepTimer(minutes: Int) {
        val safeMinutes = minutes.coerceIn(1, 24 * 60)
        cancelSleepTimer()
        val durationMs = safeMinutes * 60_000L
        val endsAt = System.currentTimeMillis() + durationMs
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
                    pauseForSleep()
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
        if (controller?.playbackState == Player.STATE_ENDED) {
            pauseForSleep()
            return
        }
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
        invalidateRadio()
        playJob?.cancel()
        cancelSleepTimer()
        controller?.let { player ->
            player.stop()
            player.clearMediaItems()
        }
        playedQueueIds.clear()
        lastObservedVideoId = null
        _state.update {
            it.copy(
                current = null,
                queueIds = emptyList(),
                queue = emptyList(),
                playedQueueIds = emptyList(),
                currentIndex = -1,
                isPlaying = false,
                isBuffering = false,
                ended = false,
                endRevision = null,
                audioInfo = null,
                preparing = false,
                positionMs = 0L,
                durationMs = 0L,
                errorMessage = null,
            )
        }
    }

    private fun applyQueueOrder(player: Player, ids: List<String>, target: List<String>) {
        val remaining = target.toSet()
        val order = ids.toMutableList()
        for (index in ids.indices.reversed()) {
            if (ids[index] !in remaining) {
                player.removeMediaItem(index)
                order.removeAt(index)
            }
        }
        target.forEachIndexed { index, id ->
            if (order[index] != id) {
                val from = order.indexOf(id)
                player.moveMediaItem(from, index)
                order.add(index, order.removeAt(from))
            }
        }
        playedQueueIds.retainAll(remaining)
        syncFromController()
    }

    private fun playInternal(request: PlayRequest) {
        if (request.songs.isEmpty()) return
        invalidateRadio()
        stoppedByTimer = false
        playJob?.cancel()
        playJob = scope.launch {
            _state.update { it.copy(preparing = true, errorMessage = null, ended = false, endRevision = null) }
            val player = awaitController()
            val plan = MusicNativeBridge.queueStart(request.songs.map { it.videoId }, request.startIndex).getOrNull()
            if (player == null || plan == null) {
                _state.update { it.copy(preparing = false, errorMessage = "Pemutar musik belum siap. Coba lagi.") }
                return@launch
            }
            val byId = request.songs.associateBy { it.videoId.trim() }
            val items = plan.ids.map { byId.getValue(it).toMediaItem(request.localOnly) }
            playedQueueIds.clear()
            lastObservedVideoId = null
            player.setMediaItems(items, plan.startIndex, request.startPositionMs.coerceAtLeast(0L))
            request.shuffleEnabled?.let { player.shuffleModeEnabled = it }
            request.repeatMode?.let { player.repeatMode = it.toMediaRepeatMode() }
            player.playWhenReady = request.startPlaying
            if (request.startPlaying) player.prepare()
            _state.update { it.copy(preparing = false) }
            syncFromController()
        }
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
        val current = _state.value
        val nextAudioInfo = player.currentMediaItem?.audioInfo()
        if (
            position != current.positionMs ||
            duration != current.durationMs ||
            nextAudioInfo != current.audioInfo
        ) {
            _state.update {
                it.copy(positionMs = position, durationMs = duration, audioInfo = nextAudioInfo)
            }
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
        if (nowPlaying?.videoId != _state.value.current?.videoId) visuals.close()
        val queue = List(player.mediaItemCount) { player.getMediaItemAt(it) }.mapNotNull { it.toNowPlaying() }
        if (nowPlaying != null && nowPlaying.videoId != lastObservedVideoId) {
            lastObservedVideoId = nowPlaying.videoId
            playedQueueIds += nowPlaying.videoId
        }
        _state.update { current ->
            current.copy(
                connected = true,
                current = nowPlaying,
                queueIds = queue.map { it.videoId },
                queue = queue,
                errorMessage = current.errorMessage.takeIf { player.playerError != null },
                playedQueueIds = playedQueueIds.toList(),
                currentIndex = if (player.mediaItemCount > 0) player.currentMediaItemIndex else -1,
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                ended = player.playbackState == Player.STATE_ENDED,
                endRevision = endRevision,
                audioInfo = item?.audioInfo(),
                volume = player.volume.coerceIn(0f, 1f),
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = effectiveDurationMs(player, nowPlaying),
                repeatMode = player.repeatMode.toRepeatMode(),
                shuffleEnabled = player.shuffleModeEnabled,
            )
        }
    }

    private fun effectiveDurationMs(player: Player, nowPlaying: MusicNowPlaying? = _state.value.current): Long {
        val playerDuration = player.duration
        if (playerDuration != C.TIME_UNSET && playerDuration > 0L) return playerDuration
        return (nowPlaying?.durationSeconds ?: 0) * 1000L
    }

    private fun MediaItem.audioInfo(): MusicAudioInfo? =
        mediaMetadata.extras?.getString(EXTRA_SOURCE)?.let(musicAudioInfo::get)

    private fun MusicSong.toMediaItem(localOnly: Boolean): MediaItem {
        val uri = musicItemUri(videoId, localOnly)
        val extras = Bundle().apply {
            putString(EXTRA_SOURCE, uri.toString())
            putStringArrayList(EXTRA_ARTISTS, ArrayList(artists))
            putInt(EXTRA_DURATION, durationSeconds)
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

    private fun MusicRepeatMode.toMediaRepeatMode(): Int = when (this) {
        MusicRepeatMode.All -> Player.REPEAT_MODE_ALL
        MusicRepeatMode.One -> Player.REPEAT_MODE_ONE
        MusicRepeatMode.Off -> Player.REPEAT_MODE_OFF
    }

    private companion object {
        const val EXTRA_SOURCE = "diqot.music.source"
        const val EXTRA_ARTISTS = "diqot.music.artists"
        const val EXTRA_DURATION = "diqot.music.duration"
    }
}
