package id.farfajr.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import id.farfajr.core.designsystem.components.FarFajrSearchField
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.designsystem.components.rememberHapticTick
import id.farfajr.core.sholawat.SholawatCatalog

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
        subtitle = "Metode hisab, ihtiyati, format jam",
        icon = FarFajrIcons.Clock,
        keywords = listOf(
            "waktu", "sholat", "salat", "metode", "hisab", "fajr", "subuh", "isya", "maghrib", "ashar", "asar",
            "imsak", "dhuha", "ihtiyati", "format", "jam", "24", "12", "standar", "koreksi", "ketinggian", "preset",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Location,
        title = "Lokasi",
        subtitle = "GPS, lokasi manual, zona waktu",
        icon = FarFajrIcons.Location,
        keywords = listOf(
            "lokasi", "gps", "lintang", "bujur", "koordinat", "ketinggian", "elevasi", "zona waktu", "timezone",
            "manual", "kecamatan", "kota", "daerah",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Appearance,
        title = "Tampilan",
        subtitle = "Tema, Beranda, kartu, bilah tab",
        icon = FarFajrIcons.Tune,
        keywords = listOf(
            "tampilan", "tema", "hero", "beranda", "kartu", "pintasan", "bilah", "tab", "navigasi", "ikon", "gerak",
            "animasi", "marquee", "lokasi", "kaca", "glass", "latar", "warna", "layar", "getar",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Notifications,
        title = "Notifikasi & Adzan",
        subtitle = "Pengingat waktu sholat & mode suara",
        icon = FarFajrIcons.Bell,
        keywords = listOf(
            "notifikasi", "adzan", "alarm", "suara", "getar", "diam", "subuh", "dzuhur", "zuhur", "ashar", "maghrib",
            "isya", "imsak", "jumat", "pengingat",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Performance,
        title = "Performa",
        subtitle = "Animasi dan efek kaca",
        icon = FarFajrIcons.Speed,
        keywords = listOf(
            "performa", "animasi", "efek", "kaca", "blur", "lensa", "kromatik", "highlight", "tab", "marquee",
            "getar", "kualitas", "render", "ringan", "hemat", "seimbang", "maksimal", "kustom", "tes",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.General,
        title = "Umum",
        subtitle = "Bahasa, kalender, format jam, tautan",
        icon = FarFajrIcons.Settings,
        keywords = listOf(
            "umum", "bahasa", "indonesia", "kalender", "hijriah", "hijri", "tanggal", "zona", "format", "jam",
            "standar", "imsak", "dhuha", "pengingat", "pembaruan", "urutan", "bacaan", "tautan", "faq", "panduan",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Data,
        title = "Data",
        subtitle = "Penyimpanan, cache, cadangan",
        icon = FarFajrIcons.Database,
        keywords = listOf(
            "data", "penyimpanan", "storage", "cache", "unduhan", "gambar", "cadangan", "backup", "pulihkan",
            "impor", "riwayat", "pencarian", "hapus", "kosongkan", "audio", "adzan",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Diagnostics,
        title = "Diagnostik",
        subtitle = "Izin, alarm, uji notifikasi",
        icon = FarFajrIcons.Shield,
        keywords = listOf(
            "izin", "diagnostik", "alarm", "exact", "baterai", "optimasi", "tes", "notifikasi", "aplikasi", "oem",
        ),
    ),
)

@Composable
internal fun SettingsHubPage(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenPage: (SettingsPage) -> Unit,
    catalog: SholawatCatalog?,
    onBackup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val trimmed = query.trim().lowercase()
    val packageInfo = catalog?.info
    val sholawatSubtitle = if (packageInfo != null) {
        "${packageInfo.readingCount} bacaan · v${packageInfo.packageVersion} · offline"
    } else {
        "Paket konten lokal · offline"
    }
    val results = if (trimmed.isEmpty()) {
        emptyList()
    } else {
        SettingsDestinations.filter { destination ->
            destination.title.lowercase().contains(trimmed) ||
                destination.subtitle.lowercase().contains(trimmed) ||
                destination.keywords.any { it.contains(trimmed) || trimmed.contains(it) }
        }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FarFajrSpacing.ScreenMargin)
            .padding(top = 4.dp, bottom = FarFajrSpacing.Giant),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Spacer(Modifier.height(44.dp))
        Text(
            text = "Pengaturan",
            style = MaterialTheme.typography.displayLarge,
            color = colors.textPrimary,
            modifier = Modifier.padding(top = 6.dp),
        )
        FarFajrSearchField(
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
                    modifier = Modifier.padding(horizontal = FarFajrSpacing.Sm, vertical = FarFajrSpacing.Lg),
                )
            } else {
                SettingsSectionHeader(title = "Bagian")
                SettingsDestinationsCard(destinations = results, onOpenPage = onOpenPage)
            }
        } else {
            SettingsSectionHeader(title = "Akun far-fajr")
            AccountCard(onBackup = onBackup)

            SettingsGroupCard {
                HubNavRow(SettingsDestinations[0], onOpenPage)
                HubNavRow(SettingsDestinations[1], onOpenPage)
            }

            SettingsGroupCard {
                HubNavRow(SettingsDestinations[2], onOpenPage)
                HubNavRow(SettingsDestinations[3], onOpenPage)
                HubNavRow(SettingsDestinations[4], onOpenPage)
            }

            SettingsGroupCard {
                HubNavRow(SettingsDestinations[5], onOpenPage)
                HubNavRow(SettingsDestinations[6], onOpenPage)
                HubNavRow(SettingsDestinations[7], onOpenPage)
            }

            SettingsSectionHeader(title = "Sumber & layanan")
            SettingsGroupCard {
                ServiceRow(
                    icon = FarFajrIcons.Book,
                    circleColor = colors.heroTop,
                    title = "Buku Sholawat Nusantara",
                    subtitle = sholawatSubtitle,
                    buttonText = "Detail",
                    onClick = { onOpenPage(SettingsPage.PackageDetail) },
                )
                SettingsGroupDivider(start = 62.dp)
                ServiceRow(
                    icon = FarFajrIcons.Moon,
                    circleColor = colors.heroBottom,
                    title = "Hisab & Kalender",
                    subtitle = "Rust core · Hijriah Umm al-Qura",
                    buttonText = "Info",
                    onClick = { onOpenPage(SettingsPage.Sources) },
                )
            }

            SettingsGroupCard {
                SettingsNavRow(
                    icon = FarFajrIcons.Info,
                    title = "Info far-fajr",
                    trailingText = "Versi 0.2.0-poc",
                    onClick = { onOpenPage(SettingsPage.About) },
                )
            }
        }
    }
}

@Composable
private fun HubNavRow(destination: SettingsDestination, onOpenPage: (SettingsPage) -> Unit) {
    SettingsNavRow(
        icon = destination.icon,
        title = destination.title,
        onClick = { onOpenPage(destination.page) },
    )
}

@Composable
private fun SettingsDestinationsCard(
    destinations: List<SettingsDestination>,
    onOpenPage: (SettingsPage) -> Unit,
) {
    SettingsGroupCard {
        destinations.forEachIndexed { index, destination ->
            HubNavRow(destination, onOpenPage)
            if (index < destinations.lastIndex) SettingsGroupDivider()
        }
    }
}

@Composable
private fun AccountCard(onBackup: () -> Unit) {
    val colors = FarFajrTheme.colors
    FarFajrCard(
        shape = RoundedCornerShape(FarFajrRadius.Lg),
        contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Lg),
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
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "far-fajr",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.W700),
                    color = colors.textPrimary,
                )
                Text(
                    text = "Tanpa akun. Jadwal, bacaan, dan pengaturanmu tersimpan lokal di perangkat ini.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                    color = colors.textSecondary,
                )
            }
        }
        FarFajrTonalButton(
            text = "Cadangkan data lokal",
            icon = FarFajrIcons.Cloud,
            onClick = onBackup,
            modifier = Modifier.fillMaxWidth(),
            containerColor = colors.canvas,
            contentColor = colors.textPrimary,
            minHeight = 44.dp,
        )
    }
}

@Composable
private fun ServiceRow(
    icon: ImageVector,
    circleColor: Color,
    title: String,
    subtitle: String,
    buttonText: String,
    onClick: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) {
                haptic()
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(circleColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.onHero,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(FarFajrSpacing.Md))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.W600,
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 16.sp),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(FarFajrSpacing.Sm))
        SettingsPillButton(
            text = buttonText,
            onClick = onClick,
            modifier = Modifier,
        )
    }
}
