package id.farfajr.feature.calendar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrCircleIconButton
import id.farfajr.core.designsystem.components.FarFajrGlassCircleButton
import id.farfajr.core.designsystem.components.FarFajrSegmentedPill
import id.farfajr.core.designsystem.components.FarFajrTonalButton
import id.farfajr.core.designsystem.components.rememberHapticTick
import id.farfajr.core.nativebridge.CalendarDayInfo
import id.farfajr.core.nativebridge.CalendarGregorianDate
import id.farfajr.core.nativebridge.CalendarMonthMode
import id.farfajr.core.nativebridge.CalendarNativeBridge

/**
 * Kalender bulanan Hijriah (Umm al-Qura) & Masehi dengan pasaran Jawa dan hari besar.
 * Semua konversi, pasaran, dan daftar hari besar dihitung oleh Rust core (`calendar-engine`).
 */
@Composable
fun CalendarScreen(
    today: CalendarGregorianDate,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val haptic = rememberHapticTick()
    BackHandler(onBack = onBack)

    val todayInfo = remember(today) { CalendarNativeBridge.dayInfo(today).getOrNull() }
    var mode by remember { mutableStateOf(CalendarMonthMode.Hijri) }
    var viewedYear by remember { mutableIntStateOf(todayInfo?.hijri?.year ?: 1448) }
    var viewedMonth by remember { mutableIntStateOf(todayInfo?.hijri?.month ?: 1) }
    var selected by remember { mutableStateOf(today) }

    val grid = remember(mode, viewedYear, viewedMonth) {
        CalendarNativeBridge.buildMonth(mode, viewedYear, viewedMonth).getOrNull()
    }
    val selectedInfo = remember(selected) {
        CalendarNativeBridge.dayInfo(selected).getOrNull()
    }
    val subtitle = remember(grid) { grid?.let(::formatMonthSubtitle) }
    val monthEvents = remember(grid) { grid?.days?.filter { it.events.isNotEmpty() }.orEmpty() }

    fun navigateMonth(delta: Int) {
        val (nextYear, nextMonth) = shiftMonth(viewedYear, viewedMonth, delta)
        if (CalendarNativeBridge.buildMonth(mode, nextYear, nextMonth).isSuccess) {
            viewedYear = nextYear
            viewedMonth = nextMonth
        }
    }

    fun switchMode(nextMode: CalendarMonthMode) {
        if (nextMode == mode) return
        val info = selectedInfo ?: todayInfo ?: return
        val baseHijri = info.hijri
        val baseGregorian = info.gregorian
        val nextYear = if (nextMode == CalendarMonthMode.Hijri) baseHijri.year else baseGregorian.year
        val nextMonth = if (nextMode == CalendarMonthMode.Hijri) baseHijri.month else baseGregorian.month
        if (CalendarNativeBridge.buildMonth(nextMode, nextYear, nextMonth).isSuccess) {
            mode = nextMode
            viewedYear = nextYear
            viewedMonth = nextMonth
        }
    }

    fun goToday() {
        val info = todayInfo ?: return
        val baseYear = if (mode == CalendarMonthMode.Hijri) info.hijri.year else info.gregorian.year
        val baseMonth = if (mode == CalendarMonthMode.Hijri) info.hijri.month else info.gregorian.month
        if (CalendarNativeBridge.buildMonth(mode, baseYear, baseMonth).isSuccess) {
            viewedYear = baseYear
            viewedMonth = baseMonth
            selected = today
        }
    }

    fun selectDay(day: CalendarDayInfo) {
        haptic()
        selected = day.gregorian
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = FarFajrSpacing.ScreenMargin)
                .padding(top = 2.dp, bottom = FarFajrSpacing.Xxl),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Kalender",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FarFajrSegmentedPill(
                    options = CalendarMonthMode.entries.map { it.label },
                    selectedIndex = mode.ordinal,
                    onSelect = { switchMode(CalendarMonthMode.entries[it]) },
                    modifier = Modifier.weight(1f),
                )
                FarFajrTonalButton(
                    text = "Hari ini",
                    onClick = {
                        haptic()
                        goToday()
                    },
                    minHeight = 44.dp,
                    horizontalPadding = 16.dp,
                    containerColor = colors.surfaceMuted,
                )
            }

            FarFajrCard(
                shape = RoundedCornerShape(FarFajrRadius.Lg),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FarFajrCircleIconButton(
                        icon = FarFajrIcons.ChevronLeft,
                        contentDescription = "Bulan sebelumnya",
                        onClick = { navigateMonth(-1) },
                        containerColor = colors.surfaceMuted,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = formatMonthTitle(mode, viewedYear, viewedMonth),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }
                    }
                    FarFajrCircleIconButton(
                        icon = FarFajrIcons.ChevronRight,
                        contentDescription = "Bulan berikutnya",
                        onClick = { navigateMonth(1) },
                        containerColor = colors.surfaceMuted,
                    )
                }
            }

            if (grid == null) {
                FarFajrCard(
                    shape = RoundedCornerShape(FarFajrRadius.Lg),
                    contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Bulan di luar rentang kalender",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Kalender Hijriah Umm al-Qura mendukung tahun 1300–1600 H (1882–2174 M).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            } else {
                CalendarMonthCard(
                    grid = grid,
                    mode = mode,
                    selected = selected,
                    today = today,
                    onSelectDay = ::selectDay,
                )
                selectedInfo?.let { info ->
                    CalendarDayDetailCard(info = info, isToday = info.gregorian == today)
                }
                if (monthEvents.isNotEmpty()) {
                    CalendarMonthEventsSection(days = monthEvents, onSelectDay = ::selectDay)
                }
            }

            Text(
                text = "Kalender Hijriah memakai data Umm al-Qura (1300–1600 H) dari mesin kalender Rust di perangkat ini. " +
                    "Pasaran Jawa memakai siklus 5 hari dengan jangkar 17 Agustus 1945 = Jumat Legi. " +
                    "Tanggal resmi awal Ramadhan, Idul Fitri, dan Idul Adha mengikuti keputusan pemerintah.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        FarFajrGlassCircleButton(
            icon = FarFajrIcons.ArrowLeft,
            contentDescription = "Kembali",
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = FarFajrSpacing.ScreenMargin, top = 4.dp),
        )
    }
}
