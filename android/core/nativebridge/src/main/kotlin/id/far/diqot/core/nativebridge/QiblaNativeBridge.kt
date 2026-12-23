package id.far.diqot.core.nativebridge

import uniffi.diqot_core.DiqotException
import uniffi.diqot_core.computeQibla
import uniffi.diqot_core.uniffiEnsureInitialized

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
        } catch (e: DiqotException) {
            val readable = when (e) {
                is DiqotException.InvalidInput -> e.reason
                is DiqotException.Unsupported -> e.reason
                is DiqotException.InvalidContent -> e.reason
            }.ifBlank { "Koordinat lokasi tidak valid." }
            when (e) {
                is DiqotException.InvalidInput -> Result.failure(InvalidQiblaInputException(readable))
                else -> Result.failure(NativeBridgeException(readable))
            }
        } catch (t: Throwable) {
            Result.failure(
                NativeBridgeException(
                    t.message?.takeIf { it.isNotBlank() }
                        ?: "Gagal memanggil Diqot native core untuk arah kiblat."
                )
            )
        }
    }
}
