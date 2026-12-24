package id.far.diqot.platform.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import id.far.diqot.core.common.prayerLabel
import id.far.diqot.core.preferences.NotifiablePrayer
import id.far.diqot.core.preferences.PrayerAlertMode
import id.far.diqot.core.preferences.SettingsRepository
import id.far.diqot.platform.notification.PrayerNotifier
import id.far.diqot.platform.prayeraudio.PrayerAudioService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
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
        val rustDisplayTime = intent.getStringExtra(EXTRA_DISPLAY_TIME).orEmpty()

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = runCatching { SettingsRepository(appContext).current() }.getOrNull()
                if (settings != null) {
                    val mode = settings.notifications.effectiveModeFor(prayer, preAdhan = preAdhan)
                    val nowSeconds = System.currentTimeMillis() / 1000L
                    val preAdhanMinutes = settings.general.preAdhanMinutes
                    val scheduledEpoch = if (preAdhan) epochSeconds - preAdhanMinutes * 60L else epochSeconds
                    // Abaikan alarm basi (mis. sisa setelah perubahan zona waktu) > 15 menit.
                    val isFresh = scheduledEpoch <= 0L || abs(nowSeconds - scheduledEpoch) <= 900L
                    val preAdhanStillEnabled = !preAdhan || settings.general.preAdhanReminder
                    if (isFresh && preAdhanStillEnabled && mode != PrayerAlertMode.OFF) {
                        val zone = runCatching { ZoneId.of(settings.location.timezone) }
                            .getOrElse { ZoneId.systemDefault() }
                        val instant = Instant.ofEpochSecond(if (epochSeconds > 0L) epochSeconds else nowSeconds)
                        val zoned = instant.atZone(zone)
                        val isFriday = zoned.dayOfWeek == DayOfWeek.FRIDAY
                        val label = prayerLabel(prayer.toPrayerSlotKey(), isFriday)
                        // Utamakan jam tampilan dari Rust (sudah mengikuti standar waktu & format 12/24 jam).
                        val timeText = rustDisplayTime.ifBlank {
                            zoned.format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))
                        }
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
                        }
                        val notificationId = notificationIdFor(prayer) +
                            if (preAdhan) NOTIFICATION_ID_PRE_ADHAN_OFFSET else 0
                        val notifications = settings.notifications
                        val scheduledMode = mode
                        var audioFallback = false
                        when (scheduledMode) {
                            PrayerAlertMode.OFF -> Unit
                            PrayerAlertMode.VISUAL -> {
                                PrayerNotifier.showVisual(
                                    context = appContext,
                                    notificationId = notificationId,
                                    title = title,
                                    text = text,
                                    vibrateEnabled = notifications.vibrateEnabled,
                                )
                            }

                            PrayerAlertMode.CHIME -> {
                                audioFallback = !startAudio {
                                    PrayerAudioService.playChime(
                                        context = appContext,
                                        label = label,
                                        timeText = timeText,
                                        locationName = settings.location.name,
                                        assetId = notifications.chimeId,
                                        volumePercent = notifications.chimeVolume,
                                        vibrateEnabled = notifications.vibrateEnabled,
                                        notificationId = notificationId,
                                        reminderTitle = title,
                                        reminderText = text,
                                    )
                                }
                                if (audioFallback) {
                                    PrayerNotifier.showVisual(
                                        context = appContext,
                                        notificationId = notificationId,
                                        title = title,
                                        text = text,
                                        vibrateEnabled = notifications.vibrateEnabled,
                                    )
                                }
                            }

                            PrayerAlertMode.ADHAN -> {
                                val isSubuh = prayer == NotifiablePrayer.Fajr
                                audioFallback = !startAudio {
                                    PrayerAudioService.playAdhan(
                                        context = appContext,
                                        label = label,
                                        timeText = timeText,
                                        locationName = settings.location.name,
                                        assetId = if (isSubuh) {
                                            notifications.adhanSubuhId
                                        } else {
                                            notifications.adhanRegulerId
                                        },
                                        isSubuh = isSubuh,
                                        volumePercent = notifications.adhanVolume,
                                        vibrateEnabled = notifications.vibrateEnabled,
                                        notificationId = notificationId,
                                        reminderTitle = title,
                                        reminderText = text,
                                    )
                                }
                                if (audioFallback) {
                                    PrayerNotifier.showVisual(
                                        context = appContext,
                                        notificationId = notificationId,
                                        title = title,
                                        text = text,
                                        vibrateEnabled = notifications.vibrateEnabled,
                                    )
                                }
                            }
                        }
                        // Isyarat lokal untuk pemutar/UI yang sedang aktif.
                        appContext.sendBroadcast(
                            Intent("${appContext.packageName}.PRAYER_ALARM")
                                .setPackage(appContext.packageName)
                                .putExtra("prayer", prayer.name)
                                .putExtra("reminder", preAdhan)
                                .putExtra("mode", scheduledMode.name)
                                .putExtra("audioFallback", audioFallback),
                        )
                    }
                }
            } catch (_: Throwable) {
                // Abaikan kegagalan notifikasi; alarm berikutnya tetap dijadwalkan ulang di finally.
            } finally {
                runCatching { PrayerAlarmScheduler(appContext).rescheduleAll() }
                runCatching { pendingResult.finish() }
            }
        }
    }

    private inline fun startAudio(block: () -> Unit): Boolean = try {
        block()
        true
    } catch (error: Exception) {
        // Termasuk ForegroundServiceStartNotAllowedException (IllegalStateException) / SecurityException.
        Log.w("PrayerAlarm", "Gagal memulai pemutaran audio peringatan", error)
        false
    }
}
