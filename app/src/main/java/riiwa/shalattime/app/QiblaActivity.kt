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
 * Qibla finder, redesigned in 0.0.5 — simple yet modern, after the
 * pattern of hassaanjamil/hj-qibla-compass (Apache-2.0) and
 * medyas/flutter_qiblah (MIT): one clean circular compass with a Kaaba
 * marker at the bearing, a big degree readout, distance to Makkah, a
 * clear aligned state, and a calibration hint when the sensor is
 * unreliable. No extra panels.
 *
 * Fixes the old screen's cosmetic bug: the needle was static and the
 * "No compass sensor available" text overlapped it. The dial is now a
 * real rotating [QiblaCompassView], and when the device has no compass
 * sensor at all the dial is hidden (GONE) and the message sits in the
 * normal vertical flow below the readout — nothing can overlap
 * anything. Bearing/distance are always shown as text, with or without
 * a sensor. Bearing math is unchanged ([Qibla]: 295° / 7920 km for
 * Jakarta).
 */
class QiblaActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs
    private lateinit var tvBearing: TextView
    private lateinit var tvDirection: TextView
    private lateinit var tvDistance: TextView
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
        tvBearing = findViewById(R.id.tvBearing)
        tvDirection = findViewById(R.id.tvDirection)
        tvDistance = findViewById(R.id.tvDistance)
        compassView = findViewById(R.id.compassView)
        tvStatus = findViewById(R.id.tvStatus)
        tvCalibration = findViewById(R.id.tvCalibration)
        tvNoCompass = findViewById(R.id.tvNoCompass)

        val loc = LocationResolver.resolveSync(this, prefs)
        qiblaBearing = Qibla.bearing(loc.lat, loc.lon).toFloat()
        val distance = Qibla.distance(loc.lat, loc.lon).toInt()

        tvBearing.text = getString(R.string.degrees, qiblaBearing.toInt())
        tvDirection.text = QiblaCompassState.toCardinalDirection(qiblaBearing)
        tvDistance.text = getString(R.string.distance_to_kaaba, distance)
        compassView.qiblaBearing = qiblaBearing

        val sensor = CompassSensor(this)
        if (!sensor.isAvailable) {
            // No sensor at all (Tinydroid included): hide the dial, show
            // the message in the flow — no overlap, bearing still visible.
            compassView.visibility = View.GONE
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
