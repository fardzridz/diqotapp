package id.farfajr.core.nativebridge

import uniffi.far_fajr_core.FarFajrException
import uniffi.far_fajr_core.computeQibla
import uniffi.far_fajr_core.uniffiEnsureInitialized

/** Arah kiblat dari Utara sejati (derajat 0–360 searah jarum jam) dan jarak ke Ka'bah (km). */
data class QiblaDirection(
    val bearingDegrees: Double,
    val distanceKm: Double,
)

class InvalidQiblaInputException(message: String) : NativeBridgeException(message)

/** Wrapper tipis di atas generated UniFFI bindings untuk arah kiblat. */
object QiblaNativeBridge {
    @Volatile
    private var initialized = false

    @Synchronized
    private fun ensureInitialized() {
        if (!initialized) {
            uniffiEnsureInitialized()
            initialized = true
        }
    }

    fun compute(latitude: Double, longitude: Double): Result<QiblaDirection> {
        return try {
            ensureInitialized()
            val result = computeQibla(latitude, longitude)
            Result.success(QiblaDirection(result.bearingDegrees, result.distanceKm))
        } catch (e: FarFajrException) {
            val readable = when (e) {
                is FarFajrException.InvalidInput -> e.reason
                is FarFajrException.Unsupported -> e.reason
                is FarFajrException.InvalidContent -> e.reason
            }.ifBlank { "Koordinat lokasi tidak valid." }
            when (e) {
                is FarFajrException.InvalidInput -> Result.failure(InvalidQiblaInputException(readable))
                else -> Result.failure(NativeBridgeException(readable))
            }
        } catch (t: Throwable) {
            Result.failure(
                NativeBridgeException(
                    t.message?.takeIf { it.isNotBlank() }
                        ?: "Gagal memanggil far-fajr native core untuk arah kiblat."
                )
            )
        }
    }
}
