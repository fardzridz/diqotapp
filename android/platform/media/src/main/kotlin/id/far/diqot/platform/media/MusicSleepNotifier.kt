package id.far.diqot.platform.media

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/** Notifikasi ongoing timer tidur Alhan + tombol "Matikan" (gaya Auvalys). */
object MusicSleepNotifier {
    private const val CHANNEL_ID = "alhan_sleep_v1"
    private const val CHANNEL_NAME = "Timer tidur Alhan"
    private const val NOTIF_ID = 4103
    const val ACTION_CANCEL_SLEEP = "id.far.diqot.music.action.CANCEL_SLEEP"

    /** Diisi controller pemutar; dipanggil saat tombol "Matikan" di notifikasi ditekan. */
    @Volatile
    var onCancel: (() -> Unit)? = null

    fun show(context: Context, text: String) {
        ensureChannel(context)
        if (!canPostNotifications(context)) return
        val appContext = context.applicationContext
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
        val contentIntent = launchIntent?.let { intent ->
            PendingIntent.getActivity(
                appContext,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        val cancelIntent = PendingIntent.getBroadcast(
            appContext,
            2,
            Intent(appContext, MusicSleepTimerReceiver::class.java).setAction(ACTION_CANCEL_SLEEP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_music)
            .setContentTitle("Timer tidur")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, "Matikan timer", cancelIntent)
        contentIntent?.let { builder.setContentIntent(it) }
        runCatching { NotificationManagerCompat.from(appContext).notify(NOTIF_ID, builder.build()) }
    }

    fun cancel(context: Context) {
        runCatching { NotificationManagerCompat.from(context.applicationContext).cancel(NOTIF_ID) }
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Status timer tidur pemutaran Alhan"
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }
}

/** Menerima aksi "Matikan timer" dari notifikasi timer tidur. */
class MusicSleepTimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != MusicSleepNotifier.ACTION_CANCEL_SLEEP) return
        val listener = MusicSleepNotifier.onCancel
        if (listener != null) {
            listener.invoke()
        } else {
            MusicSleepNotifier.cancel(context)
        }
    }
}
