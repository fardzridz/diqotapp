package id.farfajr.feature.settings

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.sp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrChoice
import id.farfajr.core.designsystem.components.FarFajrSegmentedPill
import id.farfajr.core.designsystem.components.FarFajrSingleChoiceSheet
import id.farfajr.core.preferences.AppearanceSettings
import id.farfajr.core.preferences.CardSize
import id.farfajr.core.preferences.EffectFlags
import id.farfajr.core.preferences.EffectKey
import id.farfajr.core.preferences.GaugeStyle
import id.farfajr.core.preferences.HeroBackdropStyle
import id.farfajr.core.preferences.HeroStyle
import id.farfajr.core.preferences.ShortcutCardStyle
import id.farfajr.core.preferences.ShortcutTheme
import id.farfajr.core.preferences.TabLabelMode
import id.farfajr.core.preferences.ThemeMode

@Composable
internal fun SettingsAppearancePage(
    appearance: AppearanceSettings,
    effects: EffectFlags,
    performanceLabel: String,
    onUpdateAppearance: (AppearanceSettings) -> Unit,
    onUpdateEffect: (EffectKey, Boolean) -> Unit,
    onOpenPerformance: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    var showThemeSheet by remember { mutableStateOf(false) }
    val themeSubtitle = if (appearance.themeMode == ThemeMode.System) {
        "Ikuti sistem · ${if (colors.isDark) "Gelap" else "Terang"}"
    } else {
        appearance.themeMode.label
    }

    SettingsSubpage(title = "Tampilan") {
        SettingsGroupCard {
            SettingsNavRow(
                icon = FarFajrIcons.Tune,
                title = "Tema",
                subtitle = themeSubtitle,
                onClick = { showThemeSheet = true },
            )
        }

        SettingsSectionHeader(title = "Saat aplikasi dibuka")
        FarFajrCard(
            shape = RoundedCornerShape(FarFajrRadius.Lg),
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
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                        color = colors.textSecondary,
                    )
                }
            }
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.DragHandle,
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
                    .clip(RoundedCornerShape(FarFajrRadius.Md))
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
                    FarFajrSegmentedPill(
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
                icon = FarFajrIcons.Sun,
                title = "Layar tetap menyala",
                subtitle = "Selama aplikasi terbuka",
                checked = appearance.keepScreenOn,
                onCheckedChange = { onUpdateAppearance(appearance.copy(keepScreenOn = it)) },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.Tune,
                title = "Getaran saat menekan",
                subtitle = "Umpan balik haptic halus",
                checked = effects.haptic,
                onCheckedChange = { onUpdateEffect(EffectKey.Haptic, it) },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.StarOutline,
                title = "Tandai waktu berikutnya",
                subtitle = "Sorot waktu sholat berikutnya di Beranda",
                checked = appearance.markNextPrayer,
                onCheckedChange = { onUpdateAppearance(appearance.copy(markNextPrayer = it)) },
            )
        }

        SettingsSectionHeader(title = "Kartu Beranda")
        FarFajrCard(
            shape = RoundedCornerShape(FarFajrRadius.Lg),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniShortcutTile(
                    icon = FarFajrIcons.Book,
                    label = "Buku Sholawat",
                    cardStyle = appearance.shortcutCardStyle,
                    cardTheme = appearance.shortcutTheme,
                    modifier = Modifier.weight(1f),
                )
                MiniShortcutTile(
                    icon = FarFajrIcons.Search,
                    label = "Cari Sholawat",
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
                    if (style == ShortcutCardStyle.Glass) {
                        Box(
                            modifier = Modifier
                                .size(46.dp, 24.dp)
                                .clip(RoundedCornerShape(FarFajrRadius.Pill))
                                .background(Brush.verticalGradient(listOf(colors.heroTop, colors.heroMid))),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(46.dp, 24.dp)
                                .clip(RoundedCornerShape(FarFajrRadius.Pill))
                                .background(colors.surfaceMuted),
                        )
                    }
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
                        ShortcutTheme.Jade -> colors.heroAccent
                        ShortcutTheme.Night -> colors.surface
                        else -> colors.textTertiary
                    }
                    val trackColor = when (theme) {
                        ShortcutTheme.Jade -> colors.heroTop
                        ShortcutTheme.Night -> colors.primary
                        else -> colors.surfaceInset
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(FarFajrRadius.Pill))
                            .background(trackColor)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp, 6.dp)
                                .clip(RoundedCornerShape(FarFajrRadius.Pill))
                                .background(barColor),
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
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
                FarFajrSegmentedPill(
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
                icon = FarFajrIcons.History,
                title = "Lanjutkan dari tab terakhir",
                subtitle = "Buka di tab terakhir yang dipakai",
                checked = appearance.resumeLastTab,
                onCheckedChange = { onUpdateAppearance(appearance.copy(resumeLastTab = it)) },
            )
        }

        SettingsSectionHeader(title = "Jadwal & daftar")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = FarFajrIcons.CloudSun,
                title = "Imsak & Dhuha di Beranda",
                subtitle = "Tampilkan di daftar jadwal Beranda",
                checked = appearance.showImsakDhuha,
                onCheckedChange = { onUpdateAppearance(appearance.copy(showImsakDhuha = it)) },
            )
            SettingsGroupDivider()
            SettingsChoiceRow(
                icon = FarFajrIcons.List,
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
                icon = FarFajrIcons.Moon,
                title = "Animasi Liquid Glass",
                subtitle = "Kilau & deformasi interaktif pada kaca",
                checked = effects.highlight,
                onCheckedChange = { onUpdateEffect(EffectKey.Highlight, it) },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.LibraryOutline,
                title = "Animasi marquee lokasi",
                subtitle = "Teks lokasi panjang berjalan pelan",
                checked = effects.marquee,
                onCheckedChange = { onUpdateEffect(EffectKey.Marquee, it) },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = FarFajrIcons.Speed,
                title = "Performa",
                subtitle = performanceLabel,
                onClick = onOpenPerformance,
            )
        }
    }

    if (showThemeSheet) {
        FarFajrSingleChoiceSheet(
            title = "Tema",
            subtitle = "Pilih tampilan terang atau gelap. Perubahan langsung diterapkan.",
            options = ThemeMode.entries.map { FarFajrChoice(it, it.label, it.description) },
            selected = appearance.themeMode,
            onSelect = { mode -> onUpdateAppearance(appearance.copy(themeMode = mode)) },
            onDismiss = { showThemeSheet = false },
        )
    }
}
