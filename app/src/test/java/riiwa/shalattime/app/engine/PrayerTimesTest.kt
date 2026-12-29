package riiwa.shalattime.app.engine

import org.junit.Assert.*
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.TimeZone

class PrayerTimesTest {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss").apply {
        timeZone = TimeZone.getTimeZone("Asia/Jakarta")
    }

    @Test
    fun `calculate prayer times for Jakarta on 2026-12-29`() {
        val calculator = PrayerTimes(PrayerTimes.KEMENAG_INDONESIA)
        val date = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            set(2026, Calendar.DECEMBER, 29, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        
        val times = calculator.calculate(-6.2088, 106.8456, date)
        
        // Sanity checks: order must be Fajr < Sunrise < Dhuhr < Asr < Maghrib < Isha
        assertTrue("Fajr before Sunrise", times.fajr < times.sunrise)
        assertTrue("Sunrise before Dhuhr", times.sunrise < times.dhuhr)
        assertTrue("Dhuhr before Asr", times.dhuhr < times.asr)
        assertTrue("Asr before Maghrib", times.asr < times.maghrib)
        assertTrue("Maghrib before Isha", times.maghrib < times.isha)
        
        // Dhuhr should be near local noon (12:00 ± 30 min)
        val dhuhrDate = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            timeInMillis = times.dhuhr
        }
        val dhuhrHour = dhuhrDate.get(Calendar.HOUR_OF_DAY)
        val dhuhrMinute = dhuhrDate.get(Calendar.MINUTE)
        assertTrue("Dhuhr near noon", dhuhrHour == 12 || (dhuhrHour == 11 && dhuhrMinute > 30))
        
        // Print actual times for verification
        println("Jakarta 2026-12-29 prayer times (Kemenag Indonesia 20°/18°):")
        println("  Fajr:    ${dateFormat.format(times.fajr)}")
        println("  Sunrise: ${dateFormat.format(times.sunrise)}")
        println("  Dhuhr:   ${dateFormat.format(times.dhuhr)}")
        println("  Asr:     ${dateFormat.format(times.asr)}")
        println("  Maghrib: ${dateFormat.format(times.maghrib)}")
        println("  Isha:    ${dateFormat.format(times.isha)}")
    }

    @Test
    fun `angle configuration affects Fajr and Isha`() {
        val date = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            set(2026, Calendar.DECEMBER, 29, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        
        val config20 = PrayerTimes(PrayerTimes.CalculationConfig(fajrAngle = 20.0, ishaAngle = 18.0))
        val config18 = PrayerTimes(PrayerTimes.CalculationConfig(fajrAngle = 18.0, ishaAngle = 18.0))
        
        val times20 = config20.calculate(-6.2088, 106.8456, date)
        val times18 = config18.calculate(-6.2088, 106.8456, date)
        
        // Larger Fajr angle = earlier Fajr time
        assertTrue("20° Fajr earlier than 18°", times20.fajr < times18.fajr)
        
        // Sunrise/Dhuhr/Asr/Maghrib unaffected by twilight angles
        assertEquals("Sunrise unchanged", times20.sunrise, times18.sunrise)
        assertEquals("Dhuhr unchanged", times20.dhuhr, times18.dhuhr)
        assertEquals("Maghrib unchanged", times20.maghrib, times18.maghrib)
    }

    @Test
    fun `minute offsets adjust prayer times`() {
        val date = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            set(2026, Calendar.DECEMBER, 29, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        
        val baseConfig = PrayerTimes(PrayerTimes.KEMENAG_INDONESIA)
        val offsetConfig = PrayerTimes(
            PrayerTimes.CalculationConfig(
                fajrAngle = 20.0,
                ishaAngle = 18.0,
                fajrOffset = 5,
                dhuhrOffset = -2
            )
        )
        
        val baseTimes = baseConfig.calculate(-6.2088, 106.8456, date)
        val offsetTimes = offsetConfig.calculate(-6.2088, 106.8456, date)
        
        val fajrDiff = (offsetTimes.fajr - baseTimes.fajr) / 60_000
        val dhuhrDiff = (offsetTimes.dhuhr - baseTimes.dhuhr) / 60_000
        
        assertEquals("Fajr +5 minutes", 5L, fajrDiff)
        assertEquals("Dhuhr -2 minutes", -2L, dhuhrDiff)
    }

    @Test
    fun `date rollover past midnight`() {
        val calculator = PrayerTimes(PrayerTimes.KEMENAG_INDONESIA)
        
        val date1 = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            set(2026, Calendar.DECEMBER, 29, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        
        val date2 = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            set(2026, Calendar.DECEMBER, 30, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        
        val times1 = calculator.calculate(-6.2088, 106.8456, date1)
        val times2 = calculator.calculate(-6.2088, 106.8456, date2)
        
        // Times should be different across days (small variation expected)
        assertNotEquals("Different Fajr times", times1.fajr, times2.fajr)
        
        // Times should still be in order
        assertTrue("Day 2 Fajr ordered", times2.fajr < times2.sunrise)
    }

    @Test
    fun `Sihat Kemenag preset 18-18`() {
        val calculator = PrayerTimes(PrayerTimes.SIHAT_KEMENAG)
        val date = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            set(2026, Calendar.DECEMBER, 29, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        
        val times = calculator.calculate(-6.2088, 106.8456, date)
        
        println("\nJakarta 2026-12-29 prayer times (Sihat Kemenag 18°/18°):")
        println("  Fajr:    ${dateFormat.format(times.fajr)}")
        println("  Sunrise: ${dateFormat.format(times.sunrise)}")
        println("  Dhuhr:   ${dateFormat.format(times.dhuhr)}")
        println("  Asr:     ${dateFormat.format(times.asr)}")
        println("  Maghrib: ${dateFormat.format(times.maghrib)}")
        println("  Isha:    ${dateFormat.format(times.isha)}")
        
        assertTrue("Valid prayer order", times.fajr < times.sunrise &&
                times.sunrise < times.dhuhr &&
                times.dhuhr < times.asr &&
                times.asr < times.maghrib &&
                times.maghrib < times.isha)
    }
}
