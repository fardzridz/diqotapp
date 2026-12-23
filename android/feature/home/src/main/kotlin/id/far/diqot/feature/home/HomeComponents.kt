package id.far.diqot.feature.home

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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.far.diqot.core.common.formatDisplayTime
import id.far.diqot.core.common.prayerLabel
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotIconTileSize
import id.far.diqot.core.designsystem.components.DiqotIconTile
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.diqotPressScale
import id.far.diqot.core.designsystem.components.rememberHapticTick
import id.far.diqot.core.nativebridge.PrayerDay
import id.far.diqot.core.nativebridge.PrayerSlotKey
import id.far.diqot.core.preferences.CardSize
import id.far.diqot.core.preferences.PrayerTimeFormat
import id.far.diqot.core.preferences.ShortcutCardStyle
import id.far.diqot.core.preferences.ShortcutTheme

private data class HomeShortcut(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val highlight: Boolean = false,
)

/** Grid pintasan 2 kolom bergaya kartu aksi cepat; baris terakhir Pengaturan penuh. */
@Composable
internal fun HomeShortcutGrid(
    onOpenSholawat: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenSettings: () -> Unit,
    cardStyle: ShortcutCardStyle,
    cardTheme: ShortcutTheme,
    modifier: Modifier = Modifier,
) {
    val rows = listOf(
        listOf(
            HomeShortcut("Buku Sholawat", DiqotIcons.Book, onOpenSholawat, highlight = true),
            HomeShortcut("Kalender", DiqotIcons.Calendar, onOpenCalendar),
        ),
        listOf(
            HomeShortcut("Kiblat", DiqotIcons.Compass, onOpenQibla),
            HomeShortcut("Tasbih", DiqotIcons.Tasbih, onOpenTasbih),
        ),
        listOf(
            HomeShortcut("Pengaturan", DiqotIcons.Settings, onOpenSettings),
        ),
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { shortcut ->
                    ShortcutTile(
                        shortcut = shortcut,
                        cardStyle = cardStyle,
                        cardTheme = cardTheme,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private data class ShortcutVisuals(
    val background: Brush,
    val contentColor: Color,
    val iconContainer: Color,
    val iconTint: Color,
)

@Composable
private fun ShortcutTile(
    shortcut: HomeShortcut,
    cardStyle: ShortcutCardStyle,
    cardTheme: ShortcutTheme,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val enabled = shortcut.enabled
    val haptic = rememberHapticTick()
    val interaction = remember { MutableInteractionSource() }
    val visuals = when (cardTheme) {
        ShortcutTheme.Jade -> ShortcutVisuals(
            background = if (cardStyle == ShortcutCardStyle.Glass) {
                Brush.verticalGradient(listOf(colors.heroTop, colors.heroBottom))
            } else {
                SolidColor(colors.heroBottom)
            },
            contentColor = colors.onHero,
            iconContainer = colors.onHero.copy(alpha = 0.14f),
            iconTint = colors.accent,
        )
        ShortcutTheme.Neutral -> ShortcutVisuals(
            background = if (cardStyle == ShortcutCardStyle.Glass) {
                Brush.verticalGradient(listOf(colors.surface, colors.surfaceMuted))
            } else {
                SolidColor(colors.surface)
            },
            contentColor = colors.textPrimary,
            iconContainer = if (shortcut.highlight) colors.primaryContainer else colors.surfaceMuted,
            iconTint = if (shortcut.highlight) colors.onPrimaryContainer else colors.textPrimary,
        )
        ShortcutTheme.Night -> ShortcutVisuals(
            background = if (cardStyle == ShortcutCardStyle.Glass) {
                Brush.verticalGradient(listOf(colors.nightStart, colors.nightEnd))
            } else {
                SolidColor(colors.nightStart)
            },
            contentColor = colors.onNight,
            iconContainer = colors.onNight.copy(alpha = 0.14f),
            iconTint = colors.onNight,
        )
    }
    val clickModifier = if (enabled) {
        Modifier
            .diqotPressScale(interaction, pressedScale = 0.985f)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = {
                    haptic()
                    shortcut.onClick()
                },
            )
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(DiqotShapes.Lg)
            .background(visuals.background)
            .then(clickModifier)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .alpha(if (enabled) 1f else 0.45f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = shortcut.label,
                style = MaterialTheme.typography.titleSmall,
                color = visuals.contentColor,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(DiqotSpacing.Sm))
            DiqotIconTile(
                icon = shortcut.icon,
                size = DiqotIconTileSize.Small,
                containerColor = visuals.iconContainer,
                tint = visuals.iconTint,
            )
        }
    }
}

/** Kartu fitur Buku Sholawat (analog kartu "Quran completion" pada referensi). */
@Composable
internal fun SholawatFeatureCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    DiqotCard(
        onClick = onClick,
        modifier = modifier,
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
                    color = colors.primary,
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
            Spacer(Modifier.width(DiqotSpacing.Md))
            DiqotIconTile(
                icon = DiqotIcons.Book,
                size = DiqotIconTileSize.Hero,
                tint = colors.accent,
                brush = Brush.linearGradient(listOf(colors.heroTop, colors.heroBottom)),
            )
        }
    }
}

