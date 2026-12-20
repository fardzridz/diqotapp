package id.farfajr.feature.settings

import android.os.Environment
import android.os.StatFs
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import java.util.Locale

@Composable
internal fun SettingsDataPage(
    state: PlaceholderSettingsState,
    onPlaceholder: (String) -> Unit,
) {
    val colors = FarFajrTheme.colors
    val localeId = remember { Locale("id", "ID") }
    val freeGb = remember {
        runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            stat.availableBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
        }.getOrDefault(0.0)
    }
    val cacheLimitText = remember(state.cacheLimitMb) {
        String.format(localeId, "%.1f MB", state.cacheLimitMb)
    }
    val imageLimitText = remember(state.imageLimitMb) {
        "${state.imageLimitMb.toInt()} MB"
    }

    SettingsSubpage(title = "Data") {
        FarFajrCard(
            shape = RoundedCornerShape(FarFajrRadius.Lg),
            contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Penyimpanan",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.W600),
                color = colors.textPrimary,
            )
            Text(
                text = "12,6 MB dipakai far-fajr",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.W800),
                color = colors.textPrimary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(8.4f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(FarFajrRadius.Pill))
                        .background(colors.primary),
                )
                Box(
                    modifier = Modifier
                        .weight(2.1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(FarFajrRadius.Pill))
                        .background(colors.heroMid),
                )
                Box(
                    modifier = Modifier
                        .weight(2.1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(FarFajrRadius.Pill))
                        .background(colors.surfaceInset),
                )
            }
            StorageLegendRow(color = colors.primary, label = "Paket konten", size = "8,4 MB")
            StorageLegendRow(color = colors.heroMid, label = "Cache aplikasi", size = "2,1 MB")
            StorageLegendRow(color = colors.surfaceInset, label = "Data lokal", size = "2,1 MB")
            Text(
                text = if (freeGb > 0.0) {
                    String.format(localeId, "± %.1f GB kosong di ponsel", freeGb)
                } else {
                    "Ruang kosong tidak terbaca"
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = colors.textSecondary,
            )
        }

        SettingsSectionHeader(title = "Konten")
        SettingsGroupCard {
            SettingsNavRow(
                icon = FarFajrIcons.Book,
                title = "Paket Buku Sholawat",
                trailingText = "8 bacaan · v1",
                onClick = { onPlaceholder("Detail paket konten akan hadir di pembaruan berikutnya.") },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.Download,
                title = "Unduh audio adzan",
                subtitle = "Aset audio belum tersedia",
                checked = state.downloadAdhanAudio,
                onCheckedChange = { state.downloadAdhanAudio = it },
            )
        }

        SettingsSectionHeader(title = "Cache")
        SettingsGroupCard {
            SettingsNavRow(
                icon = FarFajrIcons.Cloud,
                title = "Lihat cache jadwal",
                onClick = { onPlaceholder("Daftar cache jadwal akan hadir di pembaruan berikutnya.") },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.Database,
                title = "Simpan cache jadwal",
                checked = state.saveScheduleCache,
                onCheckedChange = { state.saveScheduleCache = it },
            )
            SettingsGroupDivider()
            SettingsSliderRow(
                icon = FarFajrIcons.Database,
                title = "Batas cache jadwal",
                valueText = cacheLimitText,
                caption = "0,4 MB / $cacheLimitText",
                value = state.cacheLimitMb,
                valueRange = 0.5f..10f,
                onValueChange = { state.cacheLimitMb = it },
            )
            SettingsGroupDivider()
            SettingsSliderRow(
                icon = FarFajrIcons.Cloud,
                title = "Batas gambar",
                valueText = imageLimitText,
                caption = "0 MB / $imageLimitText",
                value = state.imageLimitMb,
                valueRange = 5f..100f,
                onValueChange = { state.imageLimitMb = it },
            )
        }

        SettingsSectionHeader(title = "Kosongkan")
        SettingsGroupCard {
            SettingsDestructiveRow(
                icon = FarFajrIcons.Trash,
                title = "Hapus cache jadwal",
                onClick = { onPlaceholder("Cache jadwal dibersihkan (placeholder).") },
            )
            SettingsGroupDivider()
            SettingsDestructiveRow(
                icon = FarFajrIcons.Trash,
                title = "Kosongkan cache gambar",
                onClick = { onPlaceholder("Cache gambar dikosongkan (placeholder).") },
            )
            SettingsGroupDivider()
            SettingsDestructiveRow(
                icon = FarFajrIcons.Trash,
                title = "Hapus audio unduhan",
                onClick = { onPlaceholder("Belum ada audio unduhan untuk dihapus.") },
            )
        }

        SettingsSectionHeader(title = "Cadangan")
        SettingsGroupCard {
            SettingsNavRow(
                icon = FarFajrIcons.Cloud,
                title = "Simpan cadangan ke file",
                onClick = { onPlaceholder("Cadangan ke file akan hadir di pembaruan berikutnya.") },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = FarFajrIcons.Refresh,
                title = "Pulihkan dari file",
                onClick = { onPlaceholder("Pemulihan dari file akan hadir di pembaruan berikutnya.") },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = FarFajrIcons.List,
                title = "Impor pengaturan",
                onClick = { onPlaceholder("Impor pengaturan akan hadir di pembaruan berikutnya.") },
            )
        }
        Text(
            text = "Pengaturan dan riwayat dalam satu file.",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        SettingsSectionHeader(title = "Riwayat")
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = FarFajrIcons.Book,
                title = "Simpan riwayat bacaan",
                checked = state.saveReadingHistory,
                onCheckedChange = { state.saveReadingHistory = it },
            )
            SettingsGroupDivider()
            SettingsSwitchRow(
                icon = FarFajrIcons.Search,
                title = "Simpan pencarian",
                checked = state.saveSearchHistory,
                onCheckedChange = { state.saveSearchHistory = it },
            )
            SettingsGroupDivider()
            SettingsDestructiveRow(
                icon = FarFajrIcons.Trash,
                title = "Hapus riwayat bacaan…",
                onClick = { onPlaceholder("Penghapusan riwayat bacaan akan hadir di pembaruan berikutnya.") },
            )
        }
        Text(
            text = "Jika riwayat dibaca mati, bacaan yang dibuka tidak dicatat.",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun StorageLegendRow(color: Color, label: String, size: String) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = size,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                fontFeatureSettings = "tnum",
            ),
            color = colors.textPrimary,
        )
    }
}
