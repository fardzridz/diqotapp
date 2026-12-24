package id.far.diqot.feature.home

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import id.far.diqot.core.common.ObligatoryPrayerKeys
import id.far.diqot.core.common.formatClockDisplay
import id.far.diqot.core.common.formatDisplayTime
import id.far.diqot.core.common.visibleOnSchedule
import id.far.diqot.core.common.hijriDateLabelOrGregorian
import id.far.diqot.core.common.prayerLabel
import id.far.diqot.core.common.prayerZoneBadge
import id.far.diqot.core.common.toCalculationConfig
import id.far.diqot.core.common.toNativeStandard
import id.far.diqot.core.common.toPrayerLocation
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.nativebridge.PrayerDay
import id.far.diqot.core.nativebridge.PrayerNativeBridge
import id.far.diqot.core.nativebridge.PrayerSlot
import id.far.diqot.core.nativebridge.PrayerSlotKey
import id.far.diqot.core.preferences.LocationSettings
import id.far.diqot.core.preferences.UserSettings
import id.far.diqot.core.preferences.isGenericLocationName
import id.far.diqot.core.preferences.timezoneOrSystem
import id.far.diqot.platform.location.PlaceNameResolver
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal data class NextPrayer(
    val slot: PrayerSlot,
    val isTomorrow: Boolean,
    val fridayLabel: Boolean,
)

private data class TrackerPrayer(
    val key: PrayerSlotKey,
    val label: String,
    val epochSeconds: Long,
)

/**
 * Beranda ringkas satu layar: hero (jadwal hari ini + tracker) lalu tiga alat ibadah harian
 * (Kiblat, Tasbih, Kalender). Daftar jadwal lengkap ada di bottom sheet "Jadwal lengkap"
 * yang dibuka dari pil "Menuju …" atau baris lima waktu di hero.
 */
