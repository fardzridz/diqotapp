package id.farfajr.feature.home

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.nativebridge.CalendarGregorianDate
import id.farfajr.core.nativebridge.CalendarNativeBridge
import id.farfajr.core.nativebridge.PrayerCalculationConfig
import id.farfajr.core.nativebridge.PrayerDay
import id.farfajr.core.nativebridge.PrayerIhtiyatiConfig
import id.farfajr.core.nativebridge.PrayerLocation
import id.farfajr.core.nativebridge.PrayerNativeBridge
import id.farfajr.core.nativebridge.PrayerSlot
import id.farfajr.core.nativebridge.PrayerSlotKey
import id.farfajr.core.nativebridge.PrayerTimeStandard
import id.farfajr.core.preferences.PrayerTimeFormat
import id.farfajr.core.preferences.PrayerTimeStandard as SettingsTimeStandard
import id.farfajr.core.preferences.UserSettings
import id.farfajr.platform.location.PlaceNameResolver
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.util.Locale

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

private val HeroPrayerKeys = listOf(
    PrayerSlotKey.Fajr,
    PrayerSlotKey.Dhuhr,
    PrayerSlotKey.Asr,
    PrayerSlotKey.Maghrib,
    PrayerSlotKey.Isha,
)

private val HijriMonthNames = listOf(
    "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir", "Jumadil Awal", "Jumadil Akhir",
    "Rajab", "Sya'ban", "Ramadan", "Syawal", "Dzulqa'dah", "Dzulhijjah",
)

