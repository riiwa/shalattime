package riiwa.shalattime.app.qibla

import kotlin.math.*

/**
 * Qibla bearing calculation using great-circle initial bearing formula.
 * No external dependencies — pure spherical geodesy math.
 */
object QiblaBearing {
    // Kaaba coordinates (from RE-REPORT.md)
    private const val KAABA_LAT = 21.4225
    private const val KAABA_LNG = 39.8262

    /**
     * Calculate initial bearing from user location to Kaaba.
     * Uses spherical geodesy great-circle bearing formula.
     * 
     * @param fromLat User latitude in decimal degrees
     * @param fromLng User longitude in decimal degrees
     * @return Bearing in degrees (0-360, clockwise from North)
     */
    fun calculate(fromLat: Double, fromLng: Double): Double {
        // Handle edge case: already at Kaaba
        if (abs(fromLat - KAABA_LAT) < 0.0001 && abs(fromLng - KAABA_LNG) < 0.0001) {
            return 0.0
        }

        val lat1 = fromLat * PI / 180
        val lat2 = KAABA_LAT * PI / 180
        val dLng = (KAABA_LNG - fromLng) * PI / 180

        val y = sin(dLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
        
        val bearing = atan2(y, x) * 180 / PI
        
        // Normalize to 0-360
        return (bearing + 360) % 360
    }
}