@Composable
fun HomeScreen(
    settings: UserSettings,
    trackedPrayers: Map<String, Set<String>>,
    onToggleTrackedPrayer: (LocalDate, PrayerSlotKey) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenTasbih: () -> Unit,
    onResolvedLocationName: (String) -> Unit,
    onUpdateLocation: (LocationSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val context = LocalContext.current
    val appearance = settings.appearance
    val general = settings.general
    val location = remember(settings.location) { settings.location.toPrayerLocation() }
    val calculationConfig = remember(settings.prayer) { settings.prayer.toCalculationConfig() }
    val standard = remember(settings.prayer.timeStandard) { settings.prayer.timeStandard.toNativeStandard() }
    val timeFormat = settings.prayer.timeFormat
    val zone = remember(location.timezone) { timezoneOrSystem(location.timezone) }
    var nowEpochSeconds by remember { mutableStateOf(System.currentTimeMillis() / 1000L) }

    LaunchedEffect(Unit) {
        while (true) {
            nowEpochSeconds = System.currentTimeMillis() / 1000L
            delay(1_000L)
        }
    }

    // Nama lokasi generik ("Lokasi saat ini") di-resolve ke kecamatan/kota via Geocoder sistem.
    val placeResolver = remember(context) { PlaceNameResolver(context) }
    val genericName = remember(location.name) { location.name.isGenericLocationName() }
    var resolvedPlace by remember(location.latitude, location.longitude) { mutableStateOf<String?>(null) }
    LaunchedEffect(genericName, location.latitude, location.longitude) {
        if (genericName) {
            val resolved = placeResolver.resolve(location.latitude, location.longitude)
            if (!resolved.isNullOrBlank()) {
                resolvedPlace = resolved
                onResolvedLocationName(resolved)
            }
        }
    }
    val displayLocationName = if (genericName) (resolvedPlace ?: location.name) else location.name
    val shortLocationName = remember(displayLocationName) { toShortLocationName(displayLocationName) }

    val todayDate = LocalDate.now(zone)
    val today = todayDate.toString()
    val tomorrow = todayDate.plusDays(1).toString()
    val yesterday = todayDate.minusDays(1).toString()
    val isFridayToday = todayDate.dayOfWeek == DayOfWeek.FRIDAY
    val isFridayTomorrow = todayDate.plusDays(1).dayOfWeek == DayOfWeek.FRIDAY

    val todayResult = remember(location, calculationConfig, standard, today) {
        PrayerNativeBridge.computeDay(location, today, calculationConfig, standard)
    }
    val tomorrowResult = remember(location, calculationConfig, standard, tomorrow) {
        PrayerNativeBridge.computeDay(location, tomorrow, calculationConfig, standard)
    }
    // Jadwal kemarin hanya dipakai sebagai jangkar "waktu sholat sebelumnya" pada dini hari
    // (sebelum jadwal hari ini dimulai, mis. 00.00–Imsak) agar busur progres tidak kosong.
    val yesterdaySchedule: PrayerDay? = remember(location, calculationConfig, standard, yesterday) {
        PrayerNativeBridge.computeDay(location, yesterday, calculationConfig, standard).getOrNull()
    }
    val todaySchedule: PrayerDay? = todayResult.getOrNull()
    val tomorrowSchedule: PrayerDay? = tomorrowResult.getOrNull()
    val firstError: Throwable? = todayResult.exceptionOrNull() ?: tomorrowResult.exceptionOrNull()

    val showExtras = appearance.showImsakDhuha
    val nextPrayer = remember(todaySchedule, tomorrowSchedule, nowEpochSeconds, isFridayToday, isFridayTomorrow, showExtras) {
        val todayCandidate = todaySchedule?.slots
            ?.firstOrNull { it.epochSeconds > nowEpochSeconds && it.key.visibleOnSchedule(showExtras) }
            ?.let { NextPrayer(it, isTomorrow = false, fridayLabel = isFridayToday) }
        todayCandidate ?: tomorrowSchedule?.slots
            ?.firstOrNull { it.epochSeconds > nowEpochSeconds && it.key.visibleOnSchedule(showExtras) }
            ?.let { NextPrayer(it, isTomorrow = true, fridayLabel = isFridayTomorrow) }
    }

    val zoneBadge = prayerZoneBadge(standard, location.timezone)
    val displayOffset = todaySchedule?.displayOffsetSeconds ?: 0L
    val clockDisplay = remember(nowEpochSeconds, zone, displayOffset, timeFormat) {
        val localTime = Instant.ofEpochSecond(nowEpochSeconds + displayOffset).atZone(zone).toLocalTime()
        formatClockDisplay(localTime.hour, localTime.minute, localTime.second, timeFormat)
    }
    val clockLabel = clockDisplay.time
    val clockPeriod = clockDisplay.period
    val progress = remember(todaySchedule, yesterdaySchedule, nextPrayer, nowEpochSeconds, showExtras) {
        prayerProgress(todaySchedule, yesterdaySchedule, nextPrayer, nowEpochSeconds, showExtras)
    }
    val displayToday = if (general.dateFollowsPhoneZone) LocalDate.now(ZoneId.systemDefault()) else todayDate
    val hijriDateLabel = remember(displayToday) { hijriDateLabelOrGregorian(displayToday) }

    // Bottom sheet "Jadwal lengkap": geser kiri/kanan untuk kemarin/besok (maksimal 1 hari).
    var scheduleSheetOpen by rememberSaveable { mutableStateOf(false) }
    var locationSheetOpen by rememberSaveable { mutableStateOf(false) }
    var dayOffset by remember(today) { mutableStateOf(0) }
    val viewedDate = remember(todayDate, dayOffset) { todayDate.plusDays(dayOffset.toLong()) }
    val viewedDateKey = viewedDate.toString()
    val viewedSchedule: PrayerDay? = remember(location, calculationConfig, standard, viewedDateKey, todaySchedule, tomorrowSchedule) {
        when (dayOffset) {
            0 -> todaySchedule
            1 -> tomorrowSchedule
            else -> PrayerNativeBridge.computeDay(location, viewedDateKey, calculationConfig, standard).getOrNull()
        }
    }
    val viewedIsFriday = viewedDate.dayOfWeek == DayOfWeek.FRIDAY
    val scheduleTitle = when (dayOffset) {
        -1 -> "Jadwal kemarin"
        0 -> "Jadwal hari ini"
        else -> "Jadwal besok"
    }

    val nextName = nextPrayer?.let { prayerLabel(it.slot, it.fridayLabel) }
    val remainingSeconds = nextPrayer?.let { (it.slot.epochSeconds - nowEpochSeconds).coerceAtLeast(0L) }
    val countdownLabel = remainingSeconds?.let(::formatCountdownText) ?: "Jadwal belum tersedia"
    val nextClock = nextPrayer?.let { formatDisplayTime(it.slot.displayHhmmss, timeFormat) }
    val upcomingLabel = when {
        nextPrayer == null || nextName == null -> "Jadwal belum tersedia"
        nextPrayer.isTomorrow -> "Besok · $nextName $nextClock"
        else -> "Menuju $nextName $nextClock"
    }

    val heroPrayers = remember(todaySchedule, isFridayToday, timeFormat, nextPrayer, appearance.markNextPrayer) {
        val byKey = todaySchedule?.slots?.associateBy { it.key }.orEmpty()
        ObligatoryPrayerKeys.map { key ->
            val slot = byKey[key]
            HomePrayerItem(
                key = key,
                label = prayerLabel(key, isFridayToday),
                timeText = slot?.let { formatDisplayTime(it.displayHhmm, timeFormat) } ?: "--:--",
                icon = slotIcon(key),
                isNext = appearance.markNextPrayer && nextPrayer?.isTomorrow == false && nextPrayer.slot.key == key,
            )
        }
    }

    // Catatan sholat harian dari WorshipTrackerRepository (DataStore); tanggal mengikuti zona tanggal.
    val trackerPrayers = remember(todaySchedule, isFridayToday) {
        val byKey = todaySchedule?.slots?.associateBy { it.key }.orEmpty()
        ObligatoryPrayerKeys.map { key ->
            TrackerPrayer(
                key = key,
                label = prayerLabel(key, isFridayToday),
                epochSeconds = byKey[key]?.epochSeconds ?: Long.MAX_VALUE,
            )
        }
    }
    val activePrayer = remember(trackerPrayers, nowEpochSeconds) {
        trackerPrayers.lastOrNull { it.epochSeconds <= nowEpochSeconds }
    }
    val trackerDate = displayToday
    val trackedKeys = trackedPrayers[trackerDate.toString()].orEmpty()
    val validTrackerKeys = remember(trackerPrayers) { trackerPrayers.map { it.key.name }.toSet() }
    val trackedCount = trackedKeys.count { it in validTrackerKeys }
    val activeTrackerKey = activePrayer?.key
    val trackerChecked = activeTrackerKey != null && activeTrackerKey.name in trackedKeys
    val trackerTitle = if (activePrayer != null) "Sudah sholat ${activePrayer.label}?" else "Catat sholat hari ini"
    val trackerSubtitle = "$trackedCount/5 waktu sholat tercatat hari ini"
    val onToggleTracker: () -> Unit = {
        val key = activeTrackerKey
        if (key != null) onToggleTrackedPrayer(trackerDate, key)
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas),
            contentPadding = PaddingValues(bottom = DiqotSpacing.BottomNavSpace),
        ) {
            item(key = "hero") {
                HomeHero(
                    locationName = shortLocationName,
                    hijriDateLabel = hijriDateLabel,
                    upcomingLabel = upcomingLabel,
                    zoneBadge = zoneBadge,
                    clockLabel = clockLabel,
                    clockPeriod = clockPeriod,
                    countdownLabel = countdownLabel,
                    progress = progress,
                    heroStyle = appearance.heroStyle,
                    gaugeStyle = appearance.gaugeStyle,
                    heroBackdrop = appearance.heroBackdrop,
                    prayers = heroPrayers,
                    trackerTitle = trackerTitle,
                    trackerSubtitle = trackerSubtitle,
                    trackerChecked = trackerChecked,
                    onToggleTracker = onToggleTracker,
                    onOpenLocation = { locationSheetOpen = true },
                    onOpenSchedule = {
                        dayOffset = 0
                        scheduleSheetOpen = true
                    },
                    onOpenCalendar = onOpenCalendar,
                )
            }

            if (firstError != null && todaySchedule == null) {
                item(key = "error") {
                    HomeErrorCard(
                        message = firstError.userMessage(),
                        modifier = Modifier.padding(
                            start = DiqotSpacing.ScreenMargin,
                            end = DiqotSpacing.ScreenMargin,
                            top = 6.dp,
                        ),
                    )
                }
            }

            item(key = "quick_tools") {
                HomeQuickTools(
                    onOpenQibla = onOpenQibla,
                    onOpenTasbih = onOpenTasbih,
                    onOpenCalendar = onOpenCalendar,
                    modifier = Modifier.padding(
                        horizontal = DiqotSpacing.ScreenMargin,
                        vertical = 12.dp,
                    ),
                )
            }
        }

        if (scheduleSheetOpen) {
            HomeScheduleSheet(
                schedule = viewedSchedule,
                title = scheduleTitle,
                nowEpochSeconds = nowEpochSeconds,
                nextEpochSeconds = nextPrayer?.takeIf { !it.isTomorrow }?.slot?.epochSeconds,
                isToday = dayOffset == 0,
                isFriday = viewedIsFriday,
                timeFormat = timeFormat,
                standardLabel = standard.label,
                showImsakDhuha = appearance.showImsakDhuha,
                markNextPrayer = appearance.markNextPrayer,
                cardSize = appearance.cardSize,
                swipeEnabled = appearance.swipeDays,
                methodSummary = viewedSchedule?.methodSummary,
                error = tomorrowResult.exceptionOrNull()?.takeIf { todaySchedule != null }?.userMessage(),
                onSwipeDay = { delta -> dayOffset = (dayOffset + delta).coerceIn(-1, 1) },
                onDismiss = {
                    scheduleSheetOpen = false
                    dayOffset = 0
                },
            )
        }

        if (locationSheetOpen) {
            HomeLocationSheet(
                location = settings.location,
                onUpdateLocation = onUpdateLocation,
                onDismiss = { locationSheetOpen = false },
            )
        }
    }
}

