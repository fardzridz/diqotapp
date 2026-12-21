package id.farfajr.platform.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import id.farfajr.core.preferences.NotifiablePrayer
import id.farfajr.core.preferences.PrayerNotificationMode
import id.farfajr.core.preferences.SettingsRepository
import id.farfajr.platform.notification.AdzanNotifier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_PRAYER_ALARM) return
        val prayerName = intent.getStringExtra(EXTRA_PRAYER) ?: return
        val prayer = runCatching { NotifiablePrayer.valueOf(prayerName) }.getOrNull() ?: return
        val epochSeconds = intent.getLongExtra(EXTRA_EPOCH_SECONDS, 0L)
        val preAdhan = intent.getBooleanExtra(EXTRA_PRE_ADHAN, false)

        val pendingResult = goAsync()
        try {
            val repository = SettingsRepository(context)
            val settings = runCatching {
                runBlocking { repository.settingsFlow.first() }
            }.getOrNull()

            if (settings != null) {
                val mode = settings.notifications.modeFor(prayer)
                val nowSeconds = System.currentTimeMillis() / 1000L
                val preAdhanMinutes = settings.general.preAdhanMinutes
                val scheduledEpoch = if (preAdhan) epochSeconds - preAdhanMinutes * 60L else epochSeconds
                // Abaikan alarm basi (mis. sisa setelah perubahan zona waktu) > 15 menit.
                val isFresh = scheduledEpoch <= 0L || abs(nowSeconds - scheduledEpoch) <= 900L
                val preAdhanStillEnabled = !preAdhan || settings.general.preAdhanReminder
                if (isFresh && preAdhanStillEnabled && mode != PrayerNotificationMode.Off) {
                    val zone = runCatching { ZoneId.of(settings.location.timezone) }
                        .getOrElse { ZoneId.systemDefault() }
                    val instant = Instant.ofEpochSecond(if (epochSeconds > 0L) epochSeconds else nowSeconds)
                    val zoned = instant.atZone(zone)
                    val isFriday = zoned.dayOfWeek == DayOfWeek.FRIDAY
                    val label = if (isFriday && prayer == NotifiablePrayer.Dhuhr) "Jumat" else prayer.label
                    val timeText = zoned.format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))
                    val title = when {
                        preAdhan -> "Sebentar lagi $label"
                        prayer == NotifiablePrayer.Imsak -> "Waktu Imsak telah tiba"
                        else -> "Waktu $label telah tiba"
                    }
                    val text = buildString {
                        if (preAdhan) {
                            append("$preAdhanMinutes menit menuju $label")
                        } else {
                            append("Jadwal ${settings.location.name}")
                        }
                        append(" · ")
                        append(timeText)
                        append(". Ketuk Hentikan untuk menutup notifikasi.")
                    }
                    AdzanNotifier.showPrayerNotification(
                        context = context,
                        notificationId = notificationIdFor(prayer) +
                            if (preAdhan) NOTIFICATION_ID_PRE_ADHAN_OFFSET else 0,
                        title = title,
                        text = text,
                        mode = mode,
                    )
                }
            }
            runCatching { PrayerAlarmScheduler(context).rescheduleAll() }
        } catch (_: Throwable) {
            runCatching { PrayerAlarmScheduler(context).rescheduleAll() }
        } finally {
            pendingResult.finish()
        }
    }
}