/** Daftar jadwal hari ini: kartu per waktu, waktu berikutnya ditandai aksen lime. */
@Composable
internal fun HomeScheduleSection(
    schedule: PrayerDay,
    title: String,
    nowEpochSeconds: Long,
    nextEpochSeconds: Long?,
    isToday: Boolean,
    isFriday: Boolean,
    timeFormat: PrayerTimeFormat,
    standardLabel: String,
    showImsakDhuha: Boolean,
    markNextPrayer: Boolean,
    cardSize: CardSize,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val visibleSlots = schedule.slots.filter { slot ->
        showImsakDhuha || (slot.key != PrayerSlotKey.Imsak && slot.key != PrayerSlotKey.Dhuha)
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = (if (showImsakDhuha) "Imsak hingga Isya" else "Subuh hingga Isya") + " · $standardLabel",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            visibleSlots.forEach { slot ->
                val isNext = markNextPrayer && isToday && nextEpochSeconds == slot.epochSeconds
                val isPast = isToday && slot.epochSeconds < nowEpochSeconds && !isNext
                ScheduleRow(
                    label = prayerLabel(slot, isFriday),
                    timeText = formatDisplayTime(slot.displayHhmm, timeFormat),
                    icon = slotIcon(slot.key),
                    isNext = isNext,
                    isPast = isPast,
                    cardSize = cardSize,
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
    cardSize: CardSize,
) {
    val colors = DiqotTheme.colors
    val rowShape = DiqotShapes.Lg
    val minHeight = when (cardSize) {
        CardSize.Small -> 46.dp
        CardSize.Medium -> 54.dp
        CardSize.Large -> 64.dp
    }
    val iconSize = when (cardSize) {
        CardSize.Small -> 30.dp
        CardSize.Medium -> 36.dp
        CardSize.Large -> 42.dp
    }
    val verticalPadding = when (cardSize) {
        CardSize.Small -> 5.dp
        CardSize.Medium -> 8.dp
        CardSize.Large -> 11.dp
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(colors.surface)
            .heightIn(min = minHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .alpha(if (isPast) 0.42f else 1f)
                .padding(horizontal = 12.dp, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(DiqotShapes.Sm)
                    .background(if (isNext) colors.accent else colors.surfaceMuted),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isNext) colors.onAccent else colors.textSecondary,
                    modifier = Modifier.size(if (cardSize == CardSize.Large) 21.dp else 18.dp),
                )
            }
            Spacer(Modifier.width(DiqotSpacing.Md))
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
                        .clip(DiqotShapes.Pill)
                        .background(colors.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "Berikutnya",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onPrimaryContainer,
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
    PrayerSlotKey.Imsak -> DiqotIcons.Moon
    PrayerSlotKey.Fajr -> DiqotIcons.Cloud
    PrayerSlotKey.Sunrise -> DiqotIcons.Sunset
    PrayerSlotKey.Dhuha -> DiqotIcons.Sun
    PrayerSlotKey.Dhuhr -> DiqotIcons.Sun
    PrayerSlotKey.Asr -> DiqotIcons.CloudSun
    PrayerSlotKey.Maghrib -> DiqotIcons.Sunset
    PrayerSlotKey.Isha -> DiqotIcons.Moon
}

@Composable
internal fun HomeErrorCard(message: String, modifier: Modifier = Modifier) {
    val colors = DiqotTheme.colors
    DiqotCard(modifier = modifier, verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Xs)) {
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
    val colors = DiqotTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Xs)) {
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
