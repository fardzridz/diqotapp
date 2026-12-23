package id.far.diqot.platform.media

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import id.far.diqot.core.music.formatMusicFileSize

/**
 * Layanan foreground notifikasi unduhan Modul Alhan (channel "Unduhan Alhan").
 * Menampilkan progres unduhan aktif + tombol Batal; proses aplikasi tetap hidup selama
 * unduhan berjalan di latar. Notifikasi selesai memakai ID terpisah (auto-cancel).
 */
class MusicDownloadService : Service() {
    private var foregroundStarted = false

    override fun onCreate() {
        super.onCreate()
        serviceRunning = true
        ensureChannel(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                val listener = cancelAllListener
                if (listener != null) {
                    listener.invoke()
                } else {
                    stopSelf()
                }
            }

            ACTION_START -> {
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
                val bytesRead = intent.getLongExtra(EXTRA_BYTES_READ, 0L)
                val totalBytes = intent.getLongExtra(EXTRA_TOTAL_BYTES, 0L)
                val count = intent.getIntExtra(EXTRA_COUNT, 1)
                val notification = buildProgressNotification(this, title, bytesRead, totalBytes, count)
                runCatching {
                    if (!foregroundStarted) {
                        startForeground(NOTIF_ID_PROGRESS, notification)
                        foregroundStarted = true
                    } else {
                        NotificationManagerCompat.from(this).notify(NOTIF_ID_PROGRESS, notification)
                    }
                }
            }

            else -> Unit
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        serviceRunning = false
        if (foregroundStarted) {
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            foregroundStarted = false
        }
        runCatching { NotificationManagerCompat.from(this).cancel(NOTIF_ID_PROGRESS) }
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "alhan_downloads_v1"
        private const val CHANNEL_NAME = "Unduhan Alhan"
        private const val NOTIF_ID_PROGRESS = 4101
        private const val NOTIF_ID_DONE = 4102
        private const val ACTION_START = "id.far.diqot.music.action.DOWNLOAD_PROGRESS"
        private const val ACTION_CANCEL = "id.far.diqot.music.action.DOWNLOAD_CANCEL"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_BYTES_READ = "bytesRead"
        private const val EXTRA_TOTAL_BYTES = "totalBytes"
        private const val EXTRA_COUNT = "count"

        /** Diisi controller unduhan; dipanggil saat pengguna menekan "Batal" di notifikasi. */
        @Volatile
        var cancelAllListener: (() -> Unit)? = null

        @Volatile
        private var serviceRunning = false

        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Progres dan hasil unduhan lagu Alhan"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            manager.createNotificationChannel(channel)
        }

        /** Mulai/perbarui notifikasi progres foreground untuk unduhan aktif. */
        fun update(
            context: Context,
            title: String,
            bytesRead: Long,
            totalBytes: Long,
            count: Int,
        ) {
            ensureChannel(context)
            val intent = Intent(context, MusicDownloadService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BYTES_READ, bytesRead)
                putExtra(EXTRA_TOTAL_BYTES, totalBytes)
                putExtra(EXTRA_COUNT, count)
            }
            runCatching {
                if (serviceRunning) {
                    context.startService(intent)
                } else {
                    ContextCompat.startForegroundService(context, intent)
                }
            }
        }

        /** Hentikan layanan foreground dan hilangkan notifikasi progres. */
        fun stop(context: Context) {
            serviceRunning = false
            runCatching { context.stopService(Intent(context, MusicDownloadService::class.java)) }
        }

        /** Hilangkan notifikasi "Unduhan selesai" (mis. saat unduhan dihapus). */
        fun cancelCompleted(context: Context) {
            runCatching { NotificationManagerCompat.from(context).cancel(NOTIF_ID_DONE) }
        }

        /** Notifikasi selesai (auto-cancel) setelah satu lagu berhasil disimpan. */
        fun notifyCompleted(context: Context, title: String) {
            ensureChannel(context)
            if (!canPostNotifications(context)) return
            val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            val contentIntent = launchIntent?.let { intent ->
                PendingIntent.getActivity(
                    context,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }
            val text = "\"$title\" tersimpan di Music/Diqot"
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_music)
                .setContentTitle("Unduhan selesai")
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setSilent(true)
                .setOnlyAlertOnce(true)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
            contentIntent?.let { builder.setContentIntent(it) }
            runCatching {
                NotificationManagerCompat.from(context).notify(NOTIF_ID_DONE, builder.build())
            }
        }

        private fun buildProgressNotification(
            context: Context,
            title: String,
            bytesRead: Long,
            totalBytes: Long,
            count: Int,
        ): Notification {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            val contentIntent = launchIntent?.let { intent ->
                PendingIntent.getActivity(
                    context,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }
            val cancelIntent = PendingIntent.getService(
                context,
                1,
                Intent(context, MusicDownloadService::class.java).setAction(ACTION_CANCEL),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val percent = if (totalBytes > 0L) {
                ((bytesRead.coerceAtLeast(0L) * 100L) / totalBytes).coerceIn(0L, 100L).toInt()
            } else {
                null
            }
            val headline = if (count > 1) "Mengunduh $count lagu" else "Mengunduh lagu"
            val detail = buildString {
                append(title.ifBlank { "Lagu Alhan" })
                if (percent != null) {
                    append(" · $percent%")
                    append(" · ${formatMusicFileSize(bytesRead)} / ${formatMusicFileSize(totalBytes)}")
                } else {
                    append(" · ${formatMusicFileSize(bytesRead)}")
                }
            }
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_music)
                .setContentTitle(headline)
                .setContentText(detail)
                .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
                .setOngoing(true)
                .setSilent(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .addAction(0, "Batal", cancelIntent)
            if (percent != null) {
                builder.setProgress(100, percent, false)
            } else {
                builder.setProgress(0, 0, true)
            }
            contentIntent?.let { builder.setContentIntent(it) }
            return builder.build()
        }

        private fun canPostNotifications(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
            return context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        }
    }
}
