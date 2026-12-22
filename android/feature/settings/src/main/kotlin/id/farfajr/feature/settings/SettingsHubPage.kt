package id.farfajr.feature.settings

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrShapes
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrScaffold
import id.farfajr.core.designsystem.components.FarFajrSearchField
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.designsystem.components.farFajrPressScale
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
    FarFajrScaffold(
        modifier = modifier,
        topPadding = 52.dp,
        bottomInset = FarFajrSpacing.Giant,
    ) {
        Text(
            text = "Pengaturan",
            style = MaterialTheme.typography.displayLarge,
            color = colors.textPrimary,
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
                SettingsGroupDivider(start = 64.dp)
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
        contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Lg),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(FarFajrShapes.Card)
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
                    style = MaterialTheme.typography.bodySmall,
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
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .farFajrPressScale(interaction, pressedScale = 0.99f)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = {
                    haptic()
                    onClick()
                },
            )
            .padding(horizontal = FarFajrSpacing.Lg, vertical = FarFajrSpacing.Xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(FarFajrShapes.Circle)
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
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(FarFajrSpacing.Sm))
        SettingsPillLabel(text = buttonText)
    }
}
