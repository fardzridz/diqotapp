package id.far.diqot.platform.media

import android.content.Context
import android.os.SystemClock
import android.view.TextureView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import id.far.diqot.core.music.MusicApiClient
import id.far.diqot.core.music.MusicModuleState
import id.far.diqot.core.music.MusicRepository
import id.far.diqot.core.nativebridge.MusicSong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import uniffi.diqot_core.MusicClip
import kotlin.math.abs

/** Only the service owns audio focus, the queue and the master clock. */
@UnstableApi
internal class ClipPlayback(
    private val context: Context,
    private val scope: CoroutineScope,
    private val audio: () -> Player?,
    private val state: MutableStateFlow<MusicPlayerState>,
) {
    private var current: String? = null
    private var job: Job? = null
    private var view: TextureView? = null
    private var visual: ExoPlayer? = null
    private var clip: MusicClip? = null
    private var selected = false
    private var lastSeekAtMs = 0L
    private val resolvedUrls = object : LinkedHashMap<String, Pair<String, Long>>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<String, Long>>?) =
            size > URL_CACHE_ENTRIES
    }

    fun bind(texture: TextureView?) {
        view = texture
        visual?.setVideoTextureView(texture)
    }

    fun open(song: MusicSong, direct: Boolean, startVideo: Boolean) {
        if (current == song.videoId) {
            if (startVideo && !selected) select(song.videoId, true)
            return
        }
        close()
        current = song.videoId
        selected = startVideo
        job = scope.launch {
            try {
                val installed = MusicRepository(context).moduleState.first() as? MusicModuleState.Installed
                    ?: return@launch
                val api = MusicApiClient(installed.pack.youtubeMusic)
                val match = api.findClip(song, direct) ?: return@launch
                if (!isActive) {
                    match.close()
                    return@launch
                }
                clip = match
                // Toggle Audio/Video cukup menunggu metadata klip; unduhan video baru dimulai
                // setelah pengguna memilih Video agar tidak berebut bandwidth dengan audio.
                state.update {
                    it.copy(videoAvailable = true, videoMode = selected, videoBuffering = selected)
                }
                var url: String? = null
                while (isActive) {
                    if (selected && visual == null && url == null) {
                        val cached = resolvedUrls[match.videoId()]
                            ?.takeIf { SystemClock.elapsedRealtime() - it.second < URL_CACHE_TTL_MS }
                        if (cached != null) {
                            url = cached.first
                        } else {
                            state.update { it.copy(videoBuffering = true) }
                            val resolved = api.resolveVideo(match.videoId()).getOrNull()
                            if (!isActive || audio()?.currentMediaItem?.mediaId != song.videoId) return@launch
                            if (resolved == null) {
                                state.update {
                                    it.copy(videoAvailable = false, videoMode = false, videoBuffering = false)
                                }
                                return@launch
                            }
                            resolvedUrls[match.videoId()] = resolved to SystemClock.elapsedRealtime()
                            url = resolved
                        }
                    }
                    if (selected && visual == null && url != null) {
                        if (!isActive || audio()?.currentMediaItem?.mediaId != song.videoId) return@launch
                        prepare(url, match)
                    }
                    sync()
                    delay(if (selected) 120L else 400L)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                close(song.videoId)
            }
        }
    }

    private fun prepare(url: String, match: MusicClip) {
        // Jendela buffer cukup untuk video: 4 dtk minimum, 30 dtk maksimum, tahan rebuffer.
        val buffer = DefaultLoadControl.Builder()
            .setBufferDurationsMsForStreaming(
                /* minBufferMs = */ 4_000,
                /* maxBufferMs = */ 30_000,
                /* bufferForPlaybackMs = */ 1_500,
                /* bufferForPlaybackAfterRebufferMs = */ 3_000,
            ).build()
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(VIDEO_USER_AGENT)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
            .setAllowCrossProtocolRedirects(true)
        val sourceFactory = ChunkedHttpDataSource.Factory(http)
        val player = ExoPlayer.Builder(context)
            .setLoadControl(buffer)
            .setMediaSourceFactory(ProgressiveMediaSource.Factory(sourceFactory))
            .build()
        visual = player
        lastSeekAtMs = 0L
        player.volume = 0f
        player.setVideoTextureView(view)
        player.addListener(object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (visual !== player || videoSize.height <= 0 || videoSize.width <= 0) return
                val ratio = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                state.update { it.copy(videoRatio = ratio) }
            }

            override fun onRenderedFirstFrame() {
                if (visual !== player) return
                state.update { it.copy(videoAvailable = true, videoMode = selected, videoBuffering = false) }
                sync()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (visual !== player) return
                state.update { it.copy(videoBuffering = playbackState == Player.STATE_BUFFERING) }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (visual === player) close()
            }
        })
        val media = ProgressiveMediaSource.Factory(sourceFactory)
            .createMediaSource(MediaItem.fromUri(url))
        val startMs = match.positionMs(audio()?.currentPosition ?: 0L)
        player.setMediaSource(media, startMs)
        player.prepare()
    }

    fun select(id: String, enabled: Boolean) {
        if (id != current) return
        selected = enabled
        state.update {
            it.copy(
                videoMode = it.videoAvailable && enabled,
                videoBuffering = when {
                    !enabled -> false
                    visual == null -> it.videoAvailable
                    else -> it.videoBuffering
                },
            )
        }
        sync()
    }

    private fun sync() {
        val player = visual ?: return
        val master = audio() ?: return
        if (!selected || master.currentMediaItem?.mediaId != current) {
            if (player.playWhenReady) player.pause()
            return
        }
        val target = clip?.positionMs(master.currentPosition) ?: return
        val duration = player.duration
        val ended = duration != C.TIME_UNSET && duration > 0L && target >= duration
        val now = SystemClock.elapsedRealtime()
        if (!ended && player.playbackState != Player.STATE_BUFFERING && player.playbackState != Player.STATE_IDLE) {
            val drift = abs(target - player.currentPosition)
            // Toleransi lebar + jeda antar-koreksi: seek berulang membuang buffer dan
            // membuat video terus-menerus buffering.
            val tolerance = if (master.isPlaying) PLAYING_DRIFT_MS else PAUSED_DRIFT_MS
            val cooldown = if (master.isPlaying) PLAYING_SEEK_COOLDOWN_MS else PAUSED_SEEK_COOLDOWN_MS
            if (drift > tolerance && now - lastSeekAtMs >= cooldown) {
                player.seekTo(target)
                lastSeekAtMs = now
            }
        }
        val play = master.isPlaying && !ended
        if (player.playWhenReady != play) player.playWhenReady = play
    }

    fun close(id: String? = current) {
        if (current == null || current != id) return
        current = null
        job?.cancel()
        job = null
        val old = visual
        visual = null
        old?.release()
        clip?.close()
        clip = null
        lastSeekAtMs = 0L
        state.update { it.copy(videoAvailable = false, videoMode = false, videoBuffering = false, videoRatio = 16f / 9f) }
    }

    private companion object {
        const val VIDEO_USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36"
        const val URL_CACHE_ENTRIES = 4
        const val URL_CACHE_TTL_MS = 5 * 60_000L
        const val PLAYING_DRIFT_MS = 400L
        const val PAUSED_DRIFT_MS = 80L
        const val PLAYING_SEEK_COOLDOWN_MS = 1_500L
        const val PAUSED_SEEK_COOLDOWN_MS = 250L
    }
}
