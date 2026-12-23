package id.far.diqot.platform.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * AppWidgetProvider untuk widget "Jadwal Sholat".
 * Memperbarui tampilan saat widget ditambah/di-update, saat waktu sholat berikutnya tiba
 * (alarm internal), saat boot, perubahan waktu/zona, dan saat pengaturan aplikasi berubah.
 */
class PrayerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        runInBackground(context) { PrayerWidgetUpdater.updateWidgets(context, appWidgetIds) }
    }

    override fun onEnabled(context: Context) {
        runInBackground(context) { PrayerWidgetUpdater.updateAll(context) }
    }

    override fun onDisabled(context: Context) {
        PrayerWidgetUpdater.cancelRefresh(context.applicationContext)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action in REFRESH_ACTIONS) {
            runInBackground(context) { PrayerWidgetUpdater.updateAll(context) }
        }
    }

    private fun runInBackground(context: Context, block: suspend () -> Unit) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                runCatching { block() }
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }

    private companion object {
        val REFRESH_ACTIONS = setOf(
            PrayerWidgetUpdater.ACTION_REFRESH,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        )
    }
}
