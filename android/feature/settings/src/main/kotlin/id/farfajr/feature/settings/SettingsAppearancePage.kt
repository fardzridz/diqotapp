package id.farfajr.feature.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrRadioDot
import id.farfajr.core.designsystem.components.FarFajrSegmentedPill
import id.farfajr.core.designsystem.components.rememberHapticTick

@Composable
internal fun SettingsAppearancePage(
    state: PlaceholderSettingsState,
    onPlaceholder: (String) -> Unit,
    onOpenPerformance: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    SettingsSubpage(title = "Tampilan") {
        SettingsGroupCard {
            SettingsNavRow(
                icon = FarFajrIcons.Tune,
                title = "Tema",
                subtitle = "Otomatis · Netral",
                onClick = { onPlaceholder("Tema manual akan hadir; saat ini far-fajr mengikuti tema sistem.") },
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
                HeroPreview()
                Spacer(Modifier.width(14.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LabeledPill(
                        label = "Hero",
                        value = state.heroStyle,
                        options = listOf("Ringkas", "Penuh"),
                        onValueChange = { state.heroStyle = it },
                    )
                    LabeledPill(
                        label = "Gauge",
                        value = state.gaugeStyle,
                        options = listOf("Setengah lingkaran", "Lingkaran penuh"),
                        onValueChange = { state.gaugeStyle = it },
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
                checked = state.swipeDays,
                onCheckedChange = { state.swipeDays = it },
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
                    val backdrops = listOf("Gradien jade", "Warna polos")
                    FarFajrSegmentedPill(
                        options = backdrops,
                        selectedIndex = backdrops.indexOf(state.heroBackdrop).coerceAtLeast(0),
                        onSelect = { state.heroBackdrop = backdrops[it] },
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Satu warna dari gradien hero.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        SettingsGroupCard {
            SettingsSwitchRow(
                icon = FarFajrIcons.Expand,
                title = "Widget layar utama",
                subtitle = "Hadir di pembaruan berikutnya",
                checked = true,
                onCheckedChange = {},
                enabled = false,
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.Sun,
                title = "Layar tetap menyala",
                subtitle = "Selama aplikasi terbuka",
                checked = state.keepAwakeHome,
                onCheckedChange = { state.keepAwakeHome = it },
            )
            SettingsGroupDivider()
            SettingsChoiceRow(
                icon = FarFajrIcons.Refresh,
                title = "Gerak layar",
                subtitle = "Animasi latar hero & kaca",
                value = state.ambientMotion,
                options = listOf("Statis", "Halus", "Penuh"),
                onValueChange = { state.ambientMotion = it },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.Tune,
                title = "Getaran saat menekan",
                subtitle = "Umpan balik haptic halus",
                checked = state.hapticPress,
                onCheckedChange = { state.hapticPress = it },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.StarOutline,
                title = "Tandai waktu berikutnya",
                checked = state.markNextPrayer,
                onCheckedChange = { state.markNextPrayer = it },
            )
        }

        SettingsSectionHeader(title = "Kartu Beranda")
        FarFajrCard(
            shape = RoundedCornerShape(FarFajrRadius.Lg),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniShortcutTile(icon = FarFajrIcons.Book, label = "Buku Sholawat", modifier = Modifier.weight(1f))
                MiniShortcutTile(icon = FarFajrIcons.Search, label = "Cari Sholawat", modifier = Modifier.weight(1f))
            }
            Text(
                text = "Tampilan kartu pintasan di Beranda.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        SettingsSectionHeader(title = "Gaya kartu")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val styles = listOf("Kaca", "Polos")
            styles.forEach { style ->
                VisualRadioCard(
                    label = style,
                    selected = state.shortcutCardStyle == style,
                    onClick = { state.shortcutCardStyle = style },
                    modifier = Modifier.weight(1f),
                ) {
                    if (style == "Kaca") {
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
            val themes = listOf("Jade", "Netral", "Malam")
            themes.forEach { theme ->
                VisualRadioCard(
                    label = theme,
                    selected = state.shortcutTheme == theme,
                    onClick = { state.shortcutTheme = theme },
                    modifier = Modifier.weight(1f),
                ) {
                    val barColor = when (theme) {
                        "Jade" -> colors.heroAccent
                        "Malam" -> colors.surface
                        else -> colors.textTertiary
                    }
                    val trackColor = when (theme) {
                        "Jade" -> colors.heroTop
                        "Malam" -> colors.primary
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
            NavPreview()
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
                val modes = listOf("Semua", "Tab aktif", "Tanpa nama")
                FarFajrSegmentedPill(
                    options = modes,
                    selectedIndex = modes.indexOf(state.tabNameMode).coerceAtLeast(0),
                    onSelect = { state.tabNameMode = modes[it] },
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Setiap tab menampilkan ikon dan namanya.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.ChevronDown,
                title = "Lipat saat menggulir",
                subtitle = "Mengecil saat konten bergulir",
                checked = state.foldOnScroll,
                onCheckedChange = { state.foldOnScroll = it },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.History,
                title = "Lanjutkan dari tab terakhir",
                subtitle = "Buka di tab terakhir yang dipakai",
                checked = state.resumeLastTab,
                onCheckedChange = { state.resumeLastTab = it },
            )
        }

        SettingsSectionHeader(title = "Jadwal & daftar")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = FarFajrIcons.DragHandle,
                title = "Geser jadwal ke samping",
                subtitle = "Kanan: besok. Kiri: kemarin.",
                checked = state.swipeSchedule,
                onCheckedChange = { state.swipeSchedule = it },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.CloudSun,
                title = "Imsak & Dhuha di Beranda",
                subtitle = "Di ringkasan jadwal Beranda",
                checked = state.showImsakDhuha,
                onCheckedChange = { state.showImsakDhuha = it },
            )
            SettingsGroupDivider()
            SettingsChoiceRow(
                icon = FarFajrIcons.List,
                title = "Ukuran kartu",
                value = state.gridSize,
                options = listOf("Kecil", "Sedang", "Besar"),
                onValueChange = { state.gridSize = it },
            )
        }

        SettingsSectionHeader(title = "Ikon dan gerak")
        SettingsGroupCard {
            SettingsNavRow(
                icon = FarFajrIcons.StarOutline,
                title = "Ikon",
                subtitle = "Gaya ikon aplikasi & layar utama",
                trailingText = state.iconStyle,
                onClick = { onPlaceholder("Pilihan gaya ikon tambahan akan hadir di pembaruan berikutnya.") },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.Moon,
                title = "Animasi Liquid Glass",
                subtitle = "Kaca, lensa, dan kilau interaktif",
                checked = state.liquidMotion,
                onCheckedChange = { state.liquidMotion = it },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.LibraryOutline,
                title = "Animasi marquee lokasi",
                subtitle = "Teks lokasi panjang berjalan pelan",
                checked = state.marqueeMotion,
                onCheckedChange = { state.marqueeMotion = it },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = FarFajrIcons.Speed,
                title = "Performa",
                subtitle = if (state.performanceMode == "Otomatis") "Otomatis · Maksimal" else state.performanceMode,
                onClick = onOpenPerformance,
            )
        }
    }
}
