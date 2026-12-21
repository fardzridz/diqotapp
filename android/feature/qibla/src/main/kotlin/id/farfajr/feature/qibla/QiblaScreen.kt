package id.farfajr.feature.qibla

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.farfajr.core.designsystem.FarFajrIcons
import id.farfajr.core.designsystem.FarFajrRadius
import id.farfajr.core.designsystem.FarFajrSpacing
import id.farfajr.core.designsystem.FarFajrTheme
import id.farfajr.core.designsystem.components.FarFajrCard
import id.farfajr.core.designsystem.components.FarFajrGlassCircleButton
import id.farfajr.core.designsystem.components.FarFajrIconTile
import id.farfajr.core.designsystem.components.rememberHapticLongPress
import id.farfajr.core.designsystem.components.rememberHapticTick
import id.farfajr.core.nativebridge.QiblaDirection
import id.farfajr.core.nativebridge.QiblaNativeBridge
import id.farfajr.core.preferences.LocationSettings
import id.farfajr.platform.sensor.CompassAccuracy
import id.farfajr.platform.sensor.CompassProvider
import id.farfajr.platform.sensor.CompassReading
import kotlinx.coroutines.CancellationException
import kotlin.math.abs
import kotlin.math.roundToInt

private const val ALIGNED_THRESHOLD_DEGREES = 4f
private const val NEAR_THRESHOLD_DEGREES = 12f

/**
 * Layar Arah Kiblat:
 * - bearing & jarak ke Ka'bah dihitung offline oleh Rust core (`qibla-engine`);
 * - kompas real-time dari sensor perangkat (rotation vector / akselerometer + magnetometer)
 *   dengan koreksi deklinasi magnetik ke Utara sejati;
 * - haptic saat mendekati & mulai menghadap kiblat, plus peringatan kalibrasi/akurasi.
 */
