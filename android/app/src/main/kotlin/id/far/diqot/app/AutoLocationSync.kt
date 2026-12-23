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
 * [LocationSettings] baru bila pengguna berpindah cukup jauh atau zona waktu perangkat berubah.
 * Dipanggil dari [DiqotApp] setiap aplikasi kembali ke depan (ON_RESUME).
 */
internal class AutoLocationSync(context: Context) {
    private val appContext = context.applicationContext
    private val provider = DeviceLocationProvider(appContext)
    private val resolver = PlaceNameResolver(appContext)
    private var lastAttemptAtMs = 0L
    private var nameFormatChecked = false

    suspend fun fetchIfMoved(
        current: LocationSettings,
        minMoveMeters: Double = 250.0,
        minIntervalMs: Long = 15_000L,
    ): LocationSettings? {
        val now = System.currentTimeMillis()
        if (now - lastAttemptAtMs < minIntervalMs) return null
        if (!provider.hasLocationPermission()) return null
        lastAttemptAtMs = now

        val device = withContext(Dispatchers.IO) { provider.currentLocation(timeoutMs = 6_000L) } ?: return null
        val movedMeters = distanceMeters(current.latitude, current.longitude, device.latitude, device.longitude)
        val timezone = TimeZone.getDefault().id
        // Nama lama tanpa desa/kelurahan di-resolve ulang sekali per proses agar ikut format baru.
        val nameNeedsVillageUpgrade = !nameFormatChecked && !hasVillageLabel(current.name)
        nameFormatChecked = true
        if (movedMeters < minMoveMeters && !nameNeedsVillageUpgrade && current.timezone == timezone) return null

        val resolvedName = withContext(Dispatchers.IO) {
            resolver.resolve(device.latitude, device.longitude)
        } ?: GENERIC_LOCATION_CURRENT
        return LocationSettings(
            name = resolvedName,
            latitude = device.latitude,
            longitude = device.longitude,
            elevationM = device.elevationM,
            timezone = timezone,
        )
    }
}

private fun hasVillageLabel(name: String): Boolean {
    val lower = name.trim().lowercase()
    return lower.startsWith("desa ") || lower.startsWith("kelurahan ") ||
        lower.startsWith("ds. ") || lower.startsWith("kel. ")
}

internal fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val earthRadius = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
    return earthRadius * 2 * atan2(sqrt(a), sqrt(1 - a))
}
