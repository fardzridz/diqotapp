package id.far.diqot.platform.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import id.far.diqot.core.preferences.PrayerNotificationMode

/**
 * Notifikasi adzan diqot.
 *
 * Catatan Fase 1C:
 * - Suara "adzan" masih memakai alarm sistem sebagai placeholder.
 * - Aset rekaman adzan/tarhim berlisensi belum dibundel; jangan menganggap ini suara adzan final.
 * - Stop action akan menghentikan notifikasi; playback audio panjang menyusul saat aset tersedia.
 */
object AdzanNotifier {
    const val TEST_NOTIFICATION_ID = 1099

    const val ACTION_STOP_ADZAN = "id.far.diqot.platform.notification.action.STOP_ADZAN"
    const val EXTRA_NOTIFICATION_ID = "notification_id"

    private const val CHANNEL_SOUND = "adzan_sound_v1"
    private const val CHANNEL_VIBRATE = "adzan_vibrate_v1"
    private const val CHANNEL_SILENT = "adzan_silent_v1"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val soundChannel = NotificationChannel(
            CHANNEL_SOUND,
            "Adzan (suara)",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Notifikasi waktu sholat dengan suara alarm sistem (placeholder)."
            setSound(
                alarmSound,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            enableVibration(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        val vibrateChannel = NotificationChannel(
            CHANNEL_VIBRATE,
            "Adzan (getar)",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Notifikasi waktu sholat dengan getaran."
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 600L, 300L, 600L)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        val silentChannel = NotificationChannel(
            CHANNEL_SILENT,
            "Adzan (senyap)",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Notifikasi waktu sholat tanpa suara dan tanpa getar."
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannels(listOf(soundChannel, vibrateChannel, silentChannel))
    }

    fun areNotificationsEnabled(context: Context): Boolean {
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun showPrayerNotification(
        context: Context,
        notificationId: Int,
        title: String,
        text: String,
        mode: PrayerNotificationMode,
    ): Boolean {
        if (mode == PrayerNotificationMode.Off) return false
        if (!hasPostNotificationPermission(context)) return false
        if (!areNotificationsEnabled(context)) return false

        ensureChannels(context)
        val channelId = when (mode) {
            PrayerNotificationMode.Sound -> CHANNEL_SOUND
            PrayerNotificationMode.Vibrate -> CHANNEL_VIBRATE
            PrayerNotificationMode.Silent -> CHANNEL_SILENT
            PrayerNotificationMode.Off -> return false
        }

        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        val notification = buildNotification(
            context = context,
            channelId = channelId,
            notificationId = notificationId,
            title = title,
            text = text,
        )
        return try {
            manager.notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showTestNotification(context: Context): Boolean {
        return showPrayerNotification(
            context = context,
            notificationId = TEST_NOTIFICATION_ID,
            title = "Tes notifikasi adzan",
            text = "Notifikasi berfungsi. Suara masih memakai alarm sistem; aset adzan resmi menyusul setelah lisensi jelas.",
            mode = PrayerNotificationMode.Sound,
        )
    }

    fun cancel(context: Context, notificationId: Int) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(notificationId)
    }

    private fun hasPostNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    private fun buildNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        text: String,
    ): android.app.Notification {
        val stopIntent = Intent(context, AdzanActionReceiver::class.java).apply {
            action = ACTION_STOP_ADZAN
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val contentPendingIntent = launchIntent?.let { intent ->
            PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_adzan)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setDeleteIntent(stopPendingIntent)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .addAction(0, "Hentikan", stopPendingIntent)

        if (contentPendingIntent != null) {
            builder.setContentIntent(contentPendingIntent)
        }
        return builder.build()
    }
}
