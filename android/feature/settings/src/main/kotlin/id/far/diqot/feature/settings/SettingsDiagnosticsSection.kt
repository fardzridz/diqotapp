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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotIconTileSize
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotIconTile
import id.far.diqot.core.designsystem.components.DiqotPrimaryButton
import id.far.diqot.core.designsystem.components.DiqotTextButton
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.platform.notification.AdzanNotifier

@Composable
internal fun SettingsDiagnosticsSection() {
    val colors = DiqotTheme.colors
    val context = LocalContext.current
    var message by remember { mutableStateOf<UiMessage?>(null) }
    var diagnosticsRefresh by remember { mutableIntStateOf(0) }

    fun openAppDetails() {
        runCatching {
            context.startActivity(
                Intent(
                    AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                context.startActivity(
                    Intent(
                        AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:${context.packageName}"),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }.onFailure { openAppDetails() }
        } else {
            diagnosticsRefresh++
        }
    }

    fun openBatterySettings() {
        runCatching {
            context.startActivity(
                Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure { openAppDetails() }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        message = if (granted) {
            UiMessage("Izin notifikasi diberikan.", isError = false)
        } else {
            UiMessage("Izin notifikasi ditolak. Notifikasi adzan tidak akan muncul.", isError = true)
        }
        diagnosticsRefresh++
    }

    fun requestNotificationPermissionOrTest(testAfterGrant: Boolean = false) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            message = UiMessage("Izinkan notifikasi terlebih dahulu, lalu tekan tes lagi.", isError = true)
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        if (!AdzanNotifier.areNotificationsEnabled(context)) {
            message = UiMessage("Notifikasi masih dimatikan di pengaturan aplikasi.", isError = true)
            openAppDetails()
            return
        }
        if (testAfterGrant) {
            val shown = AdzanNotifier.showTestNotification(context)
            message = if (shown) {
                UiMessage("Notifikasi tes dikirim. Suara memakai bunyi alarm sistem.", isError = false)
            } else {
                UiMessage("Notifikasi tes gagal dikirim.", isError = true)
            }
            diagnosticsRefresh++
        }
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
        SettingsSectionHeader(
            title = "Izin & diagnostik",
            subtitle = "Alarm exact dan notifikasi sangat dipengaruhi optimasi baterai serta kebijakan OEM.",
        )
        DiqotCard(
            contentPadding = PaddingValues(DiqotSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Lg),
        ) {
            DiagnosticRow(
                title = "Notifikasi",
                detail = if (notificationsEnabled) "Diizinkan" else "Belum diizinkan",
                ok = notificationsEnabled,
                actionLabel = if (!notificationsEnabled) "Izinkan" else null,
                onAction = { requestNotificationPermissionOrTest(testAfterGrant = false) },
            )
            DiagnosticRow(
                title = "Alarm exact",
                detail = if (exactAlarmAllowed) "Diizinkan" else "Belum diizinkan, memakai fallback tidak exact",
                ok = exactAlarmAllowed,
                actionLabel = if (!exactAlarmAllowed) "Buka pengaturan" else null,
                onAction = ::openExactAlarmSettings,
            )
            DiagnosticRow(
                title = "Optimasi baterai",
                detail = if (batteryUnrestricted) "Tidak dibatasi" else "Dioptimalkan, OEM dapat menunda alarm",
                ok = batteryUnrestricted,
                actionLabel = "Pengaturan baterai",
                onAction = ::openBatterySettings,
            )
            DiqotPrimaryButton(
                text = "Tes notifikasi adzan",
                icon = DiqotIcons.Bell,
                onClick = { requestNotificationPermissionOrTest(testAfterGrant = true) },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DiqotTextButton(
                    text = "Periksa ulang",
                    onClick = { diagnosticsRefresh++ },
                )
                DiqotTextButton(
                    text = "Info aplikasi",
                    onClick = ::openAppDetails,
                )
            }
            message?.let { MessageLine(it) }
            Text(
                text = "Jika notifikasi terlambat atau tidak muncul: izinkan notifikasi & alarm exact, lalu atur baterai ke Tidak dibatasi / Auto Start sesuai merek ponsel.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun DiagnosticRow(
    title: String,
    detail: String,
    ok: Boolean,
    actionLabel: String?,
    onAction: () -> Unit,
) {
    val colors = DiqotTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiqotIconTile(
            icon = if (ok) DiqotIcons.Check else DiqotIcons.Info,
            size = DiqotIconTileSize.Small,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = DiqotSpacing.Md, end = DiqotSpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = if (ok) colors.textSecondary else colors.error,
            )
        }
        if (actionLabel != null) {
            DiqotTonalButton(
                text = actionLabel,
                onClick = onAction,
                minHeight = 40.dp,
                horizontalPadding = DiqotSpacing.Md,
            )
        }
    }
}
