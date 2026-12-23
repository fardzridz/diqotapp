package id.far.diqot.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotChoice
import id.far.diqot.core.designsystem.components.DiqotSingleChoiceSheet
import id.far.diqot.core.preferences.GeneralSettings
import id.far.diqot.core.preferences.NotifiablePrayer
import id.far.diqot.core.preferences.PrayerNotificationMode
import id.far.diqot.core.preferences.PrayerNotificationSettings
import androidx.compose.foundation.layout.padding

@Composable
internal fun SettingsNotificationsSection(
    notifications: PrayerNotificationSettings,
    general: GeneralSettings,
    onUpdateNotifications: (PrayerNotificationSettings) -> Unit,
    onUpdateGeneral: (GeneralSettings) -> Unit,
) {
    val colors = DiqotTheme.colors
    var editingPrayer by remember { mutableStateOf<NotifiablePrayer?>(null) }
    var showMinutesSheet by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md)) {
        SettingsSectionHeader(title = "Mode per waktu")
        SettingsGroupCard {
            NotifiablePrayer.entries.forEachIndexed { index, prayer ->
                val mode = notifications.modeFor(prayer)
                SettingsNavRow(
                    icon = if (mode == PrayerNotificationMode.Sound) DiqotIcons.Bell else DiqotIcons.Clock,
                    title = prayer.label,
                    trailingText = mode.label,
                    onClick = { editingPrayer = prayer },
                )
                if (index < NotifiablePrayer.entries.lastIndex) SettingsGroupDivider()
            }
        }

        SettingsSectionHeader(title = "Pengingat")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = DiqotIcons.Bell,
                title = "Pengingat sebelum adzan",
                subtitle = if (general.preAdhanReminder) "Sebelum Subuh–Isya" else null,
                checked = general.preAdhanReminder,
                onCheckedChange = { onUpdateGeneral(general.copy(preAdhanReminder = it)) },
            )
            if (general.preAdhanReminder) {
                SettingsGroupDivider()
                SettingsNavRow(
                    icon = DiqotIcons.Clock,
                    title = "Jarak pengingat",
                    trailingText = "${general.preAdhanMinutes} menit",
                    onClick = { showMinutesSheet = true },
                )
            }
        }

        Text(
            text = "Suara notifikasi memakai alarm sistem.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
            modifier = Modifier.padding(horizontal = DiqotSpacing.CardPadding),
        )
    }

    editingPrayer?.let { prayer ->
        DiqotSingleChoiceSheet(
            title = "Notifikasi ${prayer.label}",
            options = PrayerNotificationMode.entries.map { mode ->
                DiqotChoice(mode, mode.label, notificationModeDescription(mode))
            },
            selected = notifications.modeFor(prayer),
            onSelect = { mode -> onUpdateNotifications(notifications.withMode(prayer, mode)) },
            onDismiss = { editingPrayer = null },
        )
    }

    if (showMinutesSheet) {
        DiqotSingleChoiceSheet(
            title = "Jarak pengingat",
            options = GeneralSettings.PRE_ADHAN_MINUTE_OPTIONS.map { minutes -> DiqotChoice(minutes, "$minutes menit") },
            selected = general.preAdhanMinutes,
            onSelect = { minutes -> onUpdateGeneral(general.copy(preAdhanMinutes = minutes)) },
            onDismiss = { showMinutesSheet = false },
        )
    }
}

private fun notificationModeDescription(mode: PrayerNotificationMode): String = when (mode) {
    PrayerNotificationMode.Off -> "Tidak ada notifikasi"
    PrayerNotificationMode.Silent -> "Tanpa suara & getar"
    PrayerNotificationMode.Vibrate -> "Getar saja"
    PrayerNotificationMode.Sound -> "Bunyi alarm sistem"
}
