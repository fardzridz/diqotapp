package id.far.diqot.platform.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AdzanActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AdzanNotifier.ACTION_STOP_ADZAN) return
        val notificationId = intent.getIntExtra(AdzanNotifier.EXTRA_NOTIFICATION_ID, -1)
        if (notificationId != -1) {
            AdzanNotifier.cancel(context, notificationId)
        }
    }
}
