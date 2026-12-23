package id.far.diqot.platform.sensor

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

enum class CompassAccuracy {
    High,
    Medium,
    Low,
    Unreliable,
}

data class CompassReading(
    /** Arah hadap atas ponsel dari Utara sejati, derajat 0–360 searah jarum jam. */
    val trueHeadingDegrees: Float,
    /** Arah hadap dari Utara magnetik sebelum koreksi deklinasi, derajat 0–360. */
    val magneticHeadingDegrees: Float,
    /** Deklinasi magnetik di lokasi (° timur positif). */
    val declinationDegrees: Float,
    val accuracy: CompassAccuracy,
)

/**
 * Penyedia arah kompas real-time dari sensor perangkat:
 * - memakai `TYPE_ROTATION_VECTOR` bila tersedia (paling stabil, sudah tergabung);
 * - fallback ke `TYPE_ACCELEROMETER` + `TYPE_MAGNETIC_FIELD` dengan `getRotationMatrix`;
 * - mengoreksi Utara magnetik → Utara sejati memakai `GeomagneticField` (model WMM Android);
 * - memfilter heading dengan low-pass pada selisih sudut agar jarum tidak bergetar.
 */
class CompassProvider(context: Context) {
    private val appContext = context.applicationContext
    private val sensorManager: SensorManager? = appContext.getSystemService(SensorManager::class.java)

    private val rotationVectorSensor: Sensor? by lazy {
        sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    }
    private val accelerometerSensor: Sensor? by lazy {
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }
    private val magneticSensor: Sensor? by lazy {
        sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    }

    fun hasCompass(): Boolean {
        if (sensorManager == null) return false
        if (rotationVectorSensor != null) return true
        return accelerometerSensor != null && magneticSensor != null
    }

    fun readings(
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double = 0.0,
    ): Flow<CompassReading> = callbackFlow {
        val manager = sensorManager
        if (manager == null || !hasCompass()) {
            close()
            return@callbackFlow
        }

        val declination = runCatching {
            GeomagneticField(
                latitude.toFloat(),
                longitude.toFloat(),
                altitudeMeters.toFloat(),
                System.currentTimeMillis(),
            ).declination
        }.getOrDefault(0f)

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var gravity: FloatArray? = null
        var geomagnetic: FloatArray? = null
        var smoothedHeading: Float? = null
        var magneticAccuracy = CompassAccuracy.Medium

        fun emitFromRotationMatrix(accuracy: CompassAccuracy) {
            SensorManager.getOrientation(rotationMatrix, orientation)
            val magneticHeading = normalizeDegrees(Math.toDegrees(orientation[0].toDouble()).toFloat())
            val trueHeading = normalizeDegrees(magneticHeading + declination)
            val smoothed = smoothHeading(smoothedHeading, trueHeading)
            smoothedHeading = smoothed
            trySend(
                CompassReading(
                    trueHeadingDegrees = smoothed,
                    magneticHeadingDegrees = magneticHeading,
                    declinationDegrees = declination,
                    accuracy = accuracy,
                )
            )
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        emitFromRotationMatrix(event.accuracy.toCompassAccuracy())
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        gravity = event.values.clone()
                        val g = gravity
                        val m = geomagnetic
                        if (g != null && m != null && SensorManager.getRotationMatrix(rotationMatrix, null, g, m)) {
                            emitFromRotationMatrix(magneticAccuracy)
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        geomagnetic = event.values.clone()
                        magneticAccuracy = event.accuracy.toCompassAccuracy()
                        val g = gravity
                        val m = geomagnetic
                        if (g != null && m != null && SensorManager.getRotationMatrix(rotationMatrix, null, g, m)) {
                            emitFromRotationMatrix(magneticAccuracy)
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    magneticAccuracy = accuracy.toCompassAccuracy()
                }
            }
        }

        val rotationVector = rotationVectorSensor
        var registeredRotation = false
        var registeredAccel = false
        var registeredMag = false
        if (rotationVector != null) {
            registeredRotation = manager.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_GAME)
        }
        // Fallback akselelerometer + magnetometer, juga bila rotation vector gagal didaftarkan.
        if (!registeredRotation) {
            val accel = accelerometerSensor
            val magnetic = magneticSensor
            if (accel != null && magnetic != null) {
                registeredAccel = manager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
                if (registeredAccel) {
                    registeredMag = manager.registerListener(listener, magnetic, SensorManager.SENSOR_DELAY_GAME)
                }
                if (registeredAccel && !registeredMag) {
                    // Jangan tinggalkan listener accel terdaftar bila magnetometer gagal.
                    manager.unregisterListener(listener, accel)
                    registeredAccel = false
                }
            }
        }
        if (!registeredRotation && !(registeredAccel && registeredMag)) {
            close()
            return@callbackFlow
        }

        awaitClose {
            manager.unregisterListener(listener)
        }
    }
}

private const val HEADING_SMOOTHING = 0.16f

private fun normalizeDegrees(value: Float): Float = ((value % 360f) + 360f) % 360f

private fun signedDelta(from: Float, to: Float): Float {
    var delta = (to - from) % 360f
    if (delta >= 180f) delta -= 360f
    if (delta < -180f) delta += 360f
    return delta
}

private fun smoothHeading(previous: Float?, next: Float): Float {
    if (previous == null) return next
    return normalizeDegrees(previous + signedDelta(previous, next) * HEADING_SMOOTHING)
}

private fun Int.toCompassAccuracy(): CompassAccuracy = when (this) {
    SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassAccuracy.High
    SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassAccuracy.Medium
    SensorManager.SENSOR_STATUS_ACCURACY_LOW -> CompassAccuracy.Low
    SensorManager.SENSOR_STATUS_UNRELIABLE -> CompassAccuracy.Unreliable
    else -> CompassAccuracy.Medium
}
