package riiwa.shalattime.app.qibla

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * Compass heading provider.
 *
 * Rotation-vector sensor first; when the device has none, falls back to
 * accelerometer + magnetometer fusion with a low-pass filter — the
 * fallback from hassaanjamil/hj-qibla-compass
 * (`qibla/.../CompassSensors.kt`, Apache License 2.0, see
 * THIRD_PARTY_NOTICES.md §3.5), adapted from Compose `remember` state
 * to this app's plain listener callbacks. Returns null heading (and
 * [isAvailable] == false) only when neither path exists, so the UI can
 * hide the dial cleanly instead of showing a dead needle.
 *
 * `onAccuracyChanged` reports the sensor accuracy
 * ([SensorManager.SENSOR_STATUS_UNRELIABLE] etc.) so the UI can show a
 * calibration hint when the compass cannot be trusted.
 */
class CompassSensor(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    var onHeadingChanged: ((Float) -> Unit)? = null
    var onAccuracyChanged: ((Int) -> Unit)? = null

    private val rotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)
    private val accelerometerReading = FloatArray(3)
    private val magnetometerReading = FloatArray(3)
    private var hasAccelerometer = false
    private var hasMagnetometer = false

    val isAvailable: Boolean
        get() = rotationSensor != null ||
            (accelerometer != null && magnetometer != null)

    fun start() {
        if (rotationSensor != null) {
            sensorManager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
        } else {
            accelerometer?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
            magnetometer?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            emitHeading()
            return
        }
        // Accelerometer + magnetometer fallback (low-pass, alpha 0.97).
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                lowPass(event.values, accelerometerReading)
                hasAccelerometer = true
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                lowPass(event.values, magnetometerReading)
                hasMagnetometer = true
            }
            else -> return
        }
        if (hasAccelerometer && hasMagnetometer) {
            val ok = SensorManager.getRotationMatrix(
                rotationMatrix, null, accelerometerReading, magnetometerReading
            )
            if (ok) emitHeading()
        }
    }

    private fun emitHeading() {
        SensorManager.getOrientation(rotationMatrix, orientation)
        val azimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
        onHeadingChanged?.invoke(QiblaCompassState.normalizeDegrees(azimuth))
    }

    private fun lowPass(input: FloatArray, output: FloatArray, alpha: Float = 0.97f) {
        for (i in input.indices) {
            output[i] = alpha * output[i] + (1f - alpha) * input[i]
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        onAccuracyChanged?.invoke(accuracy)
    }
}
