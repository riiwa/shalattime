package riiwa.shalattime.app.qibla;

import org.junit.Test;
import static org.junit.Assert.*;

public class QiblaTest {
    @Test
    public void testQiblaFromJakartaApproximately295Degrees() {
        double bearing = Qibla.calculate(-6.2088, 106.8456);
        
        // Expected: ~295° (WNW direction)
        System.out.println("Qibla bearing from Jakarta: " + bearing + "°");
        assertTrue("Bearing in expected range", bearing > 290 && bearing < 300);
    }

    @Test
    public void testQiblaFromMeccaItself() {
        double bearing = Qibla.calculate(21.4225, 39.8262);
        
        // At Kaaba, qibla is undefined — implementation returns 0
        System.out.println("Qibla bearing from Mecca: " + bearing + "°");
        assertTrue("At Kaaba", bearing >= 0 && bearing < 360);
    }

    @Test
    public void testQiblaFromVariousIndonesianCities() {
        double[][] cities = {
            {-6.2088, 106.8456}, // Jakarta
            {-7.2575, 112.7521}, // Surabaya
            {3.5952, 98.6722},   // Medan
            {-5.1477, 119.4327}, // Makassar
            {-8.6500, 115.2167}  // Denpasar
        };
        
        String[] names = {"Jakarta", "Surabaya", "Medan", "Makassar", "Denpasar"};
        
        System.out.println("\nQibla bearings from Indonesian cities:");
        for (int i = 0; i < cities.length; i++) {
            double bearing = Qibla.calculate(cities[i][0], cities[i][1]);
            System.out.println("  " + names[i] + ": " + String.format("%.1f", bearing) + "°");
            assertTrue(names[i] + " bearing valid", bearing >= 0 && bearing < 360);
        }
    }

    @Test
    public void testQiblaBearingNormalizedTo0To360() {
        // Test from extreme longitude (wrapping)
        double bearing1 = Qibla.calculate(0.0, -170.0);
        double bearing2 = Qibla.calculate(0.0, 170.0);
        
        assertTrue("Bearing 1 normalized", bearing1 >= 0 && bearing1 < 360);
        assertTrue("Bearing 2 normalized", bearing2 >= 0 && bearing2 < 360);
    }

    @Test
    public void testQiblaBearingCloseToKaaba() {
        // Very close to Kaaba (1 km away)
        double bearing = Qibla.calculate(21.4300, 39.8262);
        
        System.out.println("Qibla bearing 1 km north of Kaaba: " + bearing + "°");
        // Should point roughly south (around 180°)
        assertTrue("Points roughly south", Math.abs(bearing - 180.0) < 20);
    }
}
