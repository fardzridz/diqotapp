package id.far.diqot.feature.music

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import kotlin.math.roundToInt

/**
 * Status unduhan yang dipakai foreground service (setara `DownloadRun` + `DownloadService`
 * AbsentMotion): progres, judul, dan aksi batal dari notifikasi.
 */
internal object VideoDownloadRun {
    @Volatile
    var running: Boolean = false
        private set

    /** 0..1, atau < 0 bila ukuran total belum diketahui (indeterminate). */
    @Volatile
    var progress: Float = -1f
        private set

    @Volatile
    var title: String = "Mengunduh video"
        private set

    @Volatile
    var lastSuccess: Boolean = true
        private set

    @Volatile
    var lastError: String? = null
        private set

    @Volatile
    var cancelHandler: (() -> Unit)? = null

    fun begin(context: Context, title: String) {
        this.title = title.ifBlank { "Mengunduh video" }
        progress = -1f
        lastSuccess = true
        lastError = null
        running = true
        val intent = Intent(context, VideoDownloadService::class.java).setAction(VideoDownloadService.ACTION_START)
        runCatching { ContextCompat.startForegroundService(context, intent) }
            .onFailure { Log.w(VideoDownloadService.TAG, "service unduhan tidak bisa dimulai", it) }
    }

    fun update(value: Float) {
        progress = if (value < 0f) -1f else value.coerceIn(0f, 1f)
    }

    fun cancel() {
        cancelHandler?.invoke()
    }

    fun end(success: Boolean, error: String? = null) {
        lastSuccess = success
        lastError = error
        running = false
    }
}

internal class VideoDownloadService : Service() {
    companion object {
        const val TAG = "DiqotVideoDownload"
        const val ACTION_START = "id.far.diqot.action.VIDEO_DOWNLOAD_START"
        const val ACTION_CANCEL = "id.far.diqot.action.VIDEO_DOWNLOAD_CANCEL"
        const val CHANNEL_ID = "video_downloader"
        const val NOTIFICATION_ID = 4217
        private const val DONE_NOTIFICATION_ID = 4218
        private const val TICK_MS = 500L
        private const val WAKE_MS = 15L * 60L * 1000L
        private const val WAKE_RENEW_MS = 10L * 60L * 1000L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private var wakeAt = 0L
    private var shownPercent = Int.MIN_VALUE
    private var shownTitle = ""
    private var shownIndeterminate = false

    private val tick = object : Runnable {
        override fun run() {
            if (!VideoDownloadRun.running) {
                finish()
                return
            }
            keepAwake()
            updateNotification()
            handler.postDelayed(this, TICK_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            VideoDownloadRun.cancel()
            return START_NOT_STICKY
        }
        createChannel()
        val notification = buildNotification()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "unduhan berjalan tanpa notifikasi", e)
            stopSelf()
            return START_NOT_STICKY
        }
        keepAwake()
        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_NOT_STICKY
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Pengunduh Video",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Progres unduhan video/audio"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun cancelIntent(): PendingIntent {
        val intent = Intent(this, VideoDownloadService::class.java).setAction(ACTION_CANCEL)
        return PendingIntent.getService(
            this,
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun openAppIntent(): PendingIntent? {
        val launch = packageManager.getLaunchIntentForPackage(packageName) ?: return null
        launch.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            this,
            2,
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun buildNotification(): Notification {
        val indeterminate = VideoDownloadRun.progress < 0f
        val percent = if (indeterminate) 0 else (VideoDownloadRun.progress * 100f).roundToInt().coerceIn(0, 100)
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Mengunduh video")
            .setContentText(VideoDownloadRun.title)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setProgress(100, percent, indeterminate)
            .addAction(0, "Batal", cancelIntent())
        openAppIntent()?.let { builder.setContentIntent(it) }
        return builder.build()
    }

    private fun updateNotification() {
        val indeterminate = VideoDownloadRun.progress < 0f
        val percent = if (indeterminate) 0 else (VideoDownloadRun.progress * 100f).roundToInt().coerceIn(0, 100)
        val title = VideoDownloadRun.title
        if (percent == shownPercent && title == shownTitle && indeterminate == shownIndeterminate) return
        shownPercent = percent
        shownTitle = title
        shownIndeterminate = indeterminate
        runCatching {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, buildNotification())
        }
    }

    private fun keepAwake() {
        val now = SystemClock.elapsedRealtime()
        val held = wakeLock?.isHeld == true
        if (held && now - wakeAt < WAKE_RENEW_MS) return
        val lock = wakeLock ?: runCatching {
            getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "diqot:video-download")
                .apply { setReferenceCounted(false) }
        }.getOrNull() ?: return
        wakeLock = lock
        runCatching {
            lock.acquire(WAKE_MS)
            wakeAt = now
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
    }

    private fun finish() {
        handler.removeCallbacks(tick)
        releaseWakeLock()
        val visible = ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        runCatching { NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID) }
        if (!visible) {
            // App di latar: sisakan notifikasi hasil akhir (setara AbsentMotion).
            val success = VideoDownloadRun.lastSuccess
            val builder = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(
                    if (success) android.R.drawable.stat_sys_download_done else android.R.drawable.stat_notify_error,
                )
                .setContentTitle(if (success) "Unduhan selesai" else "Unduhan tidak selesai")
                .setContentText(VideoDownloadRun.lastError?.takeIf { it.isNotBlank() && !success } ?: VideoDownloadRun.title)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
            openAppIntent()?.let { builder.setContentIntent(it) }
            runCatching {
                NotificationManagerCompat.from(this).notify(DONE_NOTIFICATION_ID, builder.build())
            }
        }
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        releaseWakeLock()
        super.onDestroy()
    }
}
