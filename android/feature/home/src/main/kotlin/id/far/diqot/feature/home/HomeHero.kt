package id.far.diqot.feature.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.LocalDiqotPageMirror
import id.far.diqot.core.designsystem.components.rememberHapticTick
import id.far.diqot.core.nativebridge.PrayerSlotKey
import id.far.diqot.core.preferences.GaugeStyle
import id.far.diqot.core.preferences.HeroBackdropStyle
import id.far.diqot.core.preferences.HeroStyle

/** Satu waktu sholat pada baris lima waktu di hero Beranda. */
internal data class HomePrayerItem(
    val key: PrayerSlotKey,
    val label: String,
    val timeText: String,
    val icon: ImageVector,
    val isNext: Boolean,
)

private val HeroSheetRadius = 28.dp
private val TrackerCardHeight = 76.dp

/** Hero Beranda: bar lokasi & tanggal (ketuk tanggal → Kalender), gauge countdown, 5 waktu, tracker kaca. */
@Composable
internal fun HomeHero(
    locationName: String,
    hijriDateLabel: String,
    upcomingLabel: String,
    zoneBadge: String,
    clockLabel: String,
    clockPeriod: String?,
    countdownLabel: String,
    progress: Float?,
    heroStyle: HeroStyle,
    gaugeStyle: GaugeStyle,
    heroBackdrop: HeroBackdropStyle,
    prayers: List<HomePrayerItem>,
    trackerTitle: String,
    trackerSubtitle: String,
    trackerChecked: Boolean,
    onToggleTracker: () -> Unit,
    onOpenLocation: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val haptic = rememberHapticTick()
    val animatedProgress by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650),
        label = "heroGaugeProgress",
    )
    val pillShape = DiqotShapes.Pill
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val heroHeight = if (heroStyle == HeroStyle.Compact) {
        maxOf(screenHeight * 0.38f, 340.dp)
    } else {
        maxOf(screenHeight * 0.45f, 384.dp)
    }
    val tailHeight = 54.dp
    val trackerHalf = TrackerCardHeight / 2
    val cardBackdrop = rememberLayerBackdrop()
    val heroHeightPx = with(LocalDensity.current) { heroHeight.toPx() }
    val locationStyle = MaterialTheme.typography.bodySmall
    val dateStyle = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heroHeight + tailHeight),
    ) {
        // 1) Latar hero + content sheet sebagai satu layer backdrop untuk kartu & pil kaca.
        Box(
            modifier = Modifier
                .matchParentSize()
                .layerBackdrop(cardBackdrop)
                .drawBehind {
                    val heroPx = heroHeightPx
                    val sheetRadius = HeroSheetRadius.toPx()
                    if (heroBackdrop == HeroBackdropStyle.Solid) {
                        drawRect(
                            color = colors.heroBottom,
                            size = Size(size.width, heroPx + sheetRadius),
                        )
                    } else {
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to colors.heroTop,
                                0.48f to colors.heroMid,
                                1f to colors.heroBottom,
                            ),
                            size = Size(size.width, heroPx + sheetRadius),
                        )
                    }
                    if (heroStyle == HeroStyle.Full) {
                        drawMosqueSkyline(
                            silhouette = colors.heroSilhouette,
                            baseY = heroPx + 2.dp.toPx(),
                        )
                    }
                    val sheetOutline = DiqotShapes.Sheet.createOutline(
                        size = Size(size.width, size.height - heroPx),
                        layoutDirection = layoutDirection,
                        density = this,
                    )
                    translate(top = heroPx) {
                        drawOutline(sheetOutline, colors.canvas)
                    }
                },
        )

        // 2) Konten hero: Top Utility Bar → Countdown Centerpiece → baris 5 waktu.
        // Empat spacer berbobot sama (atas bar, bar↔puncak busur, ujung busur↔baris waktu,
        // baris waktu↔kartu tracker) menghasilkan jarak atas-bawah yang sama & konsisten.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight)
                .statusBarsPadding()
                .padding(horizontal = DiqotSpacing.ScreenMargin)
                .padding(bottom = trackerHalf),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))

            // A. Top Utility Bar: kiri lokasi (area dibatasi 55% lebar baris agar jarak tengah konsisten),
            // kanan tanggal Hijriah (nowrap, lebar tetap mengikuti isi seperti sisi kanan).
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val leftAreaWidth = maxWidth * 0.55f
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .width(leftAreaWidth)
                            .clip(pillShape)
                            .clickable(
                                interactionSource = null,
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    haptic()
                                    onOpenLocation()
                                },
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = DiqotIcons.Location,
                            contentDescription = null,
                            tint = colors.onHero,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        FadingMarqueeText(
                            text = locationName,
                            style = locationStyle,
                            color = colors.onHero,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = hijriDateLabel,
                        style = dateStyle,
                        color = colors.heroMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                        modifier = Modifier
                            .clip(pillShape)
                            .clickable(interactionSource = null, indication = null, role = Role.Button) {
                                haptic()
                                onOpenCalendar()
                            }
                            .padding(vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // B. Countdown Centerpiece (gauge setengah lingkaran + pil kaca + zona + jam + hitung mundur).
            // Hanya busur yang dinaikkan (offset kanvas 2 dp, pill offset -2 dp): puncak busur di
            // belakang pill & sisi busur mengapit pill. Teks WIB/jam/hitung mundur TIDAK ikut naik —
            // kolom teks tetap di posisi semula (padding-top 49 dp di koordinat kanvas = 51 dp dari
            // tepi atas pill). Wrapper 160 dp memberi ruang metrik Plus Jakarta Sans tanpa terpotong.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                CompositionLocalProvider(LocalDiqotPageMirror provides cardBackdrop) {
                    CountdownCenterpiece(
                        clockLabel = clockLabel,
                        clockPeriod = clockPeriod,
                        countdownLabel = countdownLabel,
                        upcomingLabel = upcomingLabel,
                        zoneBadge = zoneBadge,
                        progress = animatedProgress,
                        gaugeStyle = gaugeStyle,
                        onOpenSchedule = onOpenSchedule,
                        modifier = Modifier.offset(y = 2.dp),
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Baris lima waktu sholat (jarak internal label–ikon–jam seragam 3 dp).
            // Ketuk untuk membuka bottom sheet "Jadwal lengkap" (kemarin/besok, Imsak & Dhuha).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(DiqotShapes.Lg)
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            haptic()
                            onOpenSchedule()
                        },
                    )
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.Top,
            ) {
                prayers.forEach { item ->
                    HeroPrayerTime(item = item, modifier = Modifier.weight(1f))
                }
            }

            Spacer(Modifier.weight(1f))
        }

        // 3) Prayer Tracker Card kaca melayang tepat di garis batas hero ↔ sheet.
        CompositionLocalProvider(LocalDiqotPageMirror provides cardBackdrop) {
            HomeTrackerCard(
                title = trackerTitle,
                subtitle = trackerSubtitle,
                checked = trackerChecked,
                onToggle = onToggleTracker,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = heroHeight - trackerHalf)
                    .padding(horizontal = DiqotSpacing.ScreenMargin),
            )
        }
    }
}

