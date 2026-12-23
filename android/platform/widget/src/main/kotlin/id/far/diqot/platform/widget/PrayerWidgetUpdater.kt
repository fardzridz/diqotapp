package id.far.diqot.platform.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import id.far.diqot.core.nativebridge.PrayerSlotKey

/**
 * Memperbarui semua instance widget Jadwal Sholat dan menjadwalkan penyegaran berikutnya
 * tepat setelah waktu sholat berikutnya lewat AlarmManager (tanpa perlu izin exact alarm).
 */
object PrayerWidgetUpdater {
    internal const val ACTION_REFRESH = "id.far.diqot.platform.widget.action.REFRESH"
    private const val REQUEST_CODE_REFRESH = 4100

    suspend fun updateAll(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(appContext, PrayerWidgetProvider::class.java))
        if (ids.isEmpty()) return
        updateWidgets(appContext, ids)
    }

    suspend fun updateWidgets(context: Context, widgetIds: IntArray) {
        val appContext = context.applicationContext
        if (widgetIds.isEmpty()) return
        val manager = AppWidgetManager.getInstance(appContext) ?: return
        val snapshot = PrayerWidgetData.load(appContext) ?: return
        val views = buildRemoteViews(appContext, snapshot)
        widgetIds.forEach { widgetId -> manager.updateAppWidget(widgetId, views) }
        scheduleRefresh(appContext, snapshot.nextRefreshEpochSeconds)
    }

    /**
     * Jadwalkan pembaruan widget pada waktu [refreshAtEpochSeconds]: waktu sholat berikutnya
     * atau tengah malam (zona jadwal/tanggal), mana yang lebih dulu.
     */
    fun scheduleRefresh(context: Context, refreshAtEpochSeconds: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerAtMillis = refreshAtEpochSeconds * 1000L
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                refreshPendingIntent(context),
            )
        }
    }

    fun cancelRefresh(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(refreshPendingIntent(context))
    }

    private fun refreshPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, PrayerWidgetProvider::class.java).apply {
            action = ACTION_REFRESH
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_REFRESH,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun buildRemoteViews(context: Context, snapshot: PrayerWidgetSnapshot): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_prayer_schedule)
        val textPrimary = context.getColor(R.color.widget_text_primary)
        val textTertiary = context.getColor(R.color.widget_text_tertiary)
        val accent = context.getColor(R.color.widget_lime)

        views.setTextViewText(R.id.widget_location, snapshot.locationName)
        if (snapshot.hijriDateLabel != null) {
            views.setTextViewText(R.id.widget_hijri, snapshot.hijriDateLabel)
        } else {
            views.setViewVisibility(R.id.widget_hijri, View.GONE)
        }
        views.setTextViewText(R.id.widget_next_name, snapshot.nextPrayerName)
        views.setTextViewText(R.id.widget_next_time, snapshot.nextPrayerTime)

        val remainingMillis = (snapshot.nextPrayerEpochSeconds * 1000L - System.currentTimeMillis()).coerceAtLeast(0L)
        views.setChronometer(
            R.id.widget_countdown,
            SystemClock.elapsedRealtime() + remainingMillis,
            "%s lagi",
            true,
        )
        views.setChronometerCountDown(R.id.widget_countdown, true)
        views.setProgressBar(R.id.widget_progress, 100, snapshot.progressPercent, false)

        snapshot.prayers.forEach { row ->
            val (labelId, timeId) = idsFor(row.key)
            views.setTextViewText(labelId, row.label)
            views.setTextViewText(timeId, row.timeText)
            views.setTextColor(labelId, if (row.isNext) accent else textTertiary)
            views.setTextColor(timeId, if (row.isNext) accent else textPrimary)
        }

        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launchIntent ->
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
        }
        return views
    }

    private fun idsFor(key: PrayerSlotKey): Pair<Int, Int> = when (key) {
        PrayerSlotKey.Fajr -> R.id.widget_label_fajr to R.id.widget_time_fajr
        PrayerSlotKey.Dhuhr -> R.id.widget_label_dhuhr to R.id.widget_time_dhuhr
        PrayerSlotKey.Asr -> R.id.widget_label_asr to R.id.widget_time_asr
        PrayerSlotKey.Maghrib -> R.id.widget_label_maghrib to R.id.widget_time_maghrib
        PrayerSlotKey.Isha -> R.id.widget_label_isha to R.id.widget_time_isha
        else -> R.id.widget_label_fajr to R.id.widget_time_fajr
    }
}
