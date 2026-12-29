package riiwa.shalattime.app

import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.location.LocationResolver
import riiwa.shalattime.app.qibla.CompassSensor
import riiwa.shalattime.app.qibla.Qibla

class QiblaActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs
    private lateinit var tvBearing: TextView
    private lateinit var tvDistance: TextView
    private lateinit var ivCompass: ImageView
    private lateinit var tvNoCompass: TextView
    private var compassSensor: CompassSensor? = null
    private var qiblaBearing: Float = 0f
    
    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qibla)
        
        prefs = Prefs(this)
        tvBearing = findViewById(R.id.tvBearing)
        tvDistance = findViewById(R.id.tvDistance)
        ivCompass = findViewById(R.id.ivCompass)
        tvNoCompass = findViewById(R.id.tvNoCompass)
        
        val location = getLocation()
        if (location == null) {
            tvBearing.text = "--"
            tvDistance.text = getString(R.string.select_city)
            return
        }
        
        val (lat, lon) = location
        qiblaBearing = Qibla.bearing(lat, lon).toFloat()
        val distance = Qibla.distance(lat, lon).toInt()
        
        tvBearing.text = getString(R.string.degrees, qiblaBearing.toInt())
        tvDistance.text = getString(R.string.distance_to_kaaba, distance)
        
        val sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        
        if (rotationSensor != null) {
            compassSensor = CompassSensor(this)
            compassSensor?.onHeadingChanged = { azimuth ->
                val rotation = qiblaBearing - azimuth
                ivCompass.rotation = rotation
            }
            compassSensor?.start()
        } else {
            ivCompass.rotation = qiblaBearing
            tvNoCompass.visibility = View.VISIBLE
        }
    }
    
    override fun onPause() {
        super.onPause()
        compassSensor?.stop()
    }
    
    override fun onResume() {
        super.onResume()
        compassSensor?.start()
    }
    
    private fun getLocation(): Pair<Double, Double>? {
        // GPS first when auto location is on (same resolution as the app).
        val prefs = Prefs(this)
        val loc = LocationResolver.resolveSync(this, prefs)
        return loc.lat to loc.lon
    }
}
