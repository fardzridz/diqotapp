package id.far.diqot.platform.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat

/** Menangani aksi Tutup/hapus notifikasi visual peringatan sholat. */
class PrayerNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != PrayerNotifier.ACTION_DISMISS_NOTIFICATION) return
        val notificationId = intent.getIntExtra(PrayerNotifier.EXTRA_NOTIFICATION_ID, -1)
        if (notificationId == -1) return
        runCatching { NotificationManagerCompat.from(context).cancel(notificationId) }
    }
}
