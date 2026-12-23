package id.far.diqot.feature.qibla

import java.util.Locale
import kotlin.math.abs

private val IndonesianLocale: Locale = Locale.forLanguageTag("id-ID")

private val CompassPointNames = listOf(
    "Utara", "Timur Laut", "Timur", "Tenggara", "Selatan", "Barat Daya", "Barat", "Barat Laut",
)

internal fun normalizeDegrees(value: Float): Float = ((value % 360f) + 360f) % 360f

/**
 * Selisih sudut bertanda dari [fromDegrees] ke [toDegrees] dalam rentang [-180, 180).
 * Positif berarti tujuan berada searah jarum jam (ke kanan).
 */
internal fun signedAngleDelta(fromDegrees: Float, toDegrees: Float): Float {
    var delta = (toDegrees - fromDegrees) % 360f
    if (delta >= 180f) delta -= 360f
    if (delta < -180f) delta += 360f
    return delta
}

internal fun formatDegrees(value: Double): String = String.format(IndonesianLocale, "%.1f°", value)

internal fun formatHeading(value: Float): String = String.format(IndonesianLocale, "%.0f°", normalizeDegrees(value))

internal fun formatDistanceKm(km: Double): String = when {
    km >= 1000.0 -> String.format(IndonesianLocale, "%,.0f km", km)
    km >= 10.0 -> String.format(IndonesianLocale, "%.0f km", km)
    else -> String.format(IndonesianLocale, "%.1f km", km)
}

internal fun formatCoordinates(latitude: Double, longitude: Double): String {
    val latDirection = if (latitude < 0) "LS" else "LU"
    val lonDirection = if (longitude < 0) "BB" else "BT"
    return String.format(
        IndonesianLocale,
        "%.2f° %s · %.2f° %s",
        abs(latitude),
        latDirection,
        abs(longitude),
        lonDirection,
    )
}

/** Nama 8 arah mata angin Indonesia untuk bearing 0–360°. */
internal fun compassPointLabel(bearingDegrees: Double): String {
    val normalized = ((bearingDegrees % 360.0) + 360.0) % 360.0
    val index = (((normalized + 22.5) / 45.0).toInt()) % CompassPointNames.size
    return CompassPointNames[index]
}
