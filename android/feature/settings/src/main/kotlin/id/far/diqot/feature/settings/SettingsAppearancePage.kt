package id.far.diqot.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotChoice
import id.far.diqot.core.designsystem.components.DiqotSegmentedPill
import id.far.diqot.core.designsystem.components.DiqotSingleChoiceSheet
import id.far.diqot.core.preferences.AppearanceSettings
import id.far.diqot.core.preferences.CardSize
import id.far.diqot.core.preferences.GaugeStyle
import id.far.diqot.core.preferences.HeroBackdropStyle
import id.far.diqot.core.preferences.HeroStyle
import id.far.diqot.core.preferences.PrayerCalculationSettings
import id.far.diqot.core.preferences.PrayerTimeFormat
import id.far.diqot.core.preferences.PrayerTimeStandard
import id.far.diqot.core.preferences.TabLabelMode
import id.far.diqot.core.preferences.ThemeMode

@Composable
internal fun SettingsAppearancePage(
    appearance: AppearanceSettings,
    prayer: PrayerCalculationSettings,
    performanceLabel: String,
    onUpdateAppearance: (AppearanceSettings) -> Unit,
    onUpdatePrayer: (PrayerCalculationSettings) -> Unit,
    onOpenPerformance: () -> Unit,
) {
    val colors = DiqotTheme.colors
    var showThemeSheet by remember { mutableStateOf(false) }
    var showFormatSheet by remember { mutableStateOf(false) }
    var showStandardSheet by remember { mutableStateOf(false) }
    var showCardSizeSheet by remember { mutableStateOf(false) }
    var showTabLabelSheet by remember { mutableStateOf(false) }
    val themeSubtitle = if (appearance.themeMode == ThemeMode.System) {
        "Ikuti sistem · ${if (colors.isDark) "Gelap" else "Terang"}"
    } else {
        appearance.themeMode.label
    }

    SettingsSubpage(title = "Tampilan") {
        SettingsGroupCard {
            SettingsNavRow(
                icon = DiqotIcons.Tune,
                title = "Tema",
                subtitle = themeSubtitle,
                onClick = { showThemeSheet = true },
            )
        }

        SettingsSectionHeader(title = "Hero")
        DiqotCard(
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HeroPreview(heroBackdrop = appearance.heroBackdrop, gaugeStyle = appearance.gaugeStyle)
                Spacer(Modifier.width(14.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val heroes = HeroStyle.entries
                    PreviewSegmented(
                        label = "Gaya hero",
                        options = heroes.map { it.label },
                        selectedIndex = heroes.indexOf(appearance.heroStyle).coerceAtLeast(0),
                        onSelect = { index -> onUpdateAppearance(appearance.copy(heroStyle = heroes[index])) },
                    )
                    val gauges = GaugeStyle.entries
                    PreviewSegmented(
                        label = "Gauge",
                        options = gauges.map { it.label },
                        selectedIndex = gauges.indexOf(appearance.gaugeStyle).coerceAtLeast(0),
                        onSelect = { index -> onUpdateAppearance(appearance.copy(gaugeStyle = gauges[index])) },
                    )
                    val backdrops = HeroBackdropStyle.entries
                    PreviewSegmented(
                        label = "Latar hero",
                        options = backdrops.map { it.label },
                        selectedIndex = backdrops.indexOf(appearance.heroBackdrop).coerceAtLeast(0),
                        onSelect = { index -> onUpdateAppearance(appearance.copy(heroBackdrop = backdrops[index])) },
                    )
                }
            }
        }
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = DiqotIcons.DragHandle,
                title = "Geser jadwal untuk ganti hari",
                subtitle = "Berlaku di Jadwal lengkap",
                checked = appearance.swipeDays,
                onCheckedChange = { onUpdateAppearance(appearance.copy(swipeDays = it)) },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = DiqotIcons.StarOutline,
                title = "Tandai waktu berikutnya",
                subtitle = "Sorot waktu sholat berikutnya",
                checked = appearance.markNextPrayer,
                onCheckedChange = { onUpdateAppearance(appearance.copy(markNextPrayer = it)) },
            )
        }

        SettingsSectionHeader(title = "Jam & jadwal")
        SettingsGroupCard {
            SettingsNavRow(
                icon = DiqotIcons.Clock,
                title = "Format jam",
                trailingText = prayer.timeFormat.label,
                onClick = { showFormatSheet = true },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = DiqotIcons.CloudSun,
                title = "Standar waktu",
                trailingText = prayer.timeStandard.label,
                onClick = { showStandardSheet = true },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = DiqotIcons.Sun,
                title = "Imsak & Dhuha",
                subtitle = "Tampil di Jadwal lengkap",
                checked = appearance.showImsakDhuha,
                onCheckedChange = { onUpdateAppearance(appearance.copy(showImsakDhuha = it)) },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = DiqotIcons.List,
                title = "Ukuran kartu",
                subtitle = "Tinggi baris Jadwal lengkap",
                trailingText = appearance.cardSize.label,
                onClick = { showCardSizeSheet = true },
            )
        }

        SettingsSectionHeader(title = "Layar & navigasi")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = DiqotIcons.Sun,
                title = "Layar tetap menyala",
                subtitle = "Selama aplikasi terbuka",
                checked = appearance.keepScreenOn,
                onCheckedChange = { onUpdateAppearance(appearance.copy(keepScreenOn = it)) },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = DiqotIcons.LibraryOutline,
                title = "Nama tab",
                trailingText = appearance.tabLabelMode.label,
                onClick = { showTabLabelSheet = true },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = DiqotIcons.History,
                title = "Lanjutkan tab terakhir",
                subtitle = "Buka di tab terakhir yang dipakai",
                checked = appearance.resumeLastTab,
                onCheckedChange = { onUpdateAppearance(appearance.copy(resumeLastTab = it)) },
            )
        }

        SettingsGroupCard {
            SettingsNavRow(
                icon = DiqotIcons.Speed,
                title = "Efek & animasi",
                subtitle = performanceLabel,
                onClick = onOpenPerformance,
            )
        }
    }

    if (showThemeSheet) {
        DiqotSingleChoiceSheet(
            title = "Tema",
            options = ThemeMode.entries.map { DiqotChoice(it, it.label, it.description) },
            selected = appearance.themeMode,
            onSelect = { mode -> onUpdateAppearance(appearance.copy(themeMode = mode)) },
            onDismiss = { showThemeSheet = false },
        )
    }
    if (showFormatSheet) {
        DiqotSingleChoiceSheet(
            title = "Format jam",
            options = PrayerTimeFormat.entries.map { DiqotChoice(it, it.label) },
            selected = prayer.timeFormat,
            onSelect = { format -> onUpdatePrayer(prayer.copy(timeFormat = format)) },
            onDismiss = { showFormatSheet = false },
        )
    }
    if (showStandardSheet) {
        DiqotSingleChoiceSheet(
            title = "Standar waktu",
            options = PrayerTimeStandard.entries.map { DiqotChoice(it, it.label, it.description) },
            selected = prayer.timeStandard,
            onSelect = { standard -> onUpdatePrayer(prayer.copy(timeStandard = standard)) },
            onDismiss = { showStandardSheet = false },
        )
    }
    if (showCardSizeSheet) {
        val sizes = CardSize.entries
        DiqotSingleChoiceSheet(
            title = "Ukuran kartu",
            options = sizes.map { size ->
                DiqotChoice(size, size.label, "${cardSizeRowHeightDp(size)} dp")
            },
            selected = appearance.cardSize,
            onSelect = { size -> onUpdateAppearance(appearance.copy(cardSize = size)) },
            onDismiss = { showCardSizeSheet = false },
        )
    }
    if (showTabLabelSheet) {
        DiqotSingleChoiceSheet(
            title = "Nama tab",
            options = TabLabelMode.entries.map { mode ->
                DiqotChoice(
                    mode,
                    mode.label,
                    when (mode) {
                        TabLabelMode.All -> "Ikon dan nama"
                        TabLabelMode.ActiveOnly -> "Hanya tab aktif"
                        TabLabelMode.None -> "Ikon saja"
                    },
                )
            },
            selected = appearance.tabLabelMode,
            onSelect = { mode -> onUpdateAppearance(appearance.copy(tabLabelMode = mode)) },
            onDismiss = { showTabLabelSheet = false },
        )
    }
}

@Composable
private fun PreviewSegmented(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = DiqotTheme.colors.textSecondary,
            modifier = Modifier.fillMaxWidth(),
        )
        DiqotSegmentedPill(
            options = options,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
        )
    }
}

private fun cardSizeRowHeightDp(size: CardSize): Int = when (size) {
    CardSize.Small -> 46
    CardSize.Medium -> 54
    CardSize.Large -> 64
}
