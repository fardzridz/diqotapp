package id.far.diqot.platform.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class DeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val elevationM: Double,
    val accuracyM: Float?,
    val provider: String?,
)

class DeviceLocationProvider(context: Context) {
    private val appContext = context.applicationContext
    private val locationManager: LocationManager? =
        appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    fun hasLocationPermission(): Boolean {
        val fine = appContext.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = appContext.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun lastKnownLocation(): DeviceLocation? {
        if (!hasLocationPermission()) return null
        val manager = locationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        )
        val candidates = providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }
        val now = System.currentTimeMillis()
        // Utamakan fix segar (<= 5 menit) dengan akurasi terbaik; jika tidak ada, ambil yang paling baru.
        val fresh = candidates.filter { now - it.time <= 5 * 60_000L && it.hasAccuracy() }
        val best = fresh.minByOrNull { it.accuracy } ?: candidates.maxByOrNull { it.time } ?: return null
        return best.toDeviceLocation()
    }

    /**
     * Meminta lokasi terbaik dari GPS & Network dalam satu jendela waktu (bukan sekadar fix pertama).
     * - Mengumpulkan semua fix sampai [timeoutMs]; berhenti lebih awal bila sudah ada fix GPS akurasi <= 25 m.
     * - Memilih fix segar (<= 3 menit) dengan akurasi terkecil.
     * - Jika tidak ada fix baru sama sekali, fallback ke [lastKnownLocation].
     */
    @SuppressLint("MissingPermission")
    suspend fun currentLocation(timeoutMs: Long = 9_000L): DeviceLocation? {
        if (!hasLocationPermission()) return null
        val manager = locationManager ?: return null

        val enabledProviders = buildList {
            if (runCatching { manager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (runCatching { manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
        }
        if (enabledProviders.isEmpty()) return lastKnownLocation()

        val collected = mutableListOf<Location>()
        val early: Location? = withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<Location?> { continuation ->
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        collected += location
                        val accurateGps = location.provider == LocationManager.GPS_PROVIDER &&
                            location.hasAccuracy() && location.accuracy <= 25f
                        if (accurateGps) {
                            runCatching { manager.removeUpdates(this) }
                            if (continuation.isActive) {
                                continuation.resume(location)
                            }
                        }
                    }

                    override fun onProviderEnabled(provider: String) = Unit

                    override fun onProviderDisabled(provider: String) = Unit

                    @Deprecated("Deprecated in Java")
                    @Suppress("DEPRECATION")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                }

                var requested = false
                for (provider in enabledProviders) {
                    @Suppress("DEPRECATION")
                    val ok = runCatching {
                        manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                    }.isSuccess
                    if (ok) requested = true
                }

                if (!requested) {
                    if (continuation.isActive) continuation.resume(null)
                    return@suspendCancellableCoroutine
                }

                continuation.invokeOnCancellation {
                    runCatching { manager.removeUpdates(listener) }
                }
            }
        }

        val now = System.currentTimeMillis()
        return early?.toDeviceLocation() ?: pickBest(collected, now) ?: lastKnownLocation()
    }

    private fun pickBest(collected: List<Location>, nowMs: Long): DeviceLocation? {
        if (collected.isEmpty()) return null
        val fresh = collected.filter { nowMs - it.time <= 3 * 60_000L }
        val pool = if (fresh.isNotEmpty()) fresh else collected
        val best = pool.minByOrNull { if (it.hasAccuracy()) it.accuracy else Float.MAX_VALUE } ?: return null
        return best.toDeviceLocation()
    }

    private fun Location.toDeviceLocation(): DeviceLocation {
        return DeviceLocation(
            latitude = latitude,
            longitude = longitude,
            elevationM = if (hasAltitude()) altitude else 0.0,
            accuracyM = if (hasAccuracy()) accuracy else null,
            provider = provider,
        )
    }
}
