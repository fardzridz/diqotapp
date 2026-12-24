package id.far.diqot.feature.settings

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotPrimaryButton
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.preferences.PrayerNotificationSettings
import id.far.diqot.platform.notification.PrayerNotifier
import id.far.diqot.platform.prayeraudio.PrayerAudioService

/** Pengaturan → Diagnostik: status izin penting + tes notifikasi & audio peringatan sholat. */
@Composable
internal fun SettingsDiagnosticsSection(notifications: PrayerNotificationSettings) {
    val colors = DiqotTheme.colors
    val context = LocalContext.current
    var message by remember { mutableStateOf<UiMessage?>(null) }
    var diagnosticsRefresh by remember { mutableIntStateOf(0) }
    var pendingTestAction by remember { mutableStateOf<TestAction?>(null) }

    // Segarkan status izin setiap kali kembali dari halaman pengaturan sistem.
    LifecycleResumeEffect(Unit) {
        diagnosticsRefresh++
        onPauseOrDispose { }
    }

    fun openAppDetails() {
        runCatching {
            context.startActivity(
                Intent(
                    AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun openNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            Intent(
                AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}"),
            )
        }
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { openAppDetails() }
    }

    fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                context.startActivity(
                    Intent(
                        AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:${context.packageName}"),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }.onFailure { openAppDetails() }
        }
    }

    fun openBatterySettings() {
        runCatching {
            context.startActivity(
                Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure { openAppDetails() }
    }

    fun hasNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun performTest(action: TestAction) {
        when (action) {
            TestAction.VISUAL -> {
                val shown = PrayerNotifier.showTestVisual(
                    context = context,
                    vibrateEnabled = notifications.vibrateEnabled,
                )
                message = if (shown) {
                    UiMessage("Notifikasi hening dikirim.", isError = false)
                } else {
                    UiMessage("Notifikasi tes gagal.", isError = true)
                }
            }

            TestAction.CHIME -> {
                val started = runCatching {
                    PrayerAudioService.playChime(
                        context = context,
                        label = "Tes",
                        timeText = "",
                        locationName = "",
                        assetId = notifications.chimeId,
                        volumePercent = notifications.chimeVolume,
                        vibrateEnabled = notifications.vibrateEnabled,
                        isTest = true,
                        notificationId = PrayerNotifier.TEST_CHIME_ID,
                    )
                }.isSuccess
                message = if (started) {
                    UiMessage("Memutar tes notif singkat. Hentikan dari notifikasi.", isError = false)
                } else {
                    UiMessage("Gagal memulai audio tes.", isError = true)
                }
            }

            TestAction.ADHAN -> {
                val started = runCatching {
                    PrayerAudioService.playAdhan(
                        context = context,
                        label = "Tes",
                        timeText = "",
                        locationName = "",
                        assetId = notifications.adhanRegulerId,
                        isSubuh = false,
                        volumePercent = notifications.adhanVolume,
                        vibrateEnabled = notifications.vibrateEnabled,
                        isTest = true,
                        notificationId = PrayerNotifier.TEST_ADHAN_ID,
                    )
                }.isSuccess
                message = if (started) {
                    UiMessage("Memutar tes azan. Hentikan dari notifikasi.", isError = false)
                } else {
                    UiMessage("Gagal memulai audio tes.", isError = true)
                }
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        diagnosticsRefresh++
        val action = pendingTestAction
        pendingTestAction = null
        if (granted) {
            if (action != null) {
                performTest(action)
            } else {
                message = UiMessage("Izin notifikasi diberikan.", isError = false)
            }
        } else {
            message = UiMessage("Izin notifikasi ditolak.", isError = true)
        }
    }

    fun requestNotification() {
        if (!hasNotificationPermission()) {
            pendingTestAction = null
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        if (!PrayerNotifier.areNotificationsEnabled(context)) {
            message = UiMessage("Notifikasi dimatikan di pengaturan aplikasi.", isError = true)
            openNotificationSettings()
        }
    }

    fun runTest(action: TestAction) {
        if (!hasNotificationPermission()) {
            pendingTestAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        if (!PrayerNotifier.areNotificationsEnabled(context)) {
            message = UiMessage("Notifikasi dimatikan di pengaturan aplikasi.", isError = true)
            openNotificationSettings()
            return
        }
        performTest(action)
    }

    val notificationsEnabled = remember(diagnosticsRefresh) {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val exactAlarmAllowed = remember(diagnosticsRefresh) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() ?: false
        } else {
            true
        }
    }
    val batteryUnrestricted = remember(diagnosticsRefresh) {
        context.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(context.packageName) ?: false
    }

    Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md)) {
        SettingsSectionHeader(title = "Izin")
        SettingsGroupCard {
            SettingsNavRow(
                icon = DiqotIcons.Bell,
                title = "Notifikasi",
                subtitle = if (notificationsEnabled) "Diizinkan" else "Belum diizinkan",
                trailingText = if (notificationsEnabled) null else "Izinkan",
                onClick = {
                    if (!notificationsEnabled || !hasNotificationPermission()) {
                        requestNotification()
                    } else {
                        openNotificationSettings()
                    }
                },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = DiqotIcons.Clock,
                title = "Alarm tepat waktu",
                subtitle = if (exactAlarmAllowed) "Diizinkan" else "Belum diizinkan",
                trailingText = if (exactAlarmAllowed) null else "Buka",
                onClick = ::openExactAlarmSettings,
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = DiqotIcons.Shield,
                title = "Optimasi baterai",
                subtitle = if (batteryUnrestricted) "Tidak dibatasi" else "Dioptimalkan",
                trailingText = if (batteryUnrestricted) null else "Atur",
                onClick = ::openBatterySettings,
            )
        }

        SettingsSectionHeader(title = "Tes audio & notifikasi")
        Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm)) {
            DiqotTonalButton(
                text = "Tes hening",
                icon = DiqotIcons.Bell,
                onClick = { runTest(TestAction.VISUAL) },
                modifier = Modifier.fillMaxWidth(),
            )
            DiqotTonalButton(
                text = "Tes notif singkat",
                icon = DiqotIcons.Music,
                onClick = { runTest(TestAction.CHIME) },
                modifier = Modifier.fillMaxWidth(),
            )
            DiqotPrimaryButton(
                text = "Tes azan",
                icon = DiqotIcons.Play,
                onClick = { runTest(TestAction.ADHAN) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        message?.let { MessageLine(it, modifier = Modifier.padding(horizontal = DiqotSpacing.CardPadding)) }
        Text(
            text = "Tes memakai suara, volume, dan getar dari Pengaturan → Notifikasi & Adzan. " +
                "Notifikasi terlambat? Izinkan notifikasi & alarm, lalu atur baterai ke Tidak dibatasi.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
            modifier = Modifier.padding(horizontal = DiqotSpacing.CardPadding),
        )
    }
}

private enum class TestAction {
    VISUAL,
    CHIME,
    ADHAN,
}
