package id.far.diqot.feature.home

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.far.diqot.core.common.formatDisplayTime
import id.far.diqot.core.common.prayerLabel
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.diqotPressScale
import id.far.diqot.core.designsystem.components.rememberHapticTick
import id.far.diqot.core.nativebridge.PrayerDay
import id.far.diqot.core.nativebridge.PrayerSlotKey
import id.far.diqot.core.preferences.CardSize
import id.far.diqot.core.preferences.PrayerTimeFormat

private data class QuickTool(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

/**
 * Tiga alat ibadah harian di Beranda: Kiblat, Tasbih, Kalender —
 * ikon jade + label hitam polos tanpa kartu/kotak latar.
 * Menu lain sudah punya tempatnya sendiri (Majmuk, Alhan, Saya/Pengaturan).
 */
@Composable
internal fun HomeQuickTools(
    onOpenQibla: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tools = listOf(
        QuickTool("Kiblat", DiqotIcons.Compass, onOpenQibla),
        QuickTool("Tasbih", DiqotIcons.Tasbih, onOpenTasbih),
        QuickTool("Kalender", DiqotIcons.Calendar, onOpenCalendar),
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tools.forEach { tool ->
            QuickToolButton(tool = tool, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun QuickToolButton(
    tool: QuickTool,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val haptic = rememberHapticTick()
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(DiqotShapes.Lg)
            .diqotPressScale(interaction, pressedScale = 0.94f)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = {
                    haptic()
                    tool.onClick()
                },
            )
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = tool.icon,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(30.dp),
        )
        Text(
            text = tool.label,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            fontWeight = FontWeight.W600,
            maxLines = 1,
        )
    }
}

/** Daftar jadwal lengkap (dipakai di bottom sheet "Jadwal lengkap"): kartu per waktu, berikutnya ditandai lime. */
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
            .background(colors.surfaceMuted)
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
                    .background(if (isNext) colors.accent else colors.surface),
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
