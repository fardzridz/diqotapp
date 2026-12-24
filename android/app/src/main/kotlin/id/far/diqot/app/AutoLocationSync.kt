package id.far.diqot.app

import android.content.Context
import id.far.diqot.core.preferences.GENERIC_LOCATION_CURRENT
import id.far.diqot.core.preferences.LocationSettings
import id.far.diqot.platform.location.DeviceLocationProvider
import id.far.diqot.platform.location.PlaceNameResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.TimeZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Sinkronisasi lokasi otomatis: mengambil posisi perangkat (GPS/jaringan) dan menghasilkan
 * [LocationSettings] baru bila pengguna berpindah cukup jauh, zona waktu perangkat berubah,
 * atau nama tempat perlu disegarkan (sekali per proses).
 * Dipanggil dari [DiqotApp] saat konten pertama tampil dan setiap aplikasi kembali ke depan.
 */
internal class AutoLocationSync(context: Context) {
    private val appContext = context.applicationContext
    private val provider = DeviceLocationProvider(appContext)
    private val resolver = PlaceNameResolver(appContext)
    private var lastAttemptAtMs = 0L
    private var nameCheckedThisProcess = false

    suspend fun fetchIfMoved(
        current: LocationSettings,
        minMoveMeters: Double = 250.0,
        minIntervalMs: Long = 15_000L,
    ): LocationSettings? {
        val now = System.currentTimeMillis()
        if (now - lastAttemptAtMs < minIntervalMs) return null
        if (!provider.hasLocationPermission()) return null
        lastAttemptAtMs = now

        val device = withContext(Dispatchers.IO) { provider.currentLocation(timeoutMs = 7_000L) } ?: return null
        val movedMeters = distanceMeters(current.latitude, current.longitude, device.latitude, device.longitude)
        val timezone = TimeZone.getDefault().id
        val timezoneChanged = current.timezone != timezone
        val altitudeFound = !current.elevationKnown && device.elevationM != null
        val metadataMissing = altitudeFound || current.updatedAtEpochMs <= 0L || current.accuracyM < 0.0 || current.source.isBlank()
        // Sekali per proses: segarkan nama tempat agar koreksi desa/kelurahan (OpenStreetMap) ikut terbarui.
        val shouldCheckName = !nameCheckedThisProcess
        if (movedMeters < minMoveMeters && !timezoneChanged && !shouldCheckName && !metadataMissing) return null

        val resolvedName = withContext(Dispatchers.IO) {
            resolver.resolve(device.latitude, device.longitude)
        } ?: GENERIC_LOCATION_CURRENT
        nameCheckedThisProcess = true
        if (movedMeters < minMoveMeters && !timezoneChanged && !metadataMissing && resolvedName == current.name) return null

        return LocationSettings(
            name = resolvedName,
            latitude = device.latitude,
            longitude = device.longitude,
            elevationM = device.elevationM ?: 0.0,
            elevationKnown = device.elevationM != null,
            timezone = timezone,
            updatedAtEpochMs = device.measuredAtEpochMs,
            accuracyM = device.accuracyM?.toDouble() ?: -1.0,
            source = device.provider.orEmpty(),
        )
    }
}

internal fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val earthRadius = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
    return earthRadius * 2 * atan2(sqrt(a), sqrt(1 - a))
}
