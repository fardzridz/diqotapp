package id.far.diqot.platform.prayeraudio

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes as PlatformAudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes as ExoAudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.RawResourceDataSource
import androidx.media3.exoplayer.ExoPlayer
import id.far.diqot.platform.notification.PrayerNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Service foreground untuk memutar chime singkat atau azan penuh dari `res/raw`.
 *
 * - `startForeground()` dipanggil paling awal di [onStartCommand] sebelum validasi/error/stopSelf
 *   agar aman dari `ForegroundServiceDidNotStartInTimeException`.
 * - Audio memakai `USAGE_MEDIA` + `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`: media pengguna mengecil
 *   (bukan dimatikan kasar), lalu kembali normal setelah audio selesai/dihentikan.
 * - Volume aplikasi 0..100%; auto-timeout chime 15 dtk dan azan 6 menit.
 */
class PrayerAudioService : Service() {
    private lateinit var serviceScope: CoroutineScope
    private var player: ExoPlayer? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false
    private var pausedForFocus = false
    private var timeoutJob: Job? = null
    private var foregroundStarted = false
    private var playbackFinished = false
    private var baseVolume = 1f
    private var currentTitle = "Peringatan Sholat"
    private var currentText = "Menyiapkan audio…"
    private var currentReminderTitle: String? = null
    private var currentReminderText: String? = null
    private var currentNotificationId = DEFAULT_REMINDER_NOTIFICATION_ID
    private var currentVibrate = false

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) finishAudioAndShowReminder()
        }

        override fun onPlayerError(error: PlaybackException) {
            showFallbackVisual()
            stopPlayback()
        }
    }

    override fun onCreate() {
        super.onCreate()
        serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        PrayerNotifier.ensureChannels(this)
        audioManager = getSystemService(AudioManager::class.java)
        val exoAttributes = ExoAudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        val exo = ExoPlayer.Builder(this)
            .setAudioAttributes(exoAttributes, false)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        exo.addListener(playerListener)
        player = exo
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        currentTitle = resolveTitle(action, intent)
        currentText = resolveText(action, intent)
        currentReminderTitle = intent?.getStringExtra(EXTRA_REMINDER_TITLE)?.takeIf { it.isNotBlank() }
        currentReminderText = intent?.getStringExtra(EXTRA_REMINDER_TEXT)?.takeIf { it.isNotBlank() }
        currentNotificationId = intent?.getIntExtra(
            EXTRA_NOTIFICATION_ID,
            DEFAULT_REMINDER_NOTIFICATION_ID,
        ) ?: DEFAULT_REMINDER_NOTIFICATION_ID
        currentVibrate = intent?.getBooleanExtra(EXTRA_VIBRATE, false) == true

        // Wajib paling awal: startForeground sebelum pengecekan validitas/error/stopSelf.
        startForegroundSafely()
        if (!foregroundStarted) return START_NOT_STICKY

        if (action == ACTION_STOP) {
            stopPlayback()
            return START_NOT_STICKY
        }
        val isChime = action == ACTION_PLAY_CHIME
        val isAdhan = action == ACTION_PLAY_ADHAN
        if (!isChime && !isAdhan) {
            stopPlayback()
            return START_NOT_STICKY
        }
        if (!PrayerNotifier.canPostNotifications(this)) {
            stopPlayback()
            return START_NOT_STICKY
        }
        val isSubuh = intent?.getBooleanExtra(EXTRA_IS_SUBUH, false) == true
        val assetId = intent?.getStringExtra(EXTRA_ASSET_ID)
        val asset = when {
            isChime -> PrayerAudioCatalog.resolveChime(assetId)
            isSubuh -> PrayerAudioCatalog.resolveAdhanSubuh(assetId)
            else -> PrayerAudioCatalog.resolveAdhanReguler(assetId)
        }
        val volumePercent = intent?.getIntExtra(EXTRA_VOLUME, 100)?.coerceIn(0, 100) ?: 100
        playAsset(asset, volumePercent, isChime)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        clearPlayback(abandonFocus = true)
        if (::serviceScope.isInitialized) serviceScope.cancel()
        if (foregroundStarted) {
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            foregroundStarted = false
        }
        runCatching { NotificationManagerCompat.from(this).cancel(AUDIO_NOTIFICATION_ID) }
        player?.removeListener(playerListener)
        player?.release()
        player = null
        super.onDestroy()
    }

    private fun startForegroundSafely() {
        val stopPending = stopPendingIntent(this)
        val notification = PrayerNotifier.buildAudioOngoingNotification(
            context = this,
            title = currentTitle,
            text = currentText,
            stopPendingIntent = stopPending,
            deletePendingIntent = stopPending,
        )
        runCatching {
            startForeground(AUDIO_NOTIFICATION_ID, notification)
            foregroundStarted = true
        }.onFailure {
            foregroundStarted = false
            stopSelf()
        }
    }

    private fun playAsset(asset: PrayerAudioAsset, volumePercent: Int, isChime: Boolean) {
        val exo = player ?: run {
            showFallbackVisual()
            stopPlayback()
            return
        }
        clearPlayback(abandonFocus = true)
        if (!requestAudioFocus()) {
            showFallbackVisual(
                suffix = "fokus audio ditolak",
            )
            stopPlayback()
            return
        }
        baseVolume = volumePercent / 100f
        pausedForFocus = false
        playbackFinished = false
        val uri = RawResourceDataSource.buildRawResourceUri(asset.resId)
        val item = MediaItem.Builder()
            .setUri(uri)
            .build()
        exo.setVolume(baseVolume)
        exo.setMediaItem(item)
        exo.prepare()
        exo.playWhenReady = true
        PrayerNotifier.vibrateIfEnabled(this, currentVibrate)
        val timeoutMs = if (isChime) MAX_CHIME_TIMEOUT_MS else MAX_ADHAN_TIMEOUT_MS
        timeoutJob?.cancel()
        timeoutJob = serviceScope.launch {
            delay(timeoutMs)
            finishAudioAndShowReminder()
        }
    }

    private fun requestAudioFocus(): Boolean {
        val manager = audioManager ?: return true
        val attributes = PlatformAudioAttributes.Builder()
            .setUsage(PlatformAudioAttributes.USAGE_MEDIA)
            .setContentType(PlatformAudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .setAcceptsDelayedFocusGain(false)
            .setOnAudioFocusChangeListener { change ->
                if (::serviceScope.isInitialized) {
                    serviceScope.launch { handleAudioFocusChange(change) }
                }
            }
            .build()
        focusRequest = request
        val result = runCatching { manager.requestAudioFocus(request) }
            .getOrDefault(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasAudioFocus
    }

    private fun handleAudioFocusChange(change: Int) {
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> finishAudioAndShowReminder()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                pausedForFocus = true
                player?.pause()
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                player?.volume = baseVolume * 0.4f
            }

            AudioManager.AUDIOFOCUS_GAIN -> {
                player?.volume = baseVolume
                if (pausedForFocus) {
                    pausedForFocus = false
                    player?.play()
                }
            }
        }
    }

    private fun abandonAudioFocus() {
        val request = focusRequest
        focusRequest = null
        if (hasAudioFocus && request != null) {
            runCatching { audioManager?.abandonAudioFocusRequest(request) }
        }
        hasAudioFocus = false
    }

    private fun clearPlayback(abandonFocus: Boolean) {
        timeoutJob?.cancel()
        timeoutJob = null
        pausedForFocus = false
        player?.let { exo ->
            runCatching { exo.stop() }
            runCatching { exo.clearMediaItems() }
        }
        if (abandonFocus) abandonAudioFocus()
    }

    /**
     * Audio selesai/timeout/fokus hilang: ganti notifikasi ongoing dengan banner pengingat
     * yang tetap terlihat sampai ditutup pengguna. Penghentian manual lewat "Hentikan"
     * memakai [stopPlayback] tanpa meninggalkan pengingat.
     */
    private fun finishAudioAndShowReminder() {
        if (playbackFinished) return
        playbackFinished = true
        runCatching {
            PrayerNotifier.showVisual(
                context = this,
                notificationId = currentNotificationId,
                title = currentReminderTitle ?: currentTitle,
                text = currentReminderText ?: currentText,
                vibrateEnabled = false,
            )
        }
        stopPlayback()
    }

    private fun stopPlayback() {
        playbackFinished = true
        clearPlayback(abandonFocus = true)
        if (foregroundStarted) {
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            foregroundStarted = false
        }
        runCatching { NotificationManagerCompat.from(this).cancel(AUDIO_NOTIFICATION_ID) }
        stopSelf()
    }

    private fun showFallbackVisual(suffix: String = "audio tidak tersedia") {
        val text = if (currentText.isBlank()) suffix else "$currentText · $suffix"
        runCatching {
            PrayerNotifier.showVisual(
                context = this,
                notificationId = FALLBACK_NOTIFICATION_ID,
                title = currentTitle,
                text = text,
                vibrateEnabled = currentVibrate,
            )
        }
    }

    private fun resolveTitle(action: String?, intent: Intent?): String {
        val label = intent?.getStringExtra(EXTRA_LABEL).orEmpty()
        val isTest = intent?.getBooleanExtra(EXTRA_IS_TEST, false) == true
        val isSubuh = intent?.getBooleanExtra(EXTRA_IS_SUBUH, false) == true
        return when (action) {
            ACTION_PLAY_CHIME -> when {
                isTest -> "Tes notif singkat"
                label.isNotBlank() -> "Waktu $label telah tiba"
                else -> "Waktu sholat telah tiba"
            }

            ACTION_PLAY_ADHAN -> when {
                isTest && isSubuh -> "Tes azan Subuh"
                isTest -> "Tes azan"
                isSubuh -> "Azan Subuh"
                label.isNotBlank() -> "Azan $label"
                else -> "Azan"
            }

            else -> "Peringatan Sholat"
        }
    }

    private fun resolveText(action: String?, intent: Intent?): String {
        val isTest = intent?.getBooleanExtra(EXTRA_IS_TEST, false) == true
        if (isTest) return "Tes pemutaran audio"
        val location = intent?.getStringExtra(EXTRA_LOCATION).orEmpty().trim()
        val time = intent?.getStringExtra(EXTRA_TIME).orEmpty().trim()
        val detail = listOf(location, time).filter { it.isNotEmpty() }.joinToString(" · ")
        return when {
            detail.isNotEmpty() -> detail
            action == ACTION_STOP -> "Menghentikan audio"
            else -> "Sedang memutar audio"
        }
    }

    private fun stopPendingIntent(context: Context): PendingIntent = PendingIntent.getService(
        context,
        1,
        Intent(context, PrayerAudioService::class.java).setAction(ACTION_STOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val ACTION_PLAY_CHIME = "id.far.diqot.platform.prayeraudio.action.PLAY_CHIME"
        const val ACTION_PLAY_ADHAN = "id.far.diqot.platform.prayeraudio.action.PLAY_ADHAN"
        const val ACTION_STOP = "id.far.diqot.platform.prayeraudio.action.STOP"

        private const val EXTRA_LABEL = "label"
        private const val EXTRA_TIME = "time"
        private const val EXTRA_LOCATION = "location"
        private const val EXTRA_ASSET_ID = "asset_id"
        private const val EXTRA_VOLUME = "volume"
        private const val EXTRA_VIBRATE = "vibrate"
        private const val EXTRA_IS_SUBUH = "is_subuh"
        private const val EXTRA_IS_TEST = "is_test"
        private const val EXTRA_NOTIFICATION_ID = "notification_id"
        private const val EXTRA_REMINDER_TITLE = "reminder_title"
        private const val EXTRA_REMINDER_TEXT = "reminder_text"

        private const val AUDIO_NOTIFICATION_ID = 1090
        private const val DEFAULT_REMINDER_NOTIFICATION_ID = 1091
        private const val FALLBACK_NOTIFICATION_ID = 1096
        private const val MAX_CHIME_TIMEOUT_MS = 15_000L
        private const val MAX_ADHAN_TIMEOUT_MS = 6 * 60_000L

        fun playChime(
            context: Context,
            label: String,
            timeText: String,
            locationName: String,
            assetId: String,
            volumePercent: Int,
            vibrateEnabled: Boolean,
            isTest: Boolean = false,
            notificationId: Int = DEFAULT_REMINDER_NOTIFICATION_ID,
            reminderTitle: String? = null,
            reminderText: String? = null,
        ) {
            val intent = Intent(context, PrayerAudioService::class.java).apply {
                action = ACTION_PLAY_CHIME
                putExtra(EXTRA_LABEL, label)
                putExtra(EXTRA_TIME, timeText)
                putExtra(EXTRA_LOCATION, locationName)
                putExtra(EXTRA_ASSET_ID, assetId)
                putExtra(EXTRA_VOLUME, volumePercent)
                putExtra(EXTRA_VIBRATE, vibrateEnabled)
                putExtra(EXTRA_IS_TEST, isTest)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                reminderTitle?.let { putExtra(EXTRA_REMINDER_TITLE, it) }
                reminderText?.let { putExtra(EXTRA_REMINDER_TEXT, it) }
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun playAdhan(
            context: Context,
            label: String,
            timeText: String,
            locationName: String,
            assetId: String,
            isSubuh: Boolean,
            volumePercent: Int,
            vibrateEnabled: Boolean,
            isTest: Boolean = false,
            notificationId: Int = DEFAULT_REMINDER_NOTIFICATION_ID,
            reminderTitle: String? = null,
            reminderText: String? = null,
        ) {
            val intent = Intent(context, PrayerAudioService::class.java).apply {
                action = ACTION_PLAY_ADHAN
                putExtra(EXTRA_LABEL, label)
                putExtra(EXTRA_TIME, timeText)
                putExtra(EXTRA_LOCATION, locationName)
                putExtra(EXTRA_ASSET_ID, assetId)
                putExtra(EXTRA_VOLUME, volumePercent)
                putExtra(EXTRA_VIBRATE, vibrateEnabled)
                putExtra(EXTRA_IS_SUBUH, isSubuh)
                putExtra(EXTRA_IS_TEST, isTest)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                reminderTitle?.let { putExtra(EXTRA_REMINDER_TITLE, it) }
                reminderText?.let { putExtra(EXTRA_REMINDER_TEXT, it) }
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, PrayerAudioService::class.java))
            }
        }
    }
}
