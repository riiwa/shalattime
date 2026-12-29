package riiwa.shalattime.app.engine;

import org.junit.Test;
import static org.junit.Assert.*;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.TimeZone;

public class PrayerCalculatorTest {
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    
    {
        dateFormat.setTimeZone(TimeZone.getTimeZone("Asia/Jakarta"));
    }

    @Test
    public void testJakartaPrayerTimes20261229() {
        PrayerCalculator calculator = new PrayerCalculator(20.0, 18.0); // Kemenag Indonesia
        
        Calendar date = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"));
        date.set(2026, Calendar.DECEMBER, 29, 0, 0, 0);
        date.set(Calendar.MILLISECOND, 0);
        
        PrayerCalculator.PrayerTimes times = calculator.calculate(-6.2088, 106.8456, date);
        
        // Sanity checks: order must be Fajr < Sunrise < Dhuhr < Asr < Maghrib < Isha
        assertTrue("Fajr before Sunrise", times.fajr < times.sunrise);
        assertTrue("Sunrise before Dhuhr", times.sunrise < times.dhuhr);
        assertTrue("Dhuhr before Asr", times.dhuhr < times.asr);
        assertTrue("Asr before Maghrib", times.asr < times.maghrib);
        assertTrue("Maghrib before Isha", times.maghrib < times.isha);
        
        // Dhuhr should be near local noon (12:00 ± 30 min)
        Calendar dhuhrDate = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"));
        dhuhrDate.setTimeInMillis(times.dhuhr);
        int dhuhrHour = dhuhrDate.get(Calendar.HOUR_OF_DAY);
        int dhuhrMinute = dhuhrDate.get(Calendar.MINUTE);
        assertTrue("Dhuhr near noon", dhuhrHour == 12 || (dhuhrHour == 11 && dhuhrMinute > 30));
        
        // Print actual times for verification
        System.out.println("Jakarta 2026-12-29 prayer times (Kemenag Indonesia 20°/18°):");
        System.out.println("  Fajr:    " + dateFormat.format(times.fajr));
        System.out.println("  Sunrise: " + dateFormat.format(times.sunrise));
        System.out.println("  Dhuhr:   " + dateFormat.format(times.dhuhr));
        System.out.println("  Asr:     " + dateFormat.format(times.asr));
        System.out.println("  Maghrib: " + dateFormat.format(times.maghrib));
        System.out.println("  Isha:    " + dateFormat.format(times.isha));
    }

    @Test
    public void testAngleConfigurationAffectsFajrAndIsha() {
        Calendar date = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"));
        date.set(2026, Calendar.DECEMBER, 29, 0, 0, 0);
        date.set(Calendar.MILLISECOND, 0);
        
        PrayerCalculator config20 = new PrayerCalculator(20.0, 18.0);
        PrayerCalculator config18 = new PrayerCalculator(18.0, 18.0);
        
        PrayerCalculator.PrayerTimes times20 = config20.calculate(-6.2088, 106.8456, date);
        PrayerCalculator.PrayerTimes times18 = config18.calculate(-6.2088, 106.8456, date);
        
        // Larger Fajr angle = earlier Fajr time
        assertTrue("20° Fajr earlier than 18°", times20.fajr < times18.fajr);
        
        // Sunrise/Dhuhr/Asr/Maghrib unaffected by twilight angles
        assertEquals("Sunrise unchanged", times20.sunrise, times18.sunrise);
        assertEquals("Dhuhr unchanged", times20.dhuhr, times18.dhuhr);
        assertEquals("Maghrib unchanged", times20.maghrib, times18.maghrib);
    }

