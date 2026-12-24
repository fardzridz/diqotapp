package id.far.diqot.platform.media

import android.content.Context
import android.view.TextureView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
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

    fun bind(texture: TextureView?) {
        view = texture
        visual?.setVideoTextureView(texture)
    }

    fun open(song: MusicSong, direct: Boolean, startVideo: Boolean) {
        if (current == song.videoId) return
        close()
        current = song.videoId
        selected = startVideo
        job = scope.launch {
            try {
                val installed = MusicRepository(context).moduleState.first() as? MusicModuleState.Installed
                    ?: return@launch
                val api = MusicApiClient(installed.pack.youtubeMusic)
                val match = api.findClip(song, direct) ?: return@launch
                clip = match
                val url = api.resolveVideo(match.videoId()).getOrThrow()
                if (!isActive || audio()?.currentMediaItem?.mediaId != song.videoId) return@launch
                prepare(url, match)
                while (isActive) {
                    sync()
                    delay(if (selected) 120L else 500L)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                close(song.videoId)
            }
        }
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    private fun prepare(url: String, match: MusicClip) {
        // Limit the preview buffer. No second soundtrack or media session.
        val buffer = DefaultLoadControl.Builder()
            .setBufferDurationsMsForStreaming(2000, 8000, 300, 800).build()
        val player = ExoPlayer.Builder(context).setLoadControl(buffer).build()
        visual = player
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
                state.update { it.copy(videoAvailable = true, videoMode = selected) }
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
        player.setMediaItem(MediaItem.fromUri(url), match.positionMs(audio()?.currentPosition ?: 0L))
        player.prepare()
    }

    fun select(id: String, enabled: Boolean) {
        if (id != current) return
        selected = enabled
        state.update { it.copy(videoMode = it.videoAvailable && enabled) }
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
        val ended = player.duration > 0 && target >= player.duration
        if (!ended && player.playbackState != Player.STATE_BUFFERING &&
            abs(target - player.currentPosition) > (if (master.isPlaying) 180L else 45L)
        ) player.seekTo(target)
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
        state.update { it.copy(videoAvailable = false, videoMode = false, videoBuffering = false, videoRatio = 16f / 9f) }
    }
}
