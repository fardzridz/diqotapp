package id.farfajr.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrCircleArrow
import id.farfajr.core.designsystem.components.FarFajrGlassCircleButton
import id.farfajr.core.designsystem.components.FarFajrGlassPillButton
import id.farfajr.core.designsystem.components.FarFajrIconCircle
import id.farfajr.core.designsystem.components.FarFajrIconTile
import id.farfajr.core.designsystem.components.FarFajrInfoDialog
import id.farfajr.core.designsystem.components.FarFajrInsetDivider
import id.farfajr.core.designsystem.components.FarFajrOverline
import id.farfajr.core.designsystem.components.FarFajrStatNumber
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.preferences.UserSettings
import id.farfajr.core.sholawat.SholawatUserState

/**
 * Tab "Saya" gaya halaman You Auvalys: tombol kaca info & pengaturan di kanan atas,
 * header profil lokal, pill kaca, kartu koleksi sholawat, hub pengaturan, dan kartu tentang.
 */
@Composable
fun ProfileScreen(
    settings: UserSettings,
    sholawatUserState: SholawatUserState,
    onOpenSettings: () -> Unit,
    onOpenSholawat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    var showAbout by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = FarFajrSpacing.ScreenMargin,
            end = FarFajrSpacing.ScreenMargin,
            top = FarFajrSpacing.Xs,
            bottom = FarFajrSpacing.BottomNavSpace,
        ),
        verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Lg),
    ) {
        item(key = "actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FarFajrGlassCircleButton(
                    icon = FarFajrIcons.Info,
                    contentDescription = "Tentang aplikasi",
                    onClick = { showAbout = true },
                )
                Spacer(Modifier.width(FarFajrSpacing.Xs))
                FarFajrGlassCircleButton(
                    icon = FarFajrIcons.Settings,
                    contentDescription = "Pengaturan",
                    onClick = onOpenSettings,
                )
            }
        }

        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FarFajrIconCircle(
                    icon = FarFajrIcons.PersonOutline,
                    size = 64.dp,
                    containerColor = colors.surfaceMuted,
                    tint = colors.textSecondary,
                    iconSize = 30.dp,
                )
                Spacer(Modifier.width(FarFajrSpacing.Lg))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Saya",
                        style = MaterialTheme.typography.displayLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Tersimpan lokal di perangkat ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        item(key = "glass-pills") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
            ) {
                FarFajrGlassPillButton(
                    text = "Lokasi",
                    icon = FarFajrIcons.Location,
                    onClick = onOpenSettings,
                )
                FarFajrGlassPillButton(
                    text = "Buku Sholawat",
                    icon = FarFajrIcons.Book,
                    onClick = onOpenSholawat,
                )
            }
        }

        item(key = "collection") {
            val favorites = sholawatUserState.favorites.size
            val bookmarks = sholawatUserState.bookmarks.size
            val history = sholawatUserState.history.size
            val isEmpty = favorites == 0 && bookmarks == 0 && history == 0
            FarFajrCard(
                onClick = onOpenSholawat,
                contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
                verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        FarFajrOverline(text = "Koleksi sholawat")
                        Text(
                            text = if (isEmpty) "Belum ada bacaan tersimpan" else "Bacaan tersimpan di perangkat",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                    }
                    Spacer(Modifier.width(FarFajrSpacing.Sm))
                    FarFajrCircleArrow(
                        icon = FarFajrIcons.ChevronRight,
                        contentDescription = "Buka Buku Sholawat",
                        onClick = onOpenSholawat,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(FarFajrSpacing.Md),
                ) {
                    ProfileStat(value = favorites, label = "Favorit", modifier = Modifier.weight(1f))
                    ProfileStat(value = bookmarks, label = "Bookmark", modifier = Modifier.weight(1f))
                    ProfileStat(value = history, label = "Riwayat", modifier = Modifier.weight(1f))
                }
            }
        }

        item(key = "settings-hub") {
            FarFajrCard(
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                ProfileSettingsRow(
                    icon = FarFajrIcons.Location,
                    title = "Lokasi & jadwal",
                    subtitle = settings.location.name,
                    onClick = onOpenSettings,
                )
                FarFajrInsetDivider(start = 58.dp, end = FarFajrSpacing.Lg)
                ProfileSettingsRow(
                    icon = FarFajrIcons.Bell,
                    title = "Notifikasi & adzan",
                    subtitle = "${settings.notifications.activeCount()} dari 6 waktu aktif",
                    onClick = onOpenSettings,
                )
                FarFajrInsetDivider(start = 58.dp, end = FarFajrSpacing.Lg)
                ProfileSettingsRow(
                    icon = FarFajrIcons.Tune,
                    title = "Tampilan & standar waktu",
                    subtitle = "${settings.prayer.timeFormat.label} · ${settings.prayer.timeStandard.label}",
                    onClick = onOpenSettings,
                )
            }
        }

        item(key = "about") {
            FarFajrCard(
                contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
                verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Sm),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FarFajrIconTile(icon = FarFajrIcons.Book, size = 30.dp)
                    Spacer(Modifier.width(FarFajrSpacing.Md))
                    FarFajrOverline(text = "Tentang far-fajr")
                }
                Text(
                    text = "Ibadah harian yang tenang.",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Jadwal sholat, Buku Sholawat, dan pengaturanmu bekerja offline tanpa akun dan tanpa iklan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Versi 0.2.0-poc",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                    )
                    FarFajrTonalButton(
                        text = "Info aplikasi",
                        onClick = { showAbout = true },
                        minHeight = 44.dp,
                        horizontalPadding = FarFajrSpacing.Lg,
                    )
                }
            }
        }
    }

    if (showAbout) {
        FarFajrInfoDialog(
            title = "far-fajr",
            message = "Aplikasi ibadah harian offline: waktu sholat, Buku Sholawat Nusantara, dan pengaturan yang tersimpan di perangkat.\n\nVersi 0.2.0-poc. Konten sholawat edisi awal masih berstatus draf dan belum direview ahli. Font bacaan Amiri dan UI Inter berlisensi SIL OFL 1.1.",
            icon = FarFajrIcons.Book,
            onDismiss = { showAbout = false },
        )
    }
}

@Composable
private fun ProfileStat(value: Int, label: String, modifier: Modifier = Modifier) {
    val colors = FarFajrTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        FarFajrStatNumber(text = value.toString())
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun ProfileSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = FarFajrSpacing.Lg, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FarFajrIconTile(icon = icon, size = 30.dp)
        Spacer(Modifier.width(FarFajrSpacing.Md))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(FarFajrSpacing.Sm))
        Icon(
            imageVector = FarFajrIcons.ChevronRight,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(20.dp),
        )
    }
}
