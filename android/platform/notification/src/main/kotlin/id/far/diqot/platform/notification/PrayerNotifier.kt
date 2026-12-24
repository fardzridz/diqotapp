package id.far.diqot.platform.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/**
 * Notifier peringatan waktu sholat (v2).
 *
 * Dua channel dengan `sound = null`; audio chime/azan diputar aplikasi lewat
 * `:platform:prayer-audio`, sehingga notifikasi tidak berbunyi ganda dan mudah dihentikan.
 * Channel v1 (`adzan_*_v1`) dibersihkan saat inisialisasi.
 */
object PrayerNotifier {
    const val ACTION_DISMISS_NOTIFICATION =
        "id.far.diqot.platform.notification.action.DISMISS_PRAYER"
    const val EXTRA_NOTIFICATION_ID = "notification_id"

    const val CHANNEL_VISUAL = "sholat_hening_v2"
    const val CHANNEL_AUDIO = "sholat_audio_v2"

    const val TEST_VISUAL_ID = 1099
    const val TEST_CHIME_ID = 1098
    const val TEST_ADHAN_ID = 1097

    private val LEGACY_CHANNELS = listOf(
        "adzan_sound_v1",
        "adzan_vibrate_v1",
        "adzan_silent_v1",
    )

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val visualChannel = NotificationChannel(
            CHANNEL_VISUAL,
            "Waktu Sholat (Hening)",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Banner pengingat waktu sholat tanpa suara."
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val audioChannel = NotificationChannel(
            CHANNEL_AUDIO,
            "Waktu Sholat (Suara)",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Pengingat waktu sholat dengan notif singkat atau azan penuh."
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannels(listOf(visualChannel, audioChannel))
        LEGACY_CHANNELS.forEach { legacy ->
            runCatching { manager.deleteNotificationChannel(legacy) }
        }
    }

    fun hasPostNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun areNotificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun canPostNotifications(context: Context): Boolean =
        hasPostNotificationPermission(context) && areNotificationsEnabled(context)

    /** Tampilkan notifikasi Hening (banner tanpa suara). */
    fun showVisual(
        context: Context,
        notificationId: Int,
        title: String,
        text: String,
        vibrateEnabled: Boolean = false,
    ): Boolean {
        if (!canPostNotifications(context)) return false
        ensureChannels(context)
        val dismissPending = dismissPendingIntent(context, notificationId)
        val builder = NotificationCompat.Builder(context, CHANNEL_VISUAL)
            .setSmallIcon(R.drawable.ic_stat_adzan)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .addAction(0, "Tutup", dismissPending)
            .setDeleteIntent(dismissPending)
        contentPendingIntent(context)?.let { builder.setContentIntent(it) }
        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            vibrateIfEnabled(context, vibrateEnabled)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showTestVisual(context: Context, vibrateEnabled: Boolean = false): Boolean = showVisual(
        context = context,
        notificationId = TEST_VISUAL_ID,
        title = "Tes notifikasi hening",
        text = "Banner tanpa suara berfungsi. Tidak ada audio yang diputar.",
        vibrateEnabled = vibrateEnabled,
    )

    /**
     * Bangun notifikasi ongoing biasa (tanpa MediaStyle/MediaSession) untuk [CHIME]/[ADHAN]
     * yang diputar foreground service. Sengaja tidak memakai kontrol media sistem agar
     * peringatan sholat tidak tampil seperti pemutar musik dan tidak bercampur dengan Alhan.
     * Tombol "Hentikan" dan swipe-dismiss memakai [stopPendingIntent].
     */
    fun buildAudioOngoingNotification(
        context: Context,
        title: String,
        text: String,
        stopPendingIntent: PendingIntent,
        deletePendingIntent: PendingIntent = stopPendingIntent,
    ): Notification {
        ensureChannels(context)
        val builder = NotificationCompat.Builder(context, CHANNEL_AUDIO)
            .setSmallIcon(R.drawable.ic_stat_adzan)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, "Hentikan", stopPendingIntent)
            .setDeleteIntent(deletePendingIntent)
        contentPendingIntent(context)?.let { builder.setContentIntent(it) }
        return builder.build()
    }

    /** Getaran pendek aplikasi (menghormati mode senyap perangkat) saat notifikasi muncul. */
    fun vibrateIfEnabled(context: Context, enabled: Boolean) {
        if (!enabled) return
        val audioManager = context.getSystemService(AudioManager::class.java)
        if (audioManager?.ringerMode == AudioManager.RINGER_MODE_SILENT) return
        runCatching {
            val pattern = VibrationEffect.createWaveform(longArrayOf(0L, 220L), -1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator?.vibrate(pattern)
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java)?.vibrate(pattern)
            }
        }
    }

    private fun dismissPendingIntent(context: Context, notificationId: Int): PendingIntent {
        val intent = Intent(context, PrayerNotificationActionReceiver::class.java).apply {
            action = ACTION_DISMISS_NOTIFICATION
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        return PendingIntent.getBroadcast(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun contentPendingIntent(context: Context): PendingIntent? {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        return PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
