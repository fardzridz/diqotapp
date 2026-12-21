package id.farfajr.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.components.FarFajrChoice
import id.farfajr.core.designsystem.components.FarFajrSingleChoiceSheet
import id.farfajr.core.preferences.AppearanceSettings
import id.farfajr.core.preferences.GeneralSettings
import id.farfajr.core.preferences.InsertPosition
import id.farfajr.core.preferences.PrayerCalculationSettings
import id.farfajr.core.preferences.PrayerTimeFormat
import id.farfajr.core.preferences.PrayerTimeStandard
import id.farfajr.core.preferences.UserSettings

@Composable
internal fun SettingsGeneralPage(
    settings: UserSettings,
    onUpdateGeneral: (GeneralSettings) -> Unit,
    onUpdateAppearance: (AppearanceSettings) -> Unit,
    onUpdatePrayer: (PrayerCalculationSettings) -> Unit,
    onOpenHelp: () -> Unit,
) {
    val general = settings.general
    val appearance = settings.appearance
    var showFormatSheet by remember { mutableStateOf(false) }
    var showStandardSheet by remember { mutableStateOf(false) }

    SettingsSubpage(title = "Umum") {
        SettingsSectionHeader(title = "Tanggal")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = FarFajrIcons.Moon,
                title = "Tanggal ikut zona ponsel",
                subtitle = "Tanggal Hijriah mengikuti zona perangkat; jadwal tetap ikut zona lokasi",
                checked = general.dateFollowsPhoneZone,
                onCheckedChange = { onUpdateGeneral(general.copy(dateFollowsPhoneZone = it)) },
            )
        }

        SettingsSectionHeader(title = "Yang tampil")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = FarFajrIcons.Sun,
                title = "Tampilkan Imsak & Dhuha",
                subtitle = "Muncul di daftar jadwal Beranda",
                checked = appearance.showImsakDhuha,
                onCheckedChange = { onUpdateAppearance(appearance.copy(showImsakDhuha = it)) },
            )
        }

        SettingsSectionHeader(title = "Waktu & tanggal")
        SettingsGroupCard {
            SettingsNavRow(
                icon = FarFajrIcons.Clock,
                title = "Format jam",
                trailingText = settings.prayer.timeFormat.label,
                onClick = { showFormatSheet = true },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = FarFajrIcons.Tune,
                title = "Standar waktu",
                trailingText = settings.prayer.timeStandard.label,
                onClick = { showStandardSheet = true },
            )
        }

        SettingsSectionHeader(title = "Pengingat")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = FarFajrIcons.Bell,
                title = "Pengingat sebelum adzan",
                subtitle = if (general.preAdhanReminder) {
                    "${general.preAdhanMinutes} menit sebelum Subuh–Isya"
                } else {
                    "Notifikasi tambahan sebelum waktu sholat"
                },
                checked = general.preAdhanReminder,
                onCheckedChange = { onUpdateGeneral(general.copy(preAdhanReminder = it)) },
            )
            if (general.preAdhanReminder) {
                SettingsGroupDivider()
                SettingsChoiceRow(
                    icon = FarFajrIcons.Clock,
                    title = "Jarak pengingat",
                    value = "${general.preAdhanMinutes} menit",
                    options = GeneralSettings.PRE_ADHAN_MINUTE_OPTIONS.map { "$it menit" },
                    onValueChange = { label ->
                        val minutes = label.substringBefore(" ").toIntOrNull()
                        if (minutes != null) onUpdateGeneral(general.copy(preAdhanMinutes = minutes))
                    },
                )
            }
        }

        SettingsSectionHeader(title = "Urutan bacaan")
        SettingsGroupCard {
            SettingsChoiceRow(
                icon = FarFajrIcons.List,
                title = "Letak bacaan yang ditambahkan",
                subtitle = "Saat menambah bacaan ke daftar majelis",
                value = general.insertPosition.label,
                options = InsertPosition.entries.map { it.label },
                onValueChange = { label ->
                    onUpdateGeneral(
                        general.copy(insertPosition = InsertPosition.entries.first { it.label == label })
                    )
                },
            )
        }

        SettingsSectionHeader(title = "Bantuan")
        SettingsGroupCard {
            SettingsNavRow(
                icon = FarFajrIcons.Globe,
                title = "Buka panduan & FAQ",
                subtitle = "Cara pakai, izin, dan pemecahan masalah",
                onClick = onOpenHelp,
            )
        }
    }

    if (showFormatSheet) {
        val formats = PrayerTimeFormat.entries
        FarFajrSingleChoiceSheet(
            title = "Format jam",
            subtitle = "Pilih format tampilan jam di Beranda dan jadwal.",
            options = formats.map { FarFajrChoice(it, it.label) },
            selected = settings.prayer.timeFormat,
            onSelect = { format -> onUpdatePrayer(settings.prayer.copy(timeFormat = format)) },
            onDismiss = { showFormatSheet = false },
        )
    }

    if (showStandardSheet) {
        val standards = PrayerTimeStandard.entries
        FarFajrSingleChoiceSheet(
            title = "Standar waktu",
            subtitle = "Standar perhitungan waktu sholat yang ditampilkan.",
            options = standards.map { FarFajrChoice(it, it.label, it.description) },
            selected = settings.prayer.timeStandard,
            onSelect = { standard -> onUpdatePrayer(settings.prayer.copy(timeStandard = standard)) },
            onDismiss = { showStandardSheet = false },
        )
    }
}
