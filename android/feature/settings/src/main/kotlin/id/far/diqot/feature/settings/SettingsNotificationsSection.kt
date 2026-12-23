package id.far.diqot.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotIconTileSize
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotChoice
import id.far.diqot.core.designsystem.components.DiqotIconTile
import id.far.diqot.core.designsystem.components.DiqotInsetDivider
import id.far.diqot.core.designsystem.components.DiqotSingleChoiceSheet
import id.far.diqot.core.designsystem.components.DiqotTag
import id.far.diqot.core.preferences.NotifiablePrayer
import id.far.diqot.core.preferences.PrayerNotificationMode
import id.far.diqot.core.preferences.PrayerNotificationSettings

@Composable
internal fun SettingsNotificationsSection(
    notifications: PrayerNotificationSettings,
    onUpdateNotifications: (PrayerNotificationSettings) -> Unit,
) {
    val colors = DiqotTheme.colors
    var message by remember { mutableStateOf<UiMessage?>(null) }
    var editingPrayer by remember { mutableStateOf<NotifiablePrayer?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md)) {
        Text(
            text = "Aktif: ${notifications.activeCount()} dari ${NotifiablePrayer.entries.size} waktu. Ketuk waktu untuk memilih mode.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = DiqotSpacing.CardPadding),
        )
        DiqotCard(
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            NotifiablePrayer.entries.forEachIndexed { index, prayer ->
                val mode = notifications.modeFor(prayer)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .clickable(role = Role.Button) { editingPrayer = prayer }
                        .padding(horizontal = DiqotSpacing.Lg, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DiqotIconTile(
                        icon = if (mode == PrayerNotificationMode.Sound) DiqotIcons.Bell else DiqotIcons.Clock,
                        size = DiqotIconTileSize.Small,
                    )
                    Spacer(Modifier.width(DiqotSpacing.Md))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = prayer.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = if (prayer == NotifiablePrayer.Dhuhr) {
                                "Hari Jumat memakai label Jumat"
                            } else {
                                "Ketuk untuk ubah mode"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(DiqotSpacing.Sm))
                    DiqotTag(
                        text = mode.label,
                        icon = if (mode == PrayerNotificationMode.Sound) DiqotIcons.Bell else null,
                        containerColor = if (mode == PrayerNotificationMode.Off) colors.surfaceMuted else colors.surface,
                        contentColor = colors.textSecondary,
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = DiqotIcons.ChevronRight,
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (index < NotifiablePrayer.entries.lastIndex) {
                    DiqotInsetDivider(start = 60.dp, end = DiqotSpacing.Lg)
                }
            }
        }
        DiqotCard(
            color = colors.surfaceMuted,
            elevated = false,
            shape = DiqotShapes.Card,
            contentPadding = PaddingValues(DiqotSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Xs),
        ) {
            Text(
                text = "Suara saat ini memakai bunyi alarm sistem; rekaman adzan/tarhim resmi menyusul setelah lisensi jelas. Imsak default Mati.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        message?.let { MessageLine(it, modifier = Modifier.padding(horizontal = DiqotSpacing.CardPadding)) }
    }

    val currentEditing = editingPrayer
    if (currentEditing != null) {
        DiqotSingleChoiceSheet(
            title = "Notifikasi ${currentEditing.label}",
            subtitle = if (currentEditing == NotifiablePrayer.Dhuhr) {
                "Hari Jumat memakai label Jumat."
            } else {
                "Pilih mode notifikasi untuk waktu ini."
            },
            options = PrayerNotificationMode.entries.map { mode ->
                DiqotChoice(mode, mode.label, notificationModeDescription(mode))
            },
            selected = notifications.modeFor(currentEditing),
            onSelect = { mode ->
                onUpdateNotifications(notifications.withMode(currentEditing, mode))
                message = UiMessage("Notifikasi ${currentEditing.label}: ${mode.label}.", isError = false)
            },
            onDismiss = { editingPrayer = null },
        )
    }
}

private fun notificationModeDescription(mode: PrayerNotificationMode): String = when (mode) {
    PrayerNotificationMode.Off -> "Tidak ada notifikasi untuk waktu ini."
    PrayerNotificationMode.Silent -> "Notifikasi muncul tanpa suara dan tanpa getar."
    PrayerNotificationMode.Vibrate -> "Notifikasi muncul dengan getaran."
    PrayerNotificationMode.Sound -> "Notifikasi muncul dengan bunyi alarm sistem."
}
