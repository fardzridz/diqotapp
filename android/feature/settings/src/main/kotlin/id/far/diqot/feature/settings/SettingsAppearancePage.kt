package id.far.diqot.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotChoice
import id.far.diqot.core.designsystem.components.DiqotSegmentedPill
import id.far.diqot.core.designsystem.components.DiqotSingleChoiceSheet
import id.far.diqot.core.preferences.AppearanceSettings
import id.far.diqot.core.preferences.CardSize
import id.far.diqot.core.preferences.EffectFlags
import id.far.diqot.core.preferences.EffectKey
import id.far.diqot.core.preferences.GaugeStyle
import id.far.diqot.core.preferences.HeroBackdropStyle
import id.far.diqot.core.preferences.HeroStyle
import id.far.diqot.core.preferences.ShortcutCardStyle
import id.far.diqot.core.preferences.ShortcutTheme
import id.far.diqot.core.preferences.TabLabelMode
import id.far.diqot.core.preferences.ThemeMode

@Composable
internal fun SettingsAppearancePage(
    appearance: AppearanceSettings,
    effects: EffectFlags,
    performanceLabel: String,
    onUpdateAppearance: (AppearanceSettings) -> Unit,
    onUpdateEffect: (EffectKey, Boolean) -> Unit,
    onOpenPerformance: () -> Unit,
) {
    val colors = DiqotTheme.colors
    var showThemeSheet by remember { mutableStateOf(false) }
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

        SettingsSectionHeader(title = "Saat aplikasi dibuka")
        DiqotCard(
            contentPadding = PaddingValues(0.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
            ) {
                HeroPreview(heroBackdrop = appearance.heroBackdrop, gaugeStyle = appearance.gaugeStyle)
                Spacer(Modifier.width(14.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LabeledPill(
                        label = "Hero",
                        value = appearance.heroStyle.label,
                        options = HeroStyle.entries.map { it.label },
                        onValueChange = { label ->
                            onUpdateAppearance(
                                appearance.copy(heroStyle = HeroStyle.entries.first { it.label == label })
                            )
                        },
                    )
                    LabeledPill(
                        label = "Gauge",
                        value = appearance.gaugeStyle.label,
                        options = GaugeStyle.entries.map { it.label },
                        onValueChange = { label ->
                            onUpdateAppearance(
                                appearance.copy(gaugeStyle = GaugeStyle.entries.first { it.label == label })
                            )
                        },
                    )
                    Text(
                        text = "Ketuk opsi untuk melihat variasi tampilan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = DiqotIcons.DragHandle,
                title = "Geser jadwal untuk ganti hari",
                subtitle = "Geser daftar jadwal di Beranda ke kiri/kanan",
                checked = appearance.swipeDays,
                onCheckedChange = { onUpdateAppearance(appearance.copy(swipeDays = it)) },
            )
            SettingsGroupDivider()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .clip(DiqotShapes.Md)
                    .background(colors.canvas)
                    .padding(12.dp),
            ) {
                Column {
                    Text(
                        text = "Latar hero",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Spacer(Modifier.height(10.dp))
                    val backdrops = HeroBackdropStyle.entries
                    DiqotSegmentedPill(
                        options = backdrops.map { it.label },
                        selectedIndex = backdrops.indexOf(appearance.heroBackdrop).coerceAtLeast(0),
                        onSelect = { onUpdateAppearance(appearance.copy(heroBackdrop = backdrops[it])) },
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = when (appearance.heroBackdrop) {
                            HeroBackdropStyle.Gradient -> "Gradien jade tiga tingkat di latar hero."
                            HeroBackdropStyle.Solid -> "Satu warna polos dari palet hero."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        SettingsGroupCard {
            SettingsSwitchRow(
                icon = DiqotIcons.Sun,
                title = "Layar tetap menyala",
                subtitle = "Selama aplikasi terbuka",
                checked = appearance.keepScreenOn,
                onCheckedChange = { onUpdateAppearance(appearance.copy(keepScreenOn = it)) },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = DiqotIcons.Tune,
                title = "Getaran saat menekan",
                subtitle = "Umpan balik haptic halus",
                checked = effects.haptic,
                onCheckedChange = { onUpdateEffect(EffectKey.Haptic, it) },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = DiqotIcons.StarOutline,
                title = "Tandai waktu berikutnya",
                subtitle = "Sorot waktu sholat berikutnya di Beranda",
                checked = appearance.markNextPrayer,
                onCheckedChange = { onUpdateAppearance(appearance.copy(markNextPrayer = it)) },
            )
        }

        SettingsSectionHeader(title = "Kartu Beranda")
        DiqotCard(
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniShortcutTile(
                    icon = DiqotIcons.Book,
                    label = "Buku Sholawat",
                    cardStyle = appearance.shortcutCardStyle,
                    cardTheme = appearance.shortcutTheme,
                    modifier = Modifier.weight(1f),
                )
                MiniShortcutTile(
                    icon = DiqotIcons.Calendar,
                    label = "Kalender",
                    cardStyle = appearance.shortcutCardStyle,
                    cardTheme = appearance.shortcutTheme,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = "Tampilan kartu pintasan di Beranda.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        SettingsSectionHeader(title = "Gaya kartu")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val styles = ShortcutCardStyle.entries
            styles.forEach { style ->
                VisualRadioCard(
                    label = style.label,
                    selected = appearance.shortcutCardStyle == style,
                    onClick = { onUpdateAppearance(appearance.copy(shortcutCardStyle = style)) },
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp, 24.dp)
                            .clip(DiqotShapes.Pill)
                            .background(shortcutCardBrush(style, appearance.shortcutTheme)),
                    )
                }
            }
        }

        SettingsSectionHeader(title = "Tema kartu")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val themes = ShortcutTheme.entries
            themes.forEach { theme ->
                VisualRadioCard(
                    label = theme.label,
                    selected = appearance.shortcutTheme == theme,
                    onClick = { onUpdateAppearance(appearance.copy(shortcutTheme = theme)) },
                    modifier = Modifier.weight(1f),
                ) {
                    val barColor = when (theme) {
                        ShortcutTheme.Jade -> colors.accent
                        ShortcutTheme.Night -> colors.onNight
                        else -> colors.textTertiary
                    }
                    val trackColor = when (theme) {
                        ShortcutTheme.Jade -> colors.heroTop
                        ShortcutTheme.Night -> colors.nightStart
                        else -> colors.surfaceInset
                    }
                    Row(
                        modifier = Modifier
                            .clip(DiqotShapes.Pill)
                            .background(trackColor)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp, 6.dp)
                                .clip(DiqotShapes.Pill)
                                .background(barColor),
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(DiqotShapes.Circle)
                                .background(barColor),
                        )
                    }
                }
            }
        }

        SettingsSectionHeader(title = "Saat menjelajah")
        SettingsGroupCard {
            NavPreview(labelMode = appearance.tabLabelMode)
            SettingsGroupDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
            ) {
                Text(
                    text = "Nama tab",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(8.dp))
                val modes = TabLabelMode.entries
                DiqotSegmentedPill(
                    options = modes.map { it.label },
                    selectedIndex = modes.indexOf(appearance.tabLabelMode).coerceAtLeast(0),
                    onSelect = { onUpdateAppearance(appearance.copy(tabLabelMode = modes[it])) },
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when (appearance.tabLabelMode) {
                        TabLabelMode.All -> "Setiap tab menampilkan ikon dan namanya."
                        TabLabelMode.ActiveOnly -> "Hanya tab aktif yang menampilkan nama."
                        TabLabelMode.None -> "Tab bawah hanya menampilkan ikon."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = DiqotIcons.History,
                title = "Lanjutkan dari tab terakhir",
                subtitle = "Buka di tab terakhir yang dipakai",
                checked = appearance.resumeLastTab,
                onCheckedChange = { onUpdateAppearance(appearance.copy(resumeLastTab = it)) },
            )
        }

        SettingsSectionHeader(title = "Jadwal & daftar")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = DiqotIcons.CloudSun,
                title = "Imsak & Dhuha di Beranda",
                subtitle = "Tampilkan di daftar jadwal Beranda",
                checked = appearance.showImsakDhuha,
                onCheckedChange = { onUpdateAppearance(appearance.copy(showImsakDhuha = it)) },
            )
            SettingsGroupDivider()
            SettingsChoiceRow(
                icon = DiqotIcons.List,
                title = "Ukuran kartu",
                subtitle = "Tinggi baris jadwal di Beranda",
                value = appearance.cardSize.label,
                options = CardSize.entries.map { it.label },
                onValueChange = { label ->
                    onUpdateAppearance(
                        appearance.copy(cardSize = CardSize.entries.first { it.label == label })
                    )
                },
            )
        }

        SettingsSectionHeader(title = "Ikon dan gerak")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = DiqotIcons.Moon,
                title = "Animasi Liquid Glass",
                subtitle = "Kilau & deformasi interaktif pada kaca",
                checked = effects.highlight,
                onCheckedChange = { onUpdateEffect(EffectKey.Highlight, it) },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = DiqotIcons.LibraryOutline,
                title = "Animasi marquee lokasi",
                subtitle = "Teks lokasi panjang berjalan pelan",
                checked = effects.marquee,
                onCheckedChange = { onUpdateEffect(EffectKey.Marquee, it) },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = DiqotIcons.Speed,
                title = "Performa",
                subtitle = performanceLabel,
                onClick = onOpenPerformance,
            )
        }
    }

    if (showThemeSheet) {
        DiqotSingleChoiceSheet(
            title = "Tema",
            subtitle = "Pilih tampilan terang atau gelap. Perubahan langsung diterapkan.",
            options = ThemeMode.entries.map { DiqotChoice(it, it.label, it.description) },
            selected = appearance.themeMode,
            onSelect = { mode -> onUpdateAppearance(appearance.copy(themeMode = mode)) },
            onDismiss = { showThemeSheet = false },
        )
    }
}
