package id.far.diqot.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotScaffold
import id.far.diqot.core.designsystem.components.DiqotSearchField

internal enum class SettingsPage {
    Root, Location, Prayer, Notifications, Diagnostics, Appearance, General, Performance, Data, About,
    Help, PackageDetail, Sources, Privacy, Licenses,
}

internal data class SettingsDestination(
    val page: SettingsPage,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val keywords: List<String>,
)

internal val SettingsDestinations = listOf(
    SettingsDestination(
        page = SettingsPage.Prayer,
        title = "Waktu Sholat",
        subtitle = "Metode hisab & parameter lanjutan",
        icon = DiqotIcons.Clock,
        keywords = listOf(
            "waktu", "sholat", "salat", "metode", "hisab", "fajr", "subuh", "isya", "maghrib", "ashar", "asar",
            "imsak", "dhuha", "ihtiyati", "koreksi", "ketinggian", "preset", "lanjutan", "parameter",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Notifications,
        title = "Notifikasi & Adzan",
        subtitle = "Mode per waktu & pengingat",
        icon = DiqotIcons.Bell,
        keywords = listOf(
            "notifikasi", "adzan", "alarm", "suara", "getar", "senyap", "diam", "subuh", "dzuhur", "zuhur",
            "ashar", "maghrib", "isya", "imsak", "jumat", "pengingat", "pra-adzan", "jarak",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Location,
        title = "Lokasi",
        subtitle = "Otomatis mengikuti lokasi perangkat",
        icon = DiqotIcons.Location,
        keywords = listOf(
            "lokasi", "gps", "otomatis", "lintang", "bujur", "koordinat", "ketinggian", "elevasi", "zona waktu",
            "timezone", "kecamatan", "kota", "daerah", "desa",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Appearance,
        title = "Tampilan",
        subtitle = "Tema, hero, jadwal, jam, bilah tab",
        icon = DiqotIcons.Tune,
        keywords = listOf(
            "tampilan", "tema", "terang", "gelap", "hero", "beranda", "gauge", "latar", "jadwal", "jam", "12", "24",
            "format", "standar", "imsak", "dhuha", "kartu", "ukuran", "geser", "berikutnya", "tab", "navigasi",
            "nama tab", "lanjutkan", "layar",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Performance,
        title = "Performa",
        subtitle = "Mode, efek, dan tes ponsel",
        icon = DiqotIcons.Speed,
        keywords = listOf(
            "performa", "animasi", "efek", "kaca", "blur", "lensa", "kromatik", "highlight", "kilau", "tab", "marquee",
            "getar", "kualitas", "render", "ringan", "hemat", "seimbang", "maksimal", "kustom", "tes", "fps",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.General,
        title = "Umum",
        subtitle = "Tanggal, letak bacaan, bantuan",
        icon = DiqotIcons.Settings,
        keywords = listOf(
            "umum", "tanggal", "zona", "hijriah", "letak", "bacaan", "kumpulan", "urutan", "panduan", "faq", "bantuan",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Data,
        title = "Data",
        subtitle = "Penyimpanan, paket konten, cadangan",
        icon = DiqotIcons.Database,
        keywords = listOf(
            "data", "penyimpanan", "storage", "cache", "paket", "konten", "majmuk", "cadangan", "backup",
            "pulihkan", "impor", "riwayat", "hapus", "catatan",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Diagnostics,
        title = "Diagnostik",
        subtitle = "Izin, alarm, uji notifikasi",
        icon = DiqotIcons.Shield,
        keywords = listOf(
            "izin", "diagnostik", "alarm", "tepat", "baterai", "optimasi", "tes", "notifikasi", "aplikasi", "oem",
        ),
    ),
)

internal fun settingsDestinationFor(page: SettingsPage): SettingsDestination? =
    SettingsDestinations.firstOrNull { it.page == page }

@Composable
internal fun SettingsHubPage(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenPage: (SettingsPage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "—" }
    }
    val trimmed = query.trim().lowercase()
    val results = if (trimmed.isEmpty()) {
        emptyList()
    } else {
        SettingsDestinations.filter { destination ->
            destination.title.lowercase().contains(trimmed) ||
                destination.subtitle.lowercase().contains(trimmed) ||
                destination.keywords.any { it.contains(trimmed) || trimmed.contains(it) }
        }
    }

    DiqotScaffold(
        modifier = modifier,
        topPadding = 52.dp,
        bottomInset = DiqotSpacing.Giant,
        jadeTopGradient = true,
    ) {
        Text(
            text = "Pengaturan",
            style = MaterialTheme.typography.displayLarge,
            color = colors.textPrimary,
        )
        DiqotSearchField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = "Cari di pengaturan",
        )

        if (trimmed.isNotEmpty()) {
            if (results.isEmpty()) {
                Text(
                    text = "Tidak ada yang cocok dengan “${query.trim()}”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = DiqotSpacing.Sm, vertical = DiqotSpacing.Lg),
                )
            } else {
                SettingsSectionHeader(title = "Hasil")
                SettingsDestinationsCard(destinations = results, onOpenPage = onOpenPage)
            }
        } else {
            HubGroup(
                title = "Ibadah",
                pages = listOf(SettingsPage.Prayer, SettingsPage.Notifications, SettingsPage.Location),
                onOpenPage = onOpenPage,
            )
            HubGroup(
                title = "Tampilan",
                pages = listOf(SettingsPage.Appearance, SettingsPage.Performance),
                onOpenPage = onOpenPage,
            )
            HubGroup(
                title = "Sistem",
                pages = listOf(SettingsPage.General, SettingsPage.Data, SettingsPage.Diagnostics),
                onOpenPage = onOpenPage,
            )
            SettingsGroupCard {
                SettingsNavRow(
                    icon = DiqotIcons.Info,
                    title = "Info Diqot",
                    trailingText = "Versi $versionName",
                    onClick = { onOpenPage(SettingsPage.About) },
                )
            }
        }
    }
}

@Composable
private fun HubGroup(
    title: String,
    pages: List<SettingsPage>,
    onOpenPage: (SettingsPage) -> Unit,
) {
    SettingsSectionHeader(title = title)
    SettingsDestinationsCard(
        destinations = pages.mapNotNull(::settingsDestinationFor),
        onOpenPage = onOpenPage,
    )
}

@Composable
private fun SettingsDestinationsCard(
    destinations: List<SettingsDestination>,
    onOpenPage: (SettingsPage) -> Unit,
) {
    SettingsGroupCard {
        destinations.forEachIndexed { index, destination ->
            SettingsNavRow(
                icon = destination.icon,
                title = destination.title,
                subtitle = destination.subtitle,
                onClick = { onOpenPage(destination.page) },
            )
            if (index < destinations.lastIndex) SettingsGroupDivider()
        }
    }
}