    @Test
    public void testMinuteOffsetsAdjustPrayerTimes() {
        Calendar date = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"));
        date.set(2026, Calendar.DECEMBER, 29, 0, 0, 0);
        date.set(Calendar.MILLISECOND, 0);
        
        PrayerCalculator baseConfig = new PrayerCalculator(20.0, 18.0);
        PrayerCalculator offsetConfig = new PrayerCalculator(20.0, 18.0, 1, 0, 5, 0, -2, 0, 0, 0);
        
        PrayerCalculator.PrayerTimes baseTimes = baseConfig.calculate(-6.2088, 106.8456, date);
        PrayerCalculator.PrayerTimes offsetTimes = offsetConfig.calculate(-6.2088, 106.8456, date);
        
        long fajrDiff = (offsetTimes.fajr - baseTimes.fajr) / 60_000;
        long dhuhrDiff = (offsetTimes.dhuhr - baseTimes.dhuhr) / 60_000;
        
        assertEquals("Fajr +5 minutes", 5L, fajrDiff);
        assertEquals("Dhuhr -2 minutes", -2L, dhuhrDiff);
    }

    @Test
    public void testDateRolloverPastMidnight() {
        PrayerCalculator calculator = new PrayerCalculator(20.0, 18.0);
        
        Calendar date1 = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"));
        date1.set(2026, Calendar.DECEMBER, 29, 0, 0, 0);
        date1.set(Calendar.MILLISECOND, 0);
        
        Calendar date2 = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"));
        date2.set(2026, Calendar.DECEMBER, 30, 0, 0, 0);
        date2.set(Calendar.MILLISECOND, 0);
        
        PrayerCalculator.PrayerTimes times1 = calculator.calculate(-6.2088, 106.8456, date1);
        PrayerCalculator.PrayerTimes times2 = calculator.calculate(-6.2088, 106.8456, date2);
        
        // Times should be different across days
        assertNotEquals("Different Fajr times", times1.fajr, times2.fajr);
        
        // Times should still be in order
        assertTrue("Day 2 Fajr ordered", times2.fajr < times2.sunrise);
    }

    @Test
    public void testSihatKemenagPreset() {
        PrayerCalculator calculator = new PrayerCalculator(18.0, 18.0); // Sihat Kemenag
        
        Calendar date = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"));
        date.set(2026, Calendar.DECEMBER, 29, 0, 0, 0);
        date.set(Calendar.MILLISECOND, 0);
        
        PrayerCalculator.PrayerTimes times = calculator.calculate(-6.2088, 106.8456, date);
        
        System.out.println("\nJakarta 2026-12-29 prayer times (Sihat Kemenag 18°/18°):");
        System.out.println("  Fajr:    " + dateFormat.format(times.fajr));
        System.out.println("  Sunrise: " + dateFormat.format(times.sunrise));
        System.out.println("  Dhuhr:   " + dateFormat.format(times.dhuhr));
        System.out.println("  Asr:     " + dateFormat.format(times.asr));
        System.out.println("  Maghrib: " + dateFormat.format(times.maghrib));
        System.out.println("  Isha:    " + dateFormat.format(times.isha));
        
        assertTrue("Valid prayer order", times.fajr < times.sunrise &&
                times.sunrise < times.dhuhr &&
                times.dhuhr < times.asr &&
                times.asr < times.maghrib &&
                times.maghrib < times.isha);
    }

    @Test
    public void testAsrHanafiIsLaterThanShafi() {
        Calendar date = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"));
        date.set(2026, Calendar.DECEMBER, 29, 0, 0, 0);
        date.set(Calendar.MILLISECOND, 0);

        PrayerCalculator shafi = new PrayerCalculator(20.0, 18.0, 1, 0, 0, 0, 0, 0, 0, 0);
        PrayerCalculator hanafi = new PrayerCalculator(20.0, 18.0, 2, 0, 0, 0, 0, 0, 0, 0);
        long asrShafi = shafi.calculate(-6.2088, 106.8456, date).asr;
        long asrHanafi = hanafi.calculate(-6.2088, 106.8456, date).asr;

        assertTrue("Hanafi Asr is later than Shafi Asr", asrHanafi > asrShafi);
        // The gap is roughly an hour at this latitude, not minutes or hours off.
        long gapMinutes = (asrHanafi - asrShafi) / 60_000L;
        assertTrue("Hanafi-Shafi gap is 30-90 minutes, was " + gapMinutes,
                gapMinutes >= 30 && gapMinutes <= 90);
    }
}
