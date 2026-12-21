package id.farfajr.platform.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import id.farfajr.core.nativebridge.PrayerCalculationConfig
import id.farfajr.core.nativebridge.PrayerIhtiyatiConfig
import id.farfajr.core.nativebridge.PrayerLocation
import id.farfajr.core.nativebridge.PrayerNativeBridge
import id.farfajr.core.nativebridge.PrayerSlotKey
import id.farfajr.core.nativebridge.PrayerTimeStandard
import id.farfajr.core.preferences.NotifiablePrayer
import id.farfajr.core.preferences.PrayerNotificationMode
import id.farfajr.core.preferences.SettingsRepository
import id.farfajr.core.preferences.UserSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.ZoneId

internal const val ACTION_PRAYER_ALARM = "id.farfajr.platform.alarm.action.PRAYER_ALARM"
internal const val EXTRA_PRAYER = "prayer"
internal const val EXTRA_EPOCH_SECONDS = "epoch_seconds"
internal const val EXTRA_PRE_ADHAN = "pre_adhan"
internal const val EXTRA_PRE_ADHAN_MINUTES = "pre_adhan_minutes"
private const val REQUEST_CODE_BASE = 2100
private const val REQUEST_CODE_PRE_ADHAN_OFFSET = 100
private const val NOTIFICATION_ID_BASE = 1000
internal const val NOTIFICATION_ID_PRE_ADHAN_OFFSET = 50

internal fun NotifiablePrayer.toPrayerSlotKey(): PrayerSlotKey = when (this) {
    NotifiablePrayer.Imsak -> PrayerSlotKey.Imsak
    NotifiablePrayer.Fajr -> PrayerSlotKey.Fajr
    NotifiablePrayer.Dhuhr -> PrayerSlotKey.Dhuhr
    NotifiablePrayer.Asr -> PrayerSlotKey.Asr
    NotifiablePrayer.Maghrib -> PrayerSlotKey.Maghrib
    NotifiablePrayer.Isha -> PrayerSlotKey.Isha
}

internal fun notificationIdFor(prayer: NotifiablePrayer): Int = NOTIFICATION_ID_BASE + prayer.ordinal

class PrayerAlarmScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val repository = SettingsRepository(appContext)
    private val alarmManager: AlarmManager? =
        appContext.getSystemService(AlarmManager::class.java)

    fun canScheduleExactAlarms(): Boolean {
        val manager = alarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    /**
     * Jadwalkan ulang alarm untuk semua waktu sholat yang aktif (mode != Off).
     * Menghitung jadwal hari ini & besok lewat Rust core, lalu memilih kemunculan berikutnya.
     */
    fun rescheduleAll() {
        val manager = alarmManager ?: return
        val settings = runCatching {
            runBlocking { repository.settingsFlow.first() }
        }.getOrNull() ?: return

        val exactAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager.canScheduleExactAlarms()
        } else {
            true
        }

        val location = PrayerLocation(
            name = settings.location.name,
            latitude = settings.location.latitude,
            longitude = settings.location.longitude,
            elevationM = settings.location.elevationM,
            timezone = settings.location.timezone,
        )
        val config = settings.toCalculationConfig()
        val zone = runCatching { ZoneId.of(settings.location.timezone) }
            .getOrElse { ZoneId.systemDefault() }
        val today = LocalDate.now(zone)
        val days = listOf(today, today.plusDays(1)).mapNotNull { date ->
            PrayerNativeBridge.computeDay(
                location = location,
                dateLocal = date.toString(),
                config = config,
                standard = PrayerTimeStandard.LocalCivil,
            ).getOrNull()
        }
        val nowSeconds = System.currentTimeMillis() / 1000L

        for (prayer in NotifiablePrayer.entries) {
            // Selalu batalkan alarm lama (adzan & pengingat) dengan requestCode yang sama.
            manager.cancel(pendingIntent(prayer, 0L, preAdhan = false))
            manager.cancel(pendingIntent(prayer, 0L, preAdhan = true))

            val mode = settings.notifications.modeFor(prayer)
            if (mode == PrayerNotificationMode.Off) continue

            val slotKey = prayer.toPrayerSlotKey()
            val next = days.asSequence()
                .flatMap { it.slots.asSequence() }
                .filter { it.key == slotKey && it.epochSeconds > nowSeconds }
                .minByOrNull { it.epochSeconds }
                ?: continue

            scheduleAlarm(
                manager = manager,
                triggerAtMillis = next.epochSeconds * 1000L,
                pending = pendingIntent(prayer, next.epochSeconds, preAdhan = false),
                exactAllowed = exactAllowed,
            )

            val preAdhanMinutes = settings.general.preAdhanMinutes
            if (settings.general.preAdhanReminder && prayer != NotifiablePrayer.Imsak) {
                val preTriggerSeconds = next.epochSeconds - preAdhanMinutes * 60L
                if (preTriggerSeconds > nowSeconds + 5L) {
                    scheduleAlarm(
                        manager = manager,
                        triggerAtMillis = preTriggerSeconds * 1000L,
                        pending = pendingIntent(prayer, next.epochSeconds, preAdhan = true),
                        exactAllowed = exactAllowed,
                    )
                }
            }
        }
    }

    private fun scheduleAlarm(
        manager: AlarmManager,
        triggerAtMillis: Long,
        pending: PendingIntent,
        exactAllowed: Boolean,
    ) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !exactAllowed) {
                // Fallback bila izin exact alarm belum diberikan.
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        } catch (_: SecurityException) {
            runCatching {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }
    }

    private fun pendingIntent(
        prayer: NotifiablePrayer,
        epochSeconds: Long,
        preAdhan: Boolean = false,
    ): PendingIntent {
        val intent = Intent(appContext, PrayerAlarmReceiver::class.java).apply {
            action = ACTION_PRAYER_ALARM
            putExtra(EXTRA_PRAYER, prayer.name)
            putExtra(EXTRA_EPOCH_SECONDS, epochSeconds)
            putExtra(EXTRA_PRE_ADHAN, preAdhan)
        }
        val requestCode = REQUEST_CODE_BASE + prayer.ordinal +
            if (preAdhan) REQUEST_CODE_PRE_ADHAN_OFFSET else 0
        return PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

private fun UserSettings.toCalculationConfig(): PrayerCalculationConfig {
    return PrayerCalculationConfig(
        methodId = prayer.methodId,
        fajrAngle = prayer.fajrAngle,
        ishaAngle = prayer.ishaAngle,
        maghribAngle = prayer.maghribAngle,
        asrShadowFactor = prayer.asrShadowFactor,
        imsakMinutesBeforeFajr = prayer.imsakMinutesBeforeFajr,
        dhuhaMinutesAfterSunrise = prayer.dhuhaMinutesAfterSunrise,
        ihtiyati = PrayerIhtiyatiConfig(
            imsak = prayer.ihtiyati.imsak,
            fajr = prayer.ihtiyati.fajr,
            sunrise = prayer.ihtiyati.sunrise,
            dhuha = prayer.ihtiyati.dhuha,
            dhuhr = prayer.ihtiyati.dhuhr,
            asr = prayer.ihtiyati.asr,
            maghrib = prayer.ihtiyati.maghrib,
            isha = prayer.ihtiyati.isha,
        ),
        altitudeCorrection = prayer.altitudeCorrection,
    )
}
