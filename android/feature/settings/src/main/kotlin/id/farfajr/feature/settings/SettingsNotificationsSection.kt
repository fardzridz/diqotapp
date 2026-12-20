package id.farfajr.feature.settings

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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrChoice
import id.farfajr.core.designsystem.components.FarFajrIconTile
import id.farfajr.core.designsystem.components.FarFajrInsetDivider
import id.farfajr.core.designsystem.components.FarFajrSingleChoiceSheet
import id.farfajr.core.designsystem.components.FarFajrTag
import id.farfajr.core.preferences.NotifiablePrayer
import id.farfajr.core.preferences.PrayerNotificationMode
import id.farfajr.core.preferences.PrayerNotificationSettings

@Composable
internal fun SettingsNotificationsSection(
    notifications: PrayerNotificationSettings,
    onUpdateNotifications: (PrayerNotificationSettings) -> Unit,
) {
    val colors = FarFajrTheme.colors
    var message by remember { mutableStateOf<UiMessage?>(null) }
    var editingPrayer by remember { mutableStateOf<NotifiablePrayer?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md)) {
        Text(
            text = "Aktif: ${notifications.activeCount()} dari ${NotifiablePrayer.entries.size} waktu. Ketuk waktu untuk memilih mode.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = FarFajrSpacing.CardPadding),
        )
        FarFajrCard(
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
                        .padding(horizontal = FarFajrSpacing.Lg, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FarFajrIconTile(
                        icon = if (mode == PrayerNotificationMode.Sound) FarFajrIcons.Bell else FarFajrIcons.Clock,
                        size = 30.dp,
                    )
                    Spacer(Modifier.width(FarFajrSpacing.Md))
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
                    Spacer(Modifier.width(FarFajrSpacing.Sm))
                    FarFajrTag(
                        text = mode.label,
                        icon = if (mode == PrayerNotificationMode.Sound) FarFajrIcons.Bell else null,
                        containerColor = if (mode == PrayerNotificationMode.Off) colors.surfaceMuted else colors.surface,
                        contentColor = colors.textSecondary,
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = FarFajrIcons.ChevronRight,
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (index < NotifiablePrayer.entries.lastIndex) {
                    FarFajrInsetDivider(start = 58.dp, end = FarFajrSpacing.Lg)
                }
            }
        }
        FarFajrCard(
            color = colors.surfaceMuted,
            elevated = false,
            shape = RoundedCornerShape(FarFajrRadius.Card),
            contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Xs),
        ) {
            Text(
                text = "Fase 1C: suara memakai alarm sistem sebagai placeholder. Aset adzan/tarhim resmi menyusul setelah lisensi jelas. Imsak default Mati.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        message?.let { MessageLine(it, modifier = Modifier.padding(horizontal = FarFajrSpacing.CardPadding)) }
    }

    val currentEditing = editingPrayer
    if (currentEditing != null) {
        FarFajrSingleChoiceSheet(
            title = "Notifikasi ${currentEditing.label}",
            subtitle = if (currentEditing == NotifiablePrayer.Dhuhr) {
                "Hari Jumat memakai label Jumat."
            } else {
                "Pilih mode notifikasi untuk waktu ini."
            },
            options = PrayerNotificationMode.entries.map { mode ->
                FarFajrChoice(mode, mode.label, notificationModeDescription(mode))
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
    PrayerNotificationMode.Sound -> "Notifikasi muncul dengan suara alarm (masih placeholder)."
}
