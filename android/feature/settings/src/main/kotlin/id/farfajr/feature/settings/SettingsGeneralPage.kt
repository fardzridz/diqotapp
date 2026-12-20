package id.farfajr.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.preferences.PrayerCalculationSettings
import id.farfajr.core.preferences.PrayerTimeFormat
import id.farfajr.core.preferences.PrayerTimeStandard
import id.farfajr.core.preferences.UserSettings
import id.farfajr.core.designsystem.components.FarFajrChoice
import id.farfajr.core.designsystem.components.FarFajrSingleChoiceSheet

@Composable
internal fun SettingsGeneralPage(
    settings: UserSettings,
    state: PlaceholderSettingsState,
    onUpdatePrayer: (PrayerCalculationSettings) -> Unit,
    onPlaceholder: (String) -> Unit,
) {
    var showFormatSheet by remember { mutableStateOf(false) }
    var showStandardSheet by remember { mutableStateOf(false) }

    SettingsSubpage(title = "Umum") {
        SettingsSectionHeader(title = "Bahasa")
        SettingsGroupCard {
            SettingsNavRow(
                icon = FarFajrIcons.Globe,
                title = "Bahasa menu",
                trailingText = state.language,
                onClick = { onPlaceholder("Bahasa menu lain akan hadir di pembaruan berikutnya.") },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.Moon,
                title = "Tanggal ikut zona ponsel",
                subtitle = "Sesuaikan dengan zona perangkat",
                checked = state.hijriFollowsPhone,
                onCheckedChange = { state.hijriFollowsPhone = it },
            )
        }

        SettingsSectionHeader(title = "Yang tampil")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = FarFajrIcons.Sun,
                title = "Tampilkan Imsak & Dhuha",
                subtitle = "Muncul di ringkasan jadwal Beranda",
                checked = state.showImsakDhuha,
                onCheckedChange = { state.showImsakDhuha = it },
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
            SettingsGroupDivider()
            SettingsNavRow(
                icon = FarFajrIcons.Moon,
                title = "Penanggalan Hijriah",
                trailingText = "Umm al-Qura",
                onClick = { onPlaceholder("Pilihan kalender Hijriah lain (takwim/rukyat) akan hadir kemudian.") },
            )
        }

        SettingsSectionHeader(title = "Pengingat & pembaruan")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = FarFajrIcons.Bell,
                title = "Pengingat sebelum adzan",
                subtitle = "Tambahan sebelum waktu sholat",
                checked = state.preAdhanReminder,
                onCheckedChange = { state.preAdhanReminder = it },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.Download,
                title = "Kabar pembaruan paket",
                subtitle = "Saat paket sholawat diperbarui",
                checked = state.packageUpdateNotify,
                onCheckedChange = { state.packageUpdateNotify = it },
            )
        }

        SettingsSectionHeader(title = "Urutan bacaan")
        SettingsGroupCard {
            SettingsChoiceRow(
                icon = FarFajrIcons.List,
                title = "Letak bacaan yang ditambahkan",
                value = state.insertPosition,
                options = listOf("Di akhir", "Di atas"),
                onValueChange = { state.insertPosition = it },
            )
        }

        SettingsSectionHeader(title = "Tautan")
        SettingsGroupCard {
            SettingsNavRow(
                icon = FarFajrIcons.Globe,
                title = "Buka panduan & FAQ",
                onClick = { onPlaceholder("Panduan dan FAQ akan segera tersedia.") },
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
