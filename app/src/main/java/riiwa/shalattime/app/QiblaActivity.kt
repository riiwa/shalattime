package riiwa.shalattime.app

import android.hardware.SensorManager
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.location.LocationResolver
import riiwa.shalattime.app.qibla.CompassSensor
import riiwa.shalattime.app.qibla.Qibla
import riiwa.shalattime.app.qibla.QiblaCompassState
import riiwa.shalattime.app.qibla.QiblaCompassView
import kotlin.math.abs

/**
 * Qibla finder, simplified in 0.0.6 to match the original APK's
 * compass tab (live reference:
 * `screenshots/original-apk/compass-tab.png`): the dial is just
 * N/E/S/W letters, four diagonal ticks, a small north triangle and
 * one green needle at the bearing — no degree readout, no distance
 * text (the 0.0.5 screen led with a giant "295° / 7920 km" and hid
 * the dial entirely when there was no sensor; the original always
 * shows the dial, needle static north-up, with small no-sensor /
 * warning icons). The dial still rotates with the sensor when one
 * exists, with aligned/turn guidance and a calibration hint.
 * Bearing math is unchanged ([Qibla]: 295° / 7920 km for Jakarta).
 */
class QiblaActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs
    private lateinit var compassView: QiblaCompassView
    private lateinit var tvStatus: TextView
    private lateinit var tvCalibration: TextView
    private lateinit var tvNoCompass: TextView
    private var compassSensor: CompassSensor? = null
    private var qiblaBearing: Float = 0f
    private var hasFix = false

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qibla)

        prefs = Prefs(this)
        compassView = findViewById(R.id.compassView)
        tvStatus = findViewById(R.id.tvStatus)
        tvCalibration = findViewById(R.id.tvCalibration)
        tvNoCompass = findViewById(R.id.tvNoCompass)

        val loc = LocationResolver.resolveSync(this, prefs)
        qiblaBearing = Qibla.bearing(loc.lat, loc.lon).toFloat()
        compassView.qiblaBearing = qiblaBearing

        val sensor = CompassSensor(this)
        if (!sensor.isAvailable) {
            // No sensor at all (Tinydroid included): the dial stays
            // visible, static north-up with the needle at the bearing
            // — like the original — and one short note explains it.
            tvStatus.text = getString(R.string.no_compass)
            tvNoCompass.visibility = View.VISIBLE
            tvNoCompass.text = getString(R.string.qibla_no_sensor_detail)
            return
        }

        tvStatus.text = getString(R.string.qibla_waiting)
        compassSensor = sensor
        sensor.onHeadingChanged = { azimuth ->
            hasFix = true
            compassView.setAzimuth(azimuth)
            val diff = QiblaCompassState.bearingDifference(azimuth, qiblaBearing)
            val heading = QiblaCompassState.normalizeDegrees(azimuth).toInt()
            if (QiblaCompassState.isAligned(diff)) {
                tvStatus.text = getString(R.string.qibla_aligned)
                tvStatus.setTextColor(resolveAccent())
            } else if (diff > 0) {
                tvStatus.text = getString(R.string.qibla_turn_right, abs(diff).toInt(), heading)
                tvStatus.setTextColor(resolveOnSurface())
            } else {
                tvStatus.text = getString(R.string.qibla_turn_left, abs(diff).toInt(), heading)
                tvStatus.setTextColor(resolveOnSurface())
            }
        }
        sensor.onAccuracyChanged = { accuracy ->
            tvCalibration.visibility =
                if (accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE) View.VISIBLE else View.GONE
        }
        sensor.start()
    }

    private fun resolveAccent(): Int {
        val tv = android.util.TypedValue()
        theme.resolveAttribute(
            com.google.android.material.R.attr.colorPrimary, tv, true
        )
        return tv.data
    }

    private fun resolveOnSurface(): Int {
        val tv = android.util.TypedValue()
        theme.resolveAttribute(
            com.google.android.material.R.attr.colorOnSurface, tv, true
        )
        return tv.data
    }

    override fun onPause() {
        super.onPause()
        compassSensor?.stop()
    }

    override fun onResume() {
        super.onResume()
        compassSensor?.start()
    }
}