/** Nama pendek untuk header hero: "Desa Wringinanom, Kecamatan …" → "Wringinanom". */
internal fun toShortLocationName(fullName: String): String {
    val first = fullName.substringBefore(',').trim()
    val stripped = first.replace(Regex("^(?i)(desa|kelurahan|ds\\.?|kel\\.?)\\s+"), "").trim()
    return stripped.ifBlank { fullName.trim() }
}

private fun prayerProgress(
    schedule: PrayerDay?,
    yesterdaySchedule: PrayerDay?,
    next: NextPrayer?,
    nowSeconds: Long,
    showExtras: Boolean,
): Float? {
    if (schedule == null || next == null) return null
    val nextEpoch = next.slot.epochSeconds
    val previous = schedule.slots.lastOrNull { it.key.visibleOnSchedule(showExtras) && it.epochSeconds <= nowSeconds }
        ?: yesterdaySchedule?.slots?.lastOrNull {
            it.key.visibleOnSchedule(showExtras) && it.epochSeconds <= nowSeconds && it.epochSeconds < nextEpoch
        }
        ?: return null
    val span = nextEpoch - previous.epochSeconds
    if (span <= 0L) return null
    return ((nowSeconds - previous.epochSeconds).toFloat() / span.toFloat()).coerceIn(0f, 1f)
}

/** Hitung mundur ringkas untuk teks di bawah jam besar: "5 jam 42 menit 37 detik lagi". */
internal fun formatCountdownText(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val seconds = safe % 60L
    val parts = buildList {
        if (hours > 0L) add("$hours jam")
        if (hours > 0L || minutes > 0L) add("$minutes menit")
        add("$seconds detik")
    }
    return "${parts.joinToString(" ")} lagi"
}

private fun Throwable.userMessage(): String {
    return message?.takeIf { it.isNotBlank() } ?: "Terjadi kesalahan saat memuat jadwal."
}
