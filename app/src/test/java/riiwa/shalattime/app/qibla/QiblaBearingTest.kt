package riiwa.shalattime.app.qibla

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class QiblaBearingTest {
    @Test
    fun `qibla from Jakarta is approximately 295 degrees`() {
        val bearing = QiblaBearing.calculate(-6.2088, 106.8456)
        
        // Expected: ~295° (WNW direction)
        println("Qibla bearing from Jakarta: ${bearing}°")
        assertTrue("Bearing in expected range", bearing > 290 && bearing < 300)
    }

    @Test
    fun `qibla from Mecca itself returns zero or is handled gracefully`() {
        val bearing = QiblaBearing.calculate(21.4225, 39.8262)
        
        // At Kaaba, qibla is undefined — implementation returns 0
        println("Qibla bearing from Mecca: ${bearing}°")
        assertTrue("At Kaaba", bearing >= 0 && bearing < 360)
    }

    @Test
    fun `qibla from various Indonesian cities`() {
        val cities = mapOf(
            "Jakarta" to Pair(-6.2088, 106.8456),
            "Surabaya" to Pair(-7.2575, 112.7521),
            "Medan" to Pair(3.5952, 98.6722),
            "Makassar" to Pair(-5.1477, 119.4327),
            "Denpasar" to Pair(-8.6500, 115.2167)
        )
        
        println("\nQibla bearings from Indonesian cities:")
        cities.forEach { (name, coords) ->
            val bearing = QiblaBearing.calculate(coords.first, coords.second)
            println("  $name: ${String.format("%.1f", bearing)}°")
            assertTrue("$name bearing valid", bearing >= 0 && bearing < 360)
        }
    }

    @Test
    fun `qibla bearing normalized to 0-360`() {
        // Test from extreme longitude (wrapping)
        val bearing1 = QiblaBearing.calculate(0.0, -170.0)
        val bearing2 = QiblaBearing.calculate(0.0, 170.0)
        
        assertTrue("Bearing 1 normalized", bearing1 >= 0 && bearing1 < 360)
        assertTrue("Bearing 2 normalized", bearing2 >= 0 && bearing2 < 360)
    }

    @Test
    fun `qibla bearing close to Kaaba coordinates`() {
        // Very close to Kaaba (1 km away)
        val bearing = QiblaBearing.calculate(21.4300, 39.8262)
        
        println("Qibla bearing 1 km north of Kaaba: ${bearing}°")
        // Should point roughly south (around 180°)
        assertTrue("Points roughly south", abs(bearing - 180.0) < 20)
    }
}
