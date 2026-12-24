package id.far.diqot.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIconTileSize
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotChoice
import id.far.diqot.core.designsystem.components.DiqotIconTile
import id.far.diqot.core.designsystem.components.DiqotSingleChoiceSheet
import id.far.diqot.core.designsystem.components.DiqotSlider
import id.far.diqot.core.preferences.GeneralSettings
import id.far.diqot.core.preferences.NotifiablePrayer
import id.far.diqot.core.preferences.PrayerAlertMode
import id.far.diqot.core.preferences.PrayerNotificationSettings
import id.far.diqot.platform.prayeraudio.PrayerAudioCatalog
import kotlin.math.roundToInt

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
    var showChimeSheet by remember { mutableStateOf(false) }
    var showAdhanSubuhSheet by remember { mutableStateOf(false) }
    var showAdhanRegulerSheet by remember { mutableStateOf(false) }

    fun update(transform: (PrayerNotificationSettings) -> PrayerNotificationSettings) {
        onUpdateNotifications(transform(notifications).sanitized())
    }

    Column(verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md)) {
        SettingsSectionHeader(title = "Mode per waktu")
        SettingsGroupCard {
            NotifiablePrayer.entries.forEachIndexed { index, prayer ->
                val mode = notifications.modeFor(prayer)
                SettingsNavRow(
                    icon = if (mode == PrayerAlertMode.CHIME || mode == PrayerAlertMode.ADHAN) {
                        DiqotIcons.Bell
                    } else {
                        DiqotIcons.Clock
                    },
                    title = prayer.label,
                    trailingText = mode.label,
                    onClick = { editingPrayer = prayer },
                )
                if (index < NotifiablePrayer.entries.lastIndex) SettingsGroupDivider()
            }
        }

        SettingsSectionHeader(title = "Suara & getar")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = DiqotIcons.Bell,
                title = "Getar saat notifikasi",
                subtitle = "Pola getar singkat",
                checked = notifications.vibrateEnabled,
                onCheckedChange = { enabled -> update { it.copy(vibrateEnabled = enabled) } },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = DiqotIcons.Music,
                title = "Suara notif singkat",
                trailingText = PrayerAudioCatalog.findChime(notifications.chimeId)?.title ?: "Default",
                onClick = { showChimeSheet = true },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = DiqotIcons.Play,
                title = "Azan Subuh",
                subtitle = PrayerAudioCatalog.findAdhanSubuh(notifications.adhanSubuhId)?.title ?: "Default",
                onClick = { showAdhanSubuhSheet = true },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = DiqotIcons.Play,
                title = "Azan Reguler",
                subtitle = PrayerAudioCatalog.findAdhanReguler(notifications.adhanRegulerId)?.title ?: "Default",
                onClick = { showAdhanRegulerSheet = true },
            )
            SettingsGroupDivider()
            VolumeSettingRow(
                icon = DiqotIcons.Music,
                title = "Volume notif singkat",
                value = notifications.chimeVolume,
                onValueChange = { volume -> update { it.copy(chimeVolume = volume) } },
            )
            SettingsGroupDivider()
            VolumeSettingRow(
                icon = DiqotIcons.Play,
                title = "Volume azan",
                value = notifications.adhanVolume,
                onValueChange = { volume -> update { it.copy(adhanVolume = volume) } },
            )
        }

        SettingsSectionHeader(title = "Pengingat")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = DiqotIcons.Bell,
                title = "Pengingat sebelum adzan",
                subtitle = if (general.preAdhanReminder) "Sebelum Subuh–Isya · maks. notif singkat" else null,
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
            text = "Hening tanpa suara; notif singkat memakai chime; azan penuh memutar rekaman azan.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
            modifier = Modifier.padding(horizontal = DiqotSpacing.CardPadding),
        )
    }

    editingPrayer?.let { prayer ->
        val options = PrayerAlertMode.entries.filter { mode ->
            !(prayer == NotifiablePrayer.Imsak && mode == PrayerAlertMode.ADHAN)
        }
        DiqotSingleChoiceSheet(
            title = "Notifikasi ${prayer.label}",
            subtitle = if (prayer == NotifiablePrayer.Imsak) "Imsak maksimal notif singkat." else null,
            options = options.map { mode ->
                DiqotChoice(mode, mode.label, prayerAlertModeDescription(mode))
            },
            selected = notifications.modeFor(prayer),
            onSelect = { mode -> update { it.withMode(prayer, mode) } },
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

    if (showChimeSheet) {
        DiqotSingleChoiceSheet(
            title = "Suara notif singkat",
            options = PrayerAudioCatalog.chimes.map { chime -> DiqotChoice(chime.id, chime.title) },
            selected = notifications.chimeId,
            onSelect = { id -> update { it.copy(chimeId = id) } },
            onDismiss = { showChimeSheet = false },
        )
    }

    if (showAdhanSubuhSheet) {
        DiqotSingleChoiceSheet(
            title = "Azan Subuh",
            options = PrayerAudioCatalog.adhanSubuh.map { adhan -> DiqotChoice(adhan.id, adhan.title) },
            selected = notifications.adhanSubuhId,
            onSelect = { id -> update { it.copy(adhanSubuhId = id) } },
            onDismiss = { showAdhanSubuhSheet = false },
        )
    }

    if (showAdhanRegulerSheet) {
        DiqotSingleChoiceSheet(
            title = "Azan Reguler",
            options = PrayerAudioCatalog.adhanReguler.map { adhan -> DiqotChoice(adhan.id, adhan.title) },
            selected = notifications.adhanRegulerId,
            onSelect = { id -> update { it.copy(adhanRegulerId = id) } },
            onDismiss = { showAdhanRegulerSheet = false },
        )
    }
}

@Composable
private fun VolumeSettingRow(
    icon: ImageVector,
    title: String,
    value: Int,
    onValueChange: (Int) -> Unit,
) {
    val colors = DiqotTheme.colors
    var sliderValue by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = DiqotSpacing.Lg, end = DiqotSpacing.Lg, top = DiqotSpacing.Md, bottom = DiqotSpacing.Sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DiqotIconTile(icon = icon, size = DiqotIconTileSize.Small)
            Spacer(Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${sliderValue.roundToInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
        Spacer(Modifier.height(DiqotSpacing.Xs))
        DiqotSlider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            valueRange = 0f..100f,
            onValueChangeFinished = {
                onValueChange(sliderValue.roundToInt().coerceIn(0, 100))
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun prayerAlertModeDescription(mode: PrayerAlertMode): String = when (mode) {
    PrayerAlertMode.OFF -> "Tidak ada notifikasi"
    PrayerAlertMode.VISUAL -> "Banner tanpa suara"
    PrayerAlertMode.CHIME -> "Bunyi chime singkat"
    PrayerAlertMode.ADHAN -> "Rekaman azan penuh"
}
