package id.farfajr.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard

@Composable
internal fun SettingsAboutPage(onOpenPage: (SettingsPage) -> Unit) {
    val colors = FarFajrTheme.colors
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "0.1.0-poc"
    }
    SettingsSubpage(title = "Info far-fajr") {
        FarFajrCard(
            shape = RoundedCornerShape(FarFajrRadius.Lg),
            contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(FarFajrRadius.Card))
                        .background(colors.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = FarFajrIcons.Sun,
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(FarFajrSpacing.Md))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "far-fajr",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.W700),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Versi $versionName",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = colors.textSecondary,
                    )
                }
            }
            Text(
                text = "Aplikasi ibadah harian offline: waktu sholat, Buku Sholawat Nusantara, dan pengaturan yang tersimpan di perangkat.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
                color = colors.textSecondary,
            )
        }

        SettingsSectionHeader(title = "Tentang")
        SettingsGroupCard {
            SettingsNavRow(
                icon = FarFajrIcons.Info,
                title = "Lisensi sumber terbuka",
                subtitle = "Font Inter, Amiri, Scheherazade New, dan Backdrop/AndroidLiquidGlass",
                onClick = { onOpenPage(SettingsPage.Licenses) },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = FarFajrIcons.Shield,
                title = "Kebijakan privasi",
                subtitle = "Tanpa akun, tanpa iklan, tanpa server",
                onClick = { onOpenPage(SettingsPage.Privacy) },
            )
            SettingsGroupDivider()
            SettingsNavRow(
                icon = FarFajrIcons.Database,
                title = "Sumber data",
                subtitle = "Hisab lokal, paket sholawat, kalender Hijriah",
                onClick = { onOpenPage(SettingsPage.Sources) },
            )
        }

        Text(
            text = "Konten sholawat edisi awal masih berstatus draf dan belum direview ahli. Parameter hisab perlu validasi ahli falak sebelum dijadikan acuan resmi.",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}
