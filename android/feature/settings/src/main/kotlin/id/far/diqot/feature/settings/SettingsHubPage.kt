package id.far.diqot.feature.settings

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotIconTileSize
import id.far.diqot.core.designsystem.components.DiqotIconCircle
import id.far.diqot.core.designsystem.components.DiqotIconTile
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotScaffold
import id.far.diqot.core.designsystem.components.DiqotSearchField
import id.far.diqot.core.designsystem.components.DiqotTonalButton
import id.far.diqot.core.designsystem.components.diqotPressScale
import id.far.diqot.core.designsystem.components.rememberHapticTick
import id.far.diqot.core.sholawat.SholawatCatalog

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
        icon = DiqotIcons.Clock,
        keywords = listOf(
            "waktu", "sholat", "salat", "metode", "hisab", "fajr", "subuh", "isya", "maghrib", "ashar", "asar",
            "imsak", "dhuha", "ihtiyati", "format", "jam", "24", "12", "standar", "koreksi", "ketinggian", "preset",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Location,
        title = "Lokasi",
        subtitle = "Otomatis mengikuti lokasi perangkat",
        icon = DiqotIcons.Location,
        keywords = listOf(
            "lokasi", "gps", "otomatis", "lintang", "bujur", "koordinat", "ketinggian", "elevasi", "zona waktu",
            "timezone", "kecamatan", "kota", "daerah",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Appearance,
        title = "Tampilan",
        subtitle = "Tema, Beranda, kartu, bilah tab",
        icon = DiqotIcons.Tune,
        keywords = listOf(
            "tampilan", "tema", "hero", "beranda", "kartu", "pintasan", "bilah", "tab", "navigasi", "ikon", "gerak",
            "animasi", "marquee", "lokasi", "kaca", "glass", "latar", "warna", "layar", "getar",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Notifications,
        title = "Notifikasi & Adzan",
        subtitle = "Pengingat waktu sholat & mode suara",
        icon = DiqotIcons.Bell,
        keywords = listOf(
            "notifikasi", "adzan", "alarm", "suara", "getar", "diam", "subuh", "dzuhur", "zuhur", "ashar", "maghrib",
            "isya", "imsak", "jumat", "pengingat",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Performance,
        title = "Performa",
        subtitle = "Animasi dan efek kaca",
        icon = DiqotIcons.Speed,
        keywords = listOf(
            "performa", "animasi", "efek", "kaca", "blur", "lensa", "kromatik", "highlight", "tab", "marquee",
            "getar", "kualitas", "render", "ringan", "hemat", "seimbang", "maksimal", "kustom", "tes",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.General,
        title = "Umum",
        subtitle = "Bahasa, kalender, format jam, tautan",
        icon = DiqotIcons.Settings,
        keywords = listOf(
            "umum", "bahasa", "indonesia", "kalender", "hijriah", "hijri", "tanggal", "zona", "format", "jam",
            "standar", "imsak", "dhuha", "pengingat", "pembaruan", "urutan", "bacaan", "tautan", "faq", "panduan",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Data,
        title = "Data",
        subtitle = "Penyimpanan, cache, cadangan",
        icon = DiqotIcons.Database,
        keywords = listOf(
            "data", "penyimpanan", "storage", "cache", "unduhan", "gambar", "cadangan", "backup", "pulihkan",
            "impor", "riwayat", "pencarian", "hapus", "kosongkan", "audio", "adzan",
        ),
    ),
    SettingsDestination(
        page = SettingsPage.Diagnostics,
        title = "Diagnostik",
        subtitle = "Izin, alarm, uji notifikasi",
        icon = DiqotIcons.Shield,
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
    val colors = DiqotTheme.colors
    val trimmed = query.trim().lowercase()
    val totalReadings = catalog?.readings()?.size
    val sholawatSubtitle = if (totalReadings != null) {
        "$totalReadings bacaan · paket konten · offline"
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
                SettingsSectionHeader(title = "Bagian")
                SettingsDestinationsCard(destinations = results, onOpenPage = onOpenPage)
            }
        } else {
            SettingsSectionHeader(title = "Akun Diqot")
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
                    icon = DiqotIcons.Book,
                    title = "Buku Sholawat Nusantara",
                    subtitle = sholawatSubtitle,
                    buttonText = "Detail",
                    onClick = { onOpenPage(SettingsPage.PackageDetail) },
                )
                SettingsGroupDivider(start = 64.dp)
                ServiceRow(
                    icon = DiqotIcons.Moon,
                    title = "Hisab & Kalender",
                    subtitle = "Rust core · Hijriah Umm al-Qura",
                    buttonText = "Info",
                    onClick = { onOpenPage(SettingsPage.Sources) },
                )
            }

            SettingsGroupCard {
                SettingsNavRow(
                    icon = DiqotIcons.Info,
                    title = "Info Diqot",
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
    val colors = DiqotTheme.colors
    DiqotCard(
        contentPadding = PaddingValues(DiqotSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Lg),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DiqotIconTile(
                icon = DiqotIcons.Sun,
                size = DiqotIconTileSize.Large,
                containerColor = colors.primary,
                tint = colors.onPrimary,
            )
            Spacer(Modifier.width(DiqotSpacing.Md))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Diqot",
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
        DiqotTonalButton(
            text = "Cadangkan data lokal",
            icon = DiqotIcons.Cloud,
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
    title: String,
    subtitle: String,
    buttonText: String,
    onClick: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val haptic = rememberHapticTick()
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .diqotPressScale(interaction, pressedScale = 0.99f)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = {
                    haptic()
                    onClick()
                },
            )
            .padding(horizontal = DiqotSpacing.Lg, vertical = DiqotSpacing.Xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiqotIconCircle(
            icon = icon,
            size = DiqotIconTileSize.Small,
            containerColor = colors.primary,
            tint = colors.onPrimary,
        )
        Spacer(Modifier.width(DiqotSpacing.Md))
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
        Spacer(Modifier.width(DiqotSpacing.Sm))
        SettingsPillLabel(text = buttonText)
    }
}
