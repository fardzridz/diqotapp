package id.farfajr.feature.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.nativebridge.PrayerDay
import id.farfajr.core.nativebridge.PrayerSlotKey
import id.farfajr.core.preferences.PrayerTimeFormat

private data class HomeShortcut(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val highlight: Boolean = false,
)

/** Grid pintasan 2 x 2 bergaya kartu aksi cepat pada referensi. */
@Composable
internal fun HomeShortcutGrid(
    onOpenSholawat: () -> Unit,
    onSearchSholawat: () -> Unit,
    onOpenMajelis: () -> Unit,
    majelisEnabled: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = listOf(
        listOf(
            HomeShortcut("Buku Sholawat", FarFajrIcons.Book, onOpenSholawat, highlight = true),
            HomeShortcut("Cari Sholawat", FarFajrIcons.Search, onSearchSholawat),
        ),
        listOf(
            HomeShortcut("Majelis", FarFajrIcons.List, onOpenMajelis, enabled = majelisEnabled),
            HomeShortcut("Pengaturan", FarFajrIcons.Settings, onOpenSettings),
        ),
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { shortcut ->
                    ShortcutTile(shortcut = shortcut, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ShortcutTile(
    shortcut: HomeShortcut,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val enabled = shortcut.enabled
    FarFajrCard(
        onClick = if (enabled) shortcut.onClick else null,
        modifier = modifier,
        shape = RoundedCornerShape(FarFajrRadius.Lg),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = shortcut.label,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) colors.textPrimary else colors.textTertiary,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(FarFajrSpacing.Sm))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(FarFajrRadius.Sm))
                    .background(if (shortcut.highlight) colors.accentSoft else colors.surfaceMuted),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = shortcut.icon,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Kartu fitur Buku Sholawat (analog kartu "Quran completion" pada referensi). */
@Composable
internal fun SholawatFeatureCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    FarFajrCard(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(FarFajrRadius.Lg),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Buku Sholawat Nusantara",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentText,
                )
                Text(
                    text = "Sholawat & doa harian",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Arab, latin, dan arti — tersimpan offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(FarFajrSpacing.Md))
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(colors.heroTop, colors.heroBottom))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = FarFajrIcons.Book,
                    contentDescription = null,
                    tint = colors.heroAccent,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

/** Daftar jadwal hari ini: kartu per waktu, waktu berikutnya ditandai aksen lime. */
@Composable
internal fun HomeScheduleSection(
    schedule: PrayerDay,
    nowEpochSeconds: Long,
    nextEpochSeconds: Long?,
    isFriday: Boolean,
    timeFormat: PrayerTimeFormat,
    standardLabel: String,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = "Jadwal hari ini",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = "Imsak hingga Isya · $standardLabel",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            schedule.slots.forEach { slot ->
                val isNext = nextEpochSeconds == slot.epochSeconds
                val isPast = slot.epochSeconds < nowEpochSeconds && !isNext
                ScheduleRow(
                    label = prayerLabel(slot, isFriday),
                    timeText = formatDisplayTime(slot.displayHhmm, timeFormat),
                    icon = slotIcon(slot.key),
                    isNext = isNext,
                    isPast = isPast,
                )
            }
        }
    }
}

@Composable
private fun ScheduleRow(
    label: String,
    timeText: String,
    icon: ImageVector,
    isNext: Boolean,
    isPast: Boolean,
) {
    val colors = FarFajrTheme.colors
    val rowShape = RoundedCornerShape(FarFajrRadius.Lg)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(colors.surface)
            .heightIn(min = 54.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .alpha(if (isPast) 0.42f else 1f)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(FarFajrRadius.Sm))
                    .background(if (isNext) colors.heroAccent else colors.surfaceMuted),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isNext) colors.onAccent else colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(FarFajrSpacing.Md))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isNext) FontWeight.W700 else FontWeight.W600,
                color = colors.textPrimary,
                maxLines = 1,
            )
            if (isNext) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(FarFajrRadius.Pill))
                        .background(colors.accentSoft)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "Berikutnya",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentText,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = timeText,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = if (isNext) FontWeight.W700 else FontWeight.W600,
                color = colors.textPrimary,
            )
        }
    }
}

/** Ikon waktu sholat untuk baris hero & daftar jadwal. */
internal fun slotIcon(key: PrayerSlotKey): ImageVector = when (key) {
    PrayerSlotKey.Imsak -> FarFajrIcons.Moon
    PrayerSlotKey.Fajr -> FarFajrIcons.Cloud
    PrayerSlotKey.Sunrise -> FarFajrIcons.Sunset
    PrayerSlotKey.Dhuha -> FarFajrIcons.Sun
    PrayerSlotKey.Dhuhr -> FarFajrIcons.Sun
    PrayerSlotKey.Asr -> FarFajrIcons.CloudSun
    PrayerSlotKey.Maghrib -> FarFajrIcons.Sunset
    PrayerSlotKey.Isha -> FarFajrIcons.Moon
}

@Composable
internal fun HomeErrorCard(message: String, modifier: Modifier = Modifier) {
    val colors = FarFajrTheme.colors
    FarFajrCard(modifier = modifier, verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Xs)) {
        Text(
            text = "Jadwal belum bisa dihitung",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
    }
}

@Composable
internal fun HomeFootnote(
    methodSummary: String?,
    error: String?,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(FarFajrSpacing.Xs)) {
        if (methodSummary != null) {
            Text(
                text = methodSummary,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )
        }
        if (error != null) {
            Text(
                text = "Jadwal besok belum tersedia: $error",
                style = MaterialTheme.typography.bodySmall,
                color = colors.error,
            )
        }
        Text(
            text = "Dihitung offline oleh Rust core di perangkat ini.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
        )
    }
}
