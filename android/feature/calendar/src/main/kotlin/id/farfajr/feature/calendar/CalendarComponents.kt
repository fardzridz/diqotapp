package id.farfajr.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.farfajr.core.common.formatHijriDate
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrTag
import id.farfajr.core.designsystem.components.rememberHapticTick
import id.farfajr.core.nativebridge.CalendarDayInfo
import id.farfajr.core.nativebridge.CalendarEventKind
import id.farfajr.core.nativebridge.CalendarGregorianDate
import id.farfajr.core.nativebridge.CalendarMonthGrid
import id.farfajr.core.nativebridge.CalendarMonthMode
import id.farfajr.core.nativebridge.CalendarWeekday

@Composable
internal fun CalendarMonthCard(
    grid: CalendarMonthGrid,
    mode: CalendarMonthMode,
    selected: CalendarGregorianDate,
    today: CalendarGregorianDate,
    onSelectDay: (CalendarDayInfo) -> Unit,
) {
    val colors = FarFajrTheme.colors
    val cells: List<CalendarDayInfo?> = remember(grid) {
        buildList {
            repeat(grid.leadingBlanks.toInt()) { add(null) }
            addAll(grid.days)
            val remainder = size % 7
            if (remainder != 0) repeat(7 - remainder) { add(null) }
        }
    }
    FarFajrCard(
        shape = RoundedCornerShape(FarFajrRadius.Lg),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CalendarWeekday.entries.forEach { weekday ->
                Text(
                    text = weekday.shortLabel,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (weekday == CalendarWeekday.Friday) colors.accentText else colors.textTertiary,
                    maxLines = 1,
                )
            }
        }
        cells.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                week.forEach { day ->
                    if (day == null) {
                        Spacer(Modifier.weight(1f).height(58.dp))
                    } else {
                        CalendarDayCell(
                            day = day,
                            primaryDay = if (mode == CalendarMonthMode.Hijri) day.hijri.day else day.gregorian.day,
                            secondaryDay = if (mode == CalendarMonthMode.Hijri) day.gregorian.day else day.hijri.day,
                            isSelected = day.gregorian == selected,
                            isToday = day.gregorian == today,
                            onClick = { onSelectDay(day) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: CalendarDayInfo,
    primaryDay: Int,
    secondaryDay: Int,
    isSelected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val shape = RoundedCornerShape(FarFajrRadius.Md)
    val background = when {
        isToday -> colors.primary
        isSelected -> colors.accentSoft
        else -> colors.canvas
    }
    val primaryColor = when {
        isToday -> colors.onPrimary
        isSelected -> colors.accentText
        else -> colors.textPrimary
    }
    val secondaryColor = when {
        isToday -> colors.onPrimary.copy(alpha = 0.72f)
        else -> colors.textSecondary
    }
    val pasaranColor = when {
        isToday -> colors.onPrimary.copy(alpha = 0.68f)
        isSelected -> colors.accentText.copy(alpha = 0.85f)
        else -> colors.textTertiary
    }
    val dotColor = if (isToday) colors.heroAccent else colors.accentText
    Box(
        modifier = modifier
            .height(58.dp)
            .clip(shape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            Text(
                text = primaryDay.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    lineHeight = 19.sp,
                    fontWeight = if (isToday || isSelected) FontWeight.W700 else FontWeight.W600,
                    fontFeatureSettings = "tnum",
                ),
                color = primaryColor,
                maxLines = 1,
            )
            Text(
                text = secondaryDay.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.W500,
                    fontFeatureSettings = "tnum",
                ),
                color = secondaryColor,
                maxLines = 1,
            )
            Text(
                text = day.pasaran.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.W500,
                ),
                color = pasaranColor,
                maxLines = 1,
            )
        }
        if (day.events.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
    }
}

@Composable
internal fun CalendarDayDetailCard(
    info: CalendarDayInfo,
    isToday: Boolean,
) {
    val colors = FarFajrTheme.colors
    FarFajrCard(
        shape = RoundedCornerShape(FarFajrRadius.Lg),
        contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Tanggal terpilih",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textTertiary,
            )
            if (isToday) {
                FarFajrTag(
                    text = "Hari ini",
                    containerColor = colors.accentSoft,
                    contentColor = colors.accentText,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = formatHijriDate(info.hijri),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = "${info.weekday.label}, ${formatGregorianDate(info.gregorian)}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FarFajrTag(
                text = "Weton ${info.weekday.label} ${info.pasaran.label}",
                icon = FarFajrIcons.StarOutline,
                containerColor = colors.surfaceMuted,
                contentColor = colors.textPrimary,
            )
        }
        info.events.forEach { event ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.W700),
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    FarFajrTag(
                        text = eventKindLabel(event.kind),
                        containerColor = if (event.kind == CalendarEventKind.Holiday) {
                            colors.accentSoft
                        } else {
                            colors.surfaceMuted
                        },
                        contentColor = if (event.kind == CalendarEventKind.Holiday) {
                            colors.accentText
                        } else {
                            colors.textSecondary
                        },
                    )
                }
                Text(
                    text = event.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                Text(
                    text = "Sumber: ${event.source}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                )
            }
        }
    }
}

@Composable
internal fun CalendarMonthEventsSection(
    days: List<CalendarDayInfo>,
    onSelectDay: (CalendarDayInfo) -> Unit,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Hari besar & peringatan",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        FarFajrCard(
            shape = RoundedCornerShape(FarFajrRadius.Lg),
            contentPadding = PaddingValues(0.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            days.forEachIndexed { index, day ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) {
                            haptic()
                            onSelectDay(day)
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    day.events.forEach { event ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = event.title,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W600),
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            FarFajrTag(
                                text = eventKindLabel(event.kind),
                                containerColor = if (event.kind == CalendarEventKind.Holiday) {
                                    colors.accentSoft
                                } else {
                                    colors.surfaceMuted
                                },
                                contentColor = if (event.kind == CalendarEventKind.Holiday) {
                                    colors.accentText
                                } else {
                                    colors.textSecondary
                                },
                            )
                        }
                    }
                    Text(
                        text = "${formatHijriDate(day.hijri)} · ${day.weekday.label}, ${formatGregorianDate(day.gregorian)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                if (index < days.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp),
                        thickness = 0.8.dp,
                        color = colors.surfaceInset,
                    )
                }
            }
        }
    }
}
