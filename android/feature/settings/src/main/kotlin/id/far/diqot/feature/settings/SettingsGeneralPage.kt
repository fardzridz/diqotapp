package id.far.diqot.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.components.DiqotChoice
import id.far.diqot.core.designsystem.components.DiqotSingleChoiceSheet
import id.far.diqot.core.preferences.AppearanceSettings
import id.far.diqot.core.preferences.GeneralSettings
import id.far.diqot.core.preferences.InsertPosition
import id.far.diqot.core.preferences.PrayerCalculationSettings
import id.far.diqot.core.preferences.PrayerTimeFormat
import id.far.diqot.core.preferences.PrayerTimeStandard
import id.far.diqot.core.preferences.UserSettings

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
                icon = DiqotIcons.Moon,
                title = "Tanggal ikut zona ponsel",
                subtitle = "Tanggal Hijriah mengikuti zona perangkat; jadwal tetap ikut zona lokasi",
                checked = general.dateFollowsPhoneZone,
                onCheckedChange = { onUpdateGeneral(general.copy(dateFollowsPhoneZone = it)) },
            )
        }

        SettingsSectionHeader(title = "Yang tampil")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = DiqotIcons.Sun,
                title = "Tampilkan Imsak & Dhuha",
                subtitle = "Muncul di daftar jadwal Beranda",
                checked = appearance.showImsakDhuha,
                onCheckedChange = { onUpdateAppearance(appearance.copy(showImsakDhuha = it)) },
            )
        }

        SettingsSectionHeader(title = "Waktu & tanggal")
        SettingsGroupCard {
            SettingsNavRow(
                icon = DiqotIcons.Clock,
                title = "Format jam",
                trailingText = settings.prayer.timeFormat.label,
                onClick = { showFormatSheet = true },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = DiqotIcons.Tune,
                title = "Standar waktu",
                trailingText = settings.prayer.timeStandard.label,
                onClick = { showStandardSheet = true },
            )
        }

        SettingsSectionHeader(title = "Pengingat")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = DiqotIcons.Bell,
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
                    icon = DiqotIcons.Clock,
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
                icon = DiqotIcons.List,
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
                icon = DiqotIcons.Globe,
                title = "Buka panduan & FAQ",
                subtitle = "Cara pakai, izin, dan pemecahan masalah",
                onClick = onOpenHelp,
            )
        }
    }

    if (showFormatSheet) {
        val formats = PrayerTimeFormat.entries
        DiqotSingleChoiceSheet(
            title = "Format jam",
            subtitle = "Pilih format tampilan jam di Beranda dan jadwal.",
            options = formats.map { DiqotChoice(it, it.label) },
            selected = settings.prayer.timeFormat,
            onSelect = { format -> onUpdatePrayer(settings.prayer.copy(timeFormat = format)) },
            onDismiss = { showFormatSheet = false },
        )
    }

    if (showStandardSheet) {
        val standards = PrayerTimeStandard.entries
        DiqotSingleChoiceSheet(
            title = "Standar waktu",
            subtitle = "Standar perhitungan waktu sholat yang ditampilkan.",
            options = standards.map { DiqotChoice(it, it.label, it.description) },
            selected = settings.prayer.timeStandard,
            onSelect = { standard -> onUpdatePrayer(settings.prayer.copy(timeStandard = standard)) },
            onDismiss = { showStandardSheet = false },
        )
    }
}