@Composable
fun QiblaScreen(
    location: LocationSettings,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FarFajrTheme.colors
    val context = LocalContext.current
    val hapticTick = rememberHapticTick()
    val hapticLong = rememberHapticLongPress()
    BackHandler(onBack = onBack)

    val qiblaResult = remember(location.latitude, location.longitude) {
        QiblaNativeBridge.compute(location.latitude, location.longitude)
    }
    val qibla: QiblaDirection? = qiblaResult.getOrNull()
    val compassProvider = remember(context) { CompassProvider(context) }
    val hasCompass = remember(compassProvider) { compassProvider.hasCompass() }
    var reading by remember { mutableStateOf<CompassReading?>(null) }
    var compassFailed by remember { mutableStateOf(false) }
    val compassAvailable = hasCompass && !compassFailed

    LaunchedEffect(compassProvider, hasCompass, location.latitude, location.longitude, location.elevationM) {
        if (!hasCompass) return@LaunchedEffect
        compassFailed = false
        try {
            compassProvider.readings(
                latitude = location.latitude,
                longitude = location.longitude,
                altitudeMeters = location.elevationM,
            ).collect {
                reading = it
                compassFailed = false
            }
            // Flow selesai tanpa pembatalan berarti sensor gagal didaftarkan.
            compassFailed = true
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            compassFailed = true
        }
    }

    val bearing = qibla?.bearingDegrees?.toFloat() ?: 0f
    val heading = reading?.trueHeadingDegrees
    val delta = if (heading != null && qibla != null) signedAngleDelta(heading, bearing) else null
    val absDelta = delta?.let { abs(it) }
    val aligned = absDelta != null && absDelta <= ALIGNED_THRESHOLD_DEGREES
    val near = absDelta != null && absDelta <= NEAR_THRESHOLD_DEGREES && !aligned

    // Haptic hanya saat berpindah zona: mendekati arah (±12°) lalu mulai menghadap (±4°).
    var wasNear by remember { mutableStateOf(false) }
    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(near, aligned) {
        if (aligned && !wasAligned) {
            hapticLong()
        } else if (near && !wasNear && !wasAligned) {
            hapticTick()
        }
        wasNear = near
        wasAligned = aligned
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
                    text = "Arah Kiblat",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
            }

            if (qibla == null) {
                FarFajrCard(
                    shape = RoundedCornerShape(FarFajrRadius.Lg),
                    contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Arah kiblat belum dapat dihitung",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = qiblaResult.exceptionOrNull()?.message
                            ?: "Periksa koordinat lokasi di Pengaturan → Lokasi.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            } else {
                FarFajrCard(
                    shape = RoundedCornerShape(FarFajrRadius.Lg),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        QiblaCompassDial(
                            headingDegrees = heading,
                            qiblaBearingDegrees = bearing,
                            aligned = aligned,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                        ) {
                            Text(
                                text = "Arah kiblat",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary,
                            )
                            Text(
                                text = formatDegrees(qibla.bearingDegrees),
                                style = MaterialTheme.typography.displayLarge,
                                color = colors.textPrimary,
                                maxLines = 1,
                            )
                            Text(
                                text = "dari Utara · ${compassPointLabel(qibla.bearingDegrees)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                    QiblaStatusBanner(
                        hasCompass = compassAvailable,
                        heading = heading,
                        delta = delta,
                        aligned = aligned,
                    )
                }

                FarFajrCard(
                    shape = RoundedCornerShape(FarFajrRadius.Lg),
                    contentPadding = PaddingValues(0.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    QiblaInfoRow(
                        icon = FarFajrIcons.Location,
                        title = "Lokasi",
                        value = location.name,
                        subtitle = formatCoordinates(location.latitude, location.longitude),
                    )
                    QiblaInfoDivider()
                    QiblaInfoRow(
                        icon = FarFajrIcons.Compass,
                        title = "Jarak ke Ka'bah",
                        value = formatDistanceKm(qibla.distanceKm),
                        subtitle = "Jarak lingkaran besar dari lokasimu",
                    )
                    QiblaInfoDivider()
                    QiblaInfoRow(
                        icon = FarFajrIcons.Compass,
                        title = "Arah dari Utara sejati",
                        value = "${formatDegrees(qibla.bearingDegrees)} · ${compassPointLabel(qibla.bearingDegrees)}",
                        subtitle = "Dihitung offline oleh Rust core (qibla-engine)",
                    )
                }

                if (!compassAvailable) {
                    QiblaWarningCard(
                        title = if (compassFailed) "Sensor kompas tidak dapat diakses" else "Sensor kompas tidak tersedia",
                        message = if (compassFailed) {
                            "Sensor arah gagal diakses. Gunakan angka arah kiblat di atas dengan kompas manual dari arah Utara."
                        } else {
                            "Perangkat ini tidak memiliki sensor arah (rotation vector atau magnetometer). " +
                                "Gunakan angka arah kiblat di atas dengan kompas manual dari arah Utara."
                        },
                    )
                } else {
                    val accuracy = reading?.accuracy
                    if (accuracy == CompassAccuracy.Low || accuracy == CompassAccuracy.Unreliable) {
                        QiblaWarningCard(
                            title = "Akurasi kompas rendah",
                            message = "Kalibrasi kompas dengan menggerakkan ponsel membentuk angka 8 beberapa kali, " +
                                "jauhkan dari benda logam atau magnet, lalu arahkan kembali ponsel ke kiblat.",
                        )
                    }
                }

                Text(
                    text = "Arah kiblat dihitung dari koordinat Ka'bah (21,4225° LU, 39,8262° BT). " +
                        "Kompas mengoreksi deklinasi magnetik ke Utara sejati memakai model medan magnet perangkat. " +
                        "Jauhkan ponsel dari benda logam atau magnet agar arah tetap akurat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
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

private data class StatusVisual(
    val text: String,
    val container: Color,
    val content: Color,
    val icon: ImageVector,
)

@Composable
private fun QiblaStatusBanner(
    hasCompass: Boolean,
    heading: Float?,
    delta: Float?,
    aligned: Boolean,
) {
    val colors = FarFajrTheme.colors
    val visual = when {
        !hasCompass -> StatusVisual(
            text = "Tanpa sensor kompas — pakai angka arah kiblat di atas dengan kompas manual dari Utara",
            container = colors.surfaceMuted,
            content = colors.textSecondary,
            icon = FarFajrIcons.Info,
        )
        heading == null || delta == null -> StatusVisual(
            text = "Menunggu data kompas…",
            container = colors.surfaceMuted,
            content = colors.textSecondary,
            icon = FarFajrIcons.Compass,
        )
        aligned -> StatusVisual(
            text = "Sudah menghadap kiblat",
            container = colors.accentSoft,
            content = colors.accentText,
            icon = FarFajrIcons.Check,
        )
        abs(delta) <= NEAR_THRESHOLD_DEGREES -> StatusVisual(
            text = "Hampir menghadap kiblat · putar ${if (delta > 0) "kanan" else "kiri"} ${abs(delta).roundToInt()}°",
            container = colors.surfaceMuted,
            content = colors.textPrimary,
            icon = FarFajrIcons.Compass,
        )
        else -> StatusVisual(
            text = "Putar ponsel ke ${if (delta > 0) "kanan" else "kiri"} ${abs(delta).roundToInt()}°",
            container = colors.surfaceMuted,
            content = colors.textPrimary,
            icon = FarFajrIcons.Compass,
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(FarFajrRadius.Md))
            .background(visual.container)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = visual.icon,
            contentDescription = null,
            tint = visual.content,
            modifier = Modifier.size(20.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = visual.text,
                style = MaterialTheme.typography.titleSmall,
                color = visual.content,
            )
            if (hasCompass && heading != null) {
                Text(
                    text = "Arah ponsel ${formatHeading(heading)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = visual.content.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun QiblaInfoRow(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
) {
    val colors = FarFajrTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FarFajrIconTile(icon = icon, size = 32.dp, iconSize = 19.dp)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W600),
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )
        }
    }
}

@Composable
private fun QiblaInfoDivider() {
    androidx.compose.material3.HorizontalDivider(
        modifier = Modifier.padding(start = 58.dp, end = 14.dp),
        thickness = 0.8.dp,
        color = FarFajrTheme.colors.surfaceInset,
    )
}

@Composable
private fun QiblaWarningCard(title: String, message: String) {
    val colors = FarFajrTheme.colors
    FarFajrCard(
        color = colors.surfaceMuted,
        elevated = false,
        shape = RoundedCornerShape(FarFajrRadius.Card),
        contentPadding = PaddingValues(FarFajrSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = FarFajrIcons.Info,
                contentDescription = null,
                tint = colors.warning,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.W600),
                color = colors.textPrimary,
            )
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            textAlign = TextAlign.Start,
        )
    }
}