@Composable
fun HomeScreen(
    settings: UserSettings,
    onOpenSettings: () -> Unit,
    onOpenSholawat: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenMajelis: () -> Unit,
    majelisEnabled: Boolean,
    onResolvedLocationName: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val context = LocalContext.current
    val appearance = settings.appearance
    val general = settings.general
    val location = remember(settings.location) {
        PrayerLocation(
            name = settings.location.name,
            latitude = settings.location.latitude,
            longitude = settings.location.longitude,
            elevationM = settings.location.elevationM,
            timezone = settings.location.timezone,
        )
    }
    val calculationConfig = remember(settings.prayer) { settings.toCalculationConfig() }
    val standard = remember(settings.prayer.timeStandard) {
        when (settings.prayer.timeStandard) {
            SettingsTimeStandard.LocalCivil -> PrayerTimeStandard.LocalCivil
            SettingsTimeStandard.Istiwak -> PrayerTimeStandard.Istiwak
            SettingsTimeStandard.Ghurubiyah -> PrayerTimeStandard.Ghurubiyah
        }
    }
    val timeFormat = settings.prayer.timeFormat
    val zone = remember(location.timezone) {
        runCatching { ZoneId.of(location.timezone) }.getOrElse { ZoneId.systemDefault() }
    }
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

    val todayDate = LocalDate.now(zone)
    val today = todayDate.toString()
    val tomorrow = todayDate.plusDays(1).toString()
    val isFridayToday = todayDate.dayOfWeek == DayOfWeek.FRIDAY
    val isFridayTomorrow = todayDate.plusDays(1).dayOfWeek == DayOfWeek.FRIDAY

    val todayResult = remember(location, calculationConfig, standard, today) {
        PrayerNativeBridge.computeDay(location, today, calculationConfig, standard)
    }
    val tomorrowResult = remember(location, calculationConfig, standard, tomorrow) {
        PrayerNativeBridge.computeDay(location, tomorrow, calculationConfig, standard)
    }
    val todaySchedule: PrayerDay? = todayResult.getOrNull()
    val tomorrowSchedule: PrayerDay? = tomorrowResult.getOrNull()
    val firstError: Throwable? = todayResult.exceptionOrNull() ?: tomorrowResult.exceptionOrNull()

    val nextPrayer = remember(todaySchedule, tomorrowSchedule, nowEpochSeconds, isFridayToday, isFridayTomorrow) {
        val todayCandidate = todaySchedule?.slots
            ?.firstOrNull { it.epochSeconds > nowEpochSeconds }
            ?.let { NextPrayer(it, isTomorrow = false, fridayLabel = isFridayToday) }
        todayCandidate ?: tomorrowSchedule?.slots
            ?.firstOrNull { it.key != PrayerSlotKey.Imsak }
            ?.let { NextPrayer(it, isTomorrow = true, fridayLabel = isFridayTomorrow) }
    }

    val zoneBadge = when (standard) {
        PrayerTimeStandard.LocalCivil -> indonesianZoneLabel(location.timezone)
        PrayerTimeStandard.Istiwak -> "WIS"
        PrayerTimeStandard.Ghurubiyah -> "Ghurubiyah"
    }
    val displayOffset = todaySchedule?.displayOffsetSeconds ?: 0L
    val clockLabel = remember(nowEpochSeconds, zone, displayOffset) {
        val localTime = Instant.ofEpochSecond(nowEpochSeconds + displayOffset).atZone(zone).toLocalTime()
        String.format(Locale.US, "%02d:%02d:%02d", localTime.hour, localTime.minute, localTime.second)
    }
    val progress = remember(todaySchedule, nextPrayer, nowEpochSeconds) {
        prayerProgress(todaySchedule, nextPrayer, nowEpochSeconds)
    }
    val hijriDateLabel = remember(todayDate, general.dateFollowsPhoneZone) {
        val date = if (general.dateFollowsPhoneZone) LocalDate.now(ZoneId.systemDefault()) else todayDate
        formatHijriDate(date)
    }
    // Geser jadwal ke samping untuk melihat kemarin/besok (maksimal 1 hari ke tiap arah).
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
    val swipeThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
    val scheduleSwipeModifier = if (appearance.swipeDays) {
        Modifier.pointerInput(today, appearance.swipeDays) {
            var dragTotal = 0f
            detectHorizontalDragGestures(
                onDragStart = { dragTotal = 0f },
                onHorizontalDrag = { _, dragAmount -> dragTotal += dragAmount },
                onDragEnd = {
                    when {
                        dragTotal <= -swipeThresholdPx -> dayOffset = (dayOffset + 1).coerceAtMost(1)
                        dragTotal >= swipeThresholdPx -> dayOffset = (dayOffset - 1).coerceAtLeast(-1)
                    }
                },
                onDragCancel = { dragTotal = 0f },
            )
        }
    } else {
        Modifier
    }
    val scheduleTitle = when (dayOffset) {
        -1 -> "Jadwal kemarin"
        0 -> "Jadwal hari ini"
        else -> "Jadwal besok"
    }

    val nextName = nextPrayer?.let { prayerLabel(it.slot, it.fridayLabel) }
    val remainingSeconds = nextPrayer?.let { (it.slot.epochSeconds - nowEpochSeconds).coerceAtLeast(0L) }
    val countdownLabel = remainingSeconds?.let(::formatCountdownText) ?: "Jadwal belum tersedia"
    val upcomingLabel = when {
        nextPrayer == null || nextName == null -> "Jadwal belum tersedia"
        nextPrayer.isTomorrow -> "Besok · $nextName"
        else -> "Menuju $nextName"
    }

    val heroPrayers = remember(todaySchedule, isFridayToday, timeFormat, nextPrayer, appearance.markNextPrayer) {
        val byKey = todaySchedule?.slots?.associateBy { it.key }.orEmpty()
        HeroPrayerKeys.map { key ->
            val slot = byKey[key]
            HomePrayerItem(
                key = key,
                label = if (slot != null) prayerLabel(slot, isFridayToday) else key.label,
                timeText = slot?.let { formatDisplayTime(it.displayHhmm, timeFormat) } ?: "--:--",
                icon = slotIcon(key),
                isNext = appearance.markNextPrayer && nextPrayer?.slot?.key == key,
            )
        }
    }

    // Prayer tracker lokal: 5 waktu per tanggal, disimpan di SharedPreferences perangkat.
    val trackerPrayers = remember(todaySchedule, isFridayToday) {
        val byKey = todaySchedule?.slots?.associateBy { it.key }.orEmpty()
        HeroPrayerKeys.map { key ->
            val slot = byKey[key]
            TrackerPrayer(
                key = key,
                label = if (slot != null) prayerLabel(slot, isFridayToday) else key.label,
                epochSeconds = slot?.epochSeconds ?: Long.MAX_VALUE,
            )
        }
    }
    val activePrayer = remember(trackerPrayers, nowEpochSeconds) {
        trackerPrayers.lastOrNull { it.epochSeconds <= nowEpochSeconds } ?: trackerPrayers.firstOrNull()
    }
    val trackerPrefs = remember(context) {
        context.getSharedPreferences("far_fajr_home_tracker", Context.MODE_PRIVATE)
    }
    val todayKey = todayDate.toString()
    var trackedKeys by remember(todayKey) {
        mutableStateOf(
            trackerPrefs.getStringSet("tracker_$todayKey", emptySet())?.toSet() ?: emptySet()
        )
    }
    val validTrackerKeys = remember(trackerPrayers) { trackerPrayers.map { it.key.name }.toSet() }
    val trackedCount = trackedKeys.count { it in validTrackerKeys }
    val activeTrackerKey = activePrayer?.key
    val trackerChecked = activeTrackerKey != null && activeTrackerKey.name in trackedKeys
    val trackerTitle = if (activePrayer != null) "Sudah sholat ${activePrayer.label}?" else "Catat sholat hari ini"
    val trackerSubtitle = "$trackedCount/5 waktu sholat tercatat hari ini"
    val onToggleTracker: () -> Unit = {
        val key = activeTrackerKey
        if (key != null) {
            val keyName = key.name
            val next = if (keyName in trackedKeys) trackedKeys - keyName else trackedKeys + keyName
            trackedKeys = next
            trackerPrefs.edit().putStringSet("tracker_$todayKey", next).apply()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(bottom = FarFajrSpacing.BottomNavSpace),
    ) {
        item(key = "hero") {
            HomeHero(
                locationName = displayLocationName,
                hijriDateLabel = hijriDateLabel,
                upcomingLabel = upcomingLabel,
                zoneBadge = zoneBadge,
                clockLabel = clockLabel,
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
                onOpenSettings = onOpenSettings,
                onOpenCalendar = onOpenCalendar,
            )
        }

        if (firstError != null && todaySchedule == null) {
            item(key = "error") {
                HomeErrorCard(
                    message = firstError.userMessage(),
                    modifier = Modifier.padding(
                        start = FarFajrSpacing.ScreenMargin,
                        end = FarFajrSpacing.ScreenMargin,
                        top = 6.dp,
                    ),
                )
            }
        }

        item(key = "shortcuts") {
            HomeShortcutGrid(
                onOpenSholawat = onOpenSholawat,
                onOpenCalendar = onOpenCalendar,
                onOpenMajelis = onOpenMajelis,
                majelisEnabled = majelisEnabled,
                onOpenSettings = onOpenSettings,
                cardStyle = appearance.shortcutCardStyle,
                cardTheme = appearance.shortcutTheme,
                modifier = Modifier.padding(
                    start = FarFajrSpacing.ScreenMargin,
                    end = FarFajrSpacing.ScreenMargin,
                    top = 6.dp,
                ),
            )
        }

        item(key = "sholawat") {
            SholawatFeatureCard(
                onClick = onOpenSholawat,
                modifier = Modifier.padding(
                    start = FarFajrSpacing.ScreenMargin,
                    end = FarFajrSpacing.ScreenMargin,
                    top = 12.dp,
                ),
            )
        }

        if (viewedSchedule != null) {
            item(key = "schedule") {
                HomeScheduleSection(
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
                    modifier = Modifier
                        .padding(
                            start = FarFajrSpacing.ScreenMargin,
                            end = FarFajrSpacing.ScreenMargin,
                            top = FarFajrSpacing.Xl,
                        )
                        .then(scheduleSwipeModifier),
                )
            }
        }

        item(key = "footnote") {
            HomeFootnote(
                methodSummary = todaySchedule?.methodSummary,
                error = tomorrowResult.exceptionOrNull()?.takeIf { todaySchedule != null }?.userMessage(),
                modifier = Modifier.padding(
                    start = FarFajrSpacing.ScreenMargin,
                    end = FarFajrSpacing.ScreenMargin,
                    top = FarFajrSpacing.Lg,
                ),
            )
        }
    }
}

private fun UserSettings.toCalculationConfig(): PrayerCalculationConfig {
    return PrayerCalculationConfig(
        methodId = prayer.methodId,
        fajrAngle = prayer.fajrAngle,
        ishaAngle = prayer.ishaAngle,
        maghribAngle = prayer.maghribAngle,
        asrShadowFactor = prayer.asrShadowFactor,
        imsakMinutesBeforeFajr = prayer.imsakMinutesBeforeFajr,
        dhuhaMinutesAfterSunrise = prayer.dhuhaMinutesAfterSunrise,
        ihtiyati = PrayerIhtiyatiConfig(
            imsak = prayer.ihtiyati.imsak,
            fajr = prayer.ihtiyati.fajr,
            sunrise = prayer.ihtiyati.sunrise,
            dhuha = prayer.ihtiyati.dhuha,
            dhuhr = prayer.ihtiyati.dhuhr,
            asr = prayer.ihtiyati.asr,
            maghrib = prayer.ihtiyati.maghrib,
            isha = prayer.ihtiyati.isha,
        ),
        altitudeCorrection = prayer.altitudeCorrection,
    )
}

private fun prayerProgress(schedule: PrayerDay?, next: NextPrayer?, nowSeconds: Long): Float? {
    if (schedule == null || next == null) return null
    val previous = schedule.slots.lastOrNull { it.epochSeconds <= nowSeconds } ?: return null
    val span = next.slot.epochSeconds - previous.epochSeconds
    if (span <= 0L) return null
    return ((nowSeconds - previous.epochSeconds).toFloat() / span.toFloat()).coerceIn(0f, 1f)
}

internal fun prayerLabel(slot: PrayerSlot, isFriday: Boolean): String {
    return if (isFriday && slot.key == PrayerSlotKey.Dhuhr) "Jumat" else slot.label
}

internal fun indonesianZoneLabel(timezoneId: String): String = when (timezoneId) {
    "Asia/Jakarta", "Asia/Pontianak" -> "WIB"
    "Asia/Makassar" -> "WITA"
    "Asia/Jayapura" -> "WIT"
    else -> "W.S"
}

internal fun formatDisplayTime(hhmm: String, format: PrayerTimeFormat): String {
    if (format == PrayerTimeFormat.Clock24) return hhmm
    val parts = hhmm.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: return hhmm
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: return hhmm
    return format12Hour(hour, minute)
}

private fun format12Hour(hour: Int, minute: Int): String {
    val hour12 = if (hour % 12 == 0) 12 else hour % 12
    val suffix = if (hour < 12) "AM" else "PM"
    return String.format(Locale.US, "%d:%02d %s", hour12, minute, suffix)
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

/**
 * Tanggal Hijriah (Umm al-Qura) dengan nama bulan Indonesia.
 * Sumber utama: Rust core (`calendar-engine`) agar sama dengan layar Kalender;
 * bila gagal, jatuh ke java.time lalu ke tanggal Masehi.
 */
internal fun formatHijriDate(date: LocalDate): String {
    val converted = CalendarNativeBridge.gregorianToHijri(
        CalendarGregorianDate(date.year, date.monthValue, date.dayOfMonth)
    ).getOrNull()
    if (converted != null) {
        val monthIndex = (converted.month - 1).coerceIn(0, HijriMonthNames.lastIndex)
        return "${converted.day} ${HijriMonthNames[monthIndex]} ${converted.year} H"
    }
    return runCatching {
        val hijri = HijrahDate.from(date)
        val day = hijri.get(ChronoField.DAY_OF_MONTH)
        val monthIndex = (hijri.get(ChronoField.MONTH_OF_YEAR) - 1).coerceIn(0, HijriMonthNames.lastIndex)
        val year = hijri.get(ChronoField.YEAR)
        "$day ${HijriMonthNames[monthIndex]} $year H"
    }.getOrElse {
        date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("id", "ID")))
    }
}

internal fun String.isGenericLocationName(): Boolean {
    val trimmed = trim()
    return trimmed.isEmpty() ||
        trimmed.equals("Lokasi saat ini", ignoreCase = true) ||
        trimmed.equals("Lokasi GPS", ignoreCase = true)
}

private fun Throwable.userMessage(): String {
    return message?.takeIf { it.isNotBlank() } ?: "Terjadi kesalahan saat memuat jadwal."
}
