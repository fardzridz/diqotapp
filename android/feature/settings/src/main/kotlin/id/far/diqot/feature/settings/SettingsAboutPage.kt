package id.far.diqot.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotIconTileSize
import id.far.diqot.core.designsystem.components.DiqotIconTile
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard

@Composable
internal fun SettingsAboutPage(onOpenPage: (SettingsPage) -> Unit, onReplayOnboarding: () -> Unit) {
    val colors = DiqotTheme.colors
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "0.1.0-poc"
    }
    SettingsSubpage(title = "Info Diqot") {
        DiqotCard(
            contentPadding = PaddingValues(DiqotSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DiqotIconTile(
                    icon = DiqotIcons.Sun,
                    size = DiqotIconTileSize.Large,
                    containerColor = colors.primary,
                    tint = colors.onPrimary,
                )
                Spacer(Modifier.width(DiqotSpacing.Md))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Diqot",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.W700),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Digital Miqot · oleh Farid (Far)",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Text(
                        text = "Versi $versionName",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
            Text(
                text = "Aplikasi ibadah harian offline: waktu sholat, Buku Sholawat Nusantara, dan pengaturan yang tersimpan di perangkat.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }

        SettingsSectionHeader(title = "Tentang")
        SettingsGroupCard {
            SettingsNavRow(
                icon = DiqotIcons.Refresh,
                title = "Lihat intro lagi",
                subtitle = "Tampilkan kembali pengenalan fitur & izin",
                onClick = onReplayOnboarding,
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = DiqotIcons.Info,
                title = "Lisensi sumber terbuka",
                subtitle = "Font, ikon, Backdrop, Shapes, dan ilustrasi Storyset",
                onClick = { onOpenPage(SettingsPage.Licenses) },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = DiqotIcons.Shield,
                title = "Kebijakan privasi",
                subtitle = "Tanpa akun, tanpa iklan, tanpa server",
                onClick = { onOpenPage(SettingsPage.Privacy) },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = DiqotIcons.Database,
                title = "Sumber data",
                subtitle = "Hisab lokal, paket sholawat, kalender Hijriah",
                onClick = { onOpenPage(SettingsPage.Sources) },
            )
        }

        Text(
            text = "Konten sholawat edisi awal masih berstatus draf dan belum direview ahli. Parameter hisab perlu validasi ahli falak sebelum dijadikan acuan resmi.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}
