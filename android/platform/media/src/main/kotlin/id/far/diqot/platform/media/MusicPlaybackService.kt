package id.far.diqot.platform.media

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import id.far.diqot.core.music.MusicRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import uniffi.diqot_core.musicPauseAtPrayer
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/**
 * Layanan pemutaran latar Modul Musik (Media3 `MediaSessionService` + ExoPlayer).
 * Notifikasi media, kontrol lockscreen/headset, dan audio focus ditangani Media3.
 */
class MusicPlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val normalization = VolumePreference()
    private val alarm = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val prayer = intent.getStringExtra("prayer") ?: return
            val reminder = intent.getBooleanExtra("reminder", false)
            val player = mediaSession?.player ?: return
            val item = player.currentMediaItem ?: return
            if (!player.playWhenReady) return
            serviceScope.launch {
                val settings = MusicRepository(applicationContext).userState.first().settings
                if (player.currentMediaItem == item &&
                    musicPauseAtPrayer(settings.pauseAtPrayer, prayer, reminder, player.playWhenReady)
                ) player.pause()
            }
        }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val sources = DefaultMediaSourceFactory(this)
            .setDataSourceFactory(musicDataSourceFactory(this))
        serviceScope.launch {
            MusicRepository(applicationContext).userState.collect { normalization.enabled = it.settings.normalizeVolume }
        }
        val player = ExoPlayer.Builder(this, MusicRenderers(this, normalization))
            .setMediaSourceFactory(sources)
            .setUseLazyPreparation(true)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        mediaSession = MediaSession.Builder(this, player)
            .setId(SESSION_ID)
            .build()
        ContextCompat.registerReceiver(
            this, alarm, IntentFilter("$packageName.PRAYER_ALARM"), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        unregisterReceiver(alarm)
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        musicAudioInfo.evictAll()
        super.onDestroy()
    }

    companion object {
        const val SESSION_ID = "diqot-music-session"
    }
}
