package riiwa.shalattime.app.engine

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.*

/**
 * Clean-room implementation of angle-based prayer times calculation.
 * Based on standard astronomical formulas for solar position.
 * No Android framework dependencies — pure math, unit-testable.
 */
class PrayerTimes(
    private val config: CalculationConfig = CalculationConfig()
) {
    data class CalculationConfig(
        val fajrAngle: Double = 20.0,  // Kemenag Indonesia default: Fajr 20°
        val ishaAngle: Double = 18.0,  // Kemenag Indonesia default: Isha 18°
        val asrFactor: Int = 1,        // 1 = standard (Shafi), 2 = Hanafi
        val maghribMinutes: Int = 0,   // minutes after sunset
        
        // Minute offsets for tuning (can be negative)
        val fajrOffset: Int = 0,
        val sunriseOffset: Int = 0,
        val dhuhrOffset: Int = 0,
        val asrOffset: Int = 0,
        val maghribOffset: Int = 0,
        val ishaOffset: Int = 0
    )

    data class Times(
        val fajr: Long,
        val sunrise: Long,
        val dhuhr: Long,
        val asr: Long,
        val maghrib: Long,
        val isha: Long
    )

    companion object {
        // Named presets matching the original app
        val KEMENAG_INDONESIA = CalculationConfig(
            fajrAngle = 20.0,
            ishaAngle = 18.0
        )

        val SIHAT_KEMENAG = CalculationConfig(
            fajrAngle = 18.0,
            ishaAngle = 18.0
        )

        val MUIS_SINGAPORE = CalculationConfig(
            fajrAngle = 20.0,
            ishaAngle = 18.0
        )
    }

    /**
     * Calculate prayer times for a given location and date.
     * 
     * @param latitude Latitude in decimal degrees (-90 to 90)
     * @param longitude Longitude in decimal degrees (-180 to 180)
     * @param date Calendar date with timezone
     * @return Prayer times in epoch milliseconds
     */
    fun calculate(latitude: Double, longitude: Double, date: Calendar): Times {
        val tz = date.timeZone
        val jd = julianDay(date)
        
        // Solar noon (Dhuhr)
        val transit = solarTransit(jd, longitude)
        val dhuhr = julianToMillis(transit, tz) + config.dhuhrOffset * 60_000L
        
        // Sunrise and sunset
        val sunriseTime = timeForAngle(-0.833, jd, latitude, longitude, transit, true)
        val sunrise = julianToMillis(sunriseTime, tz) + config.sunriseOffset * 60_000L
        
        val sunsetTime = timeForAngle(-0.833, jd, latitude, longitude, transit, false)
        val maghrib = julianToMillis(sunsetTime, tz) + 
            (config.maghribMinutes + config.maghribOffset) * 60_000L
        
        // Fajr and Isha (twilight angles)
        val fajrTime = timeForAngle(-config.fajrAngle, jd, latitude, longitude, transit, true)
        val fajr = julianToMillis(fajrTime, tz) + config.fajrOffset * 60_000L
        
        val ishaTime = timeForAngle(-config.ishaAngle, jd, latitude, longitude, transit, false)
        val isha = julianToMillis(ishaTime, tz) + config.ishaOffset * 60_000L
        
        // Asr (shadow factor)
        val asr = calculateAsr(jd, latitude, longitude, transit, tz) +
            config.asrOffset * 60_000L
        
        return Times(fajr, sunrise, dhuhr, asr, maghrib, isha)
    }

    private fun julianDay(date: Calendar): Double {
        val year = date.get(Calendar.YEAR)
        val month = date.get(Calendar.MONTH) + 1
        val day = date.get(Calendar.DAY_OF_MONTH)
        
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        
        return day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045.0
    }

    private fun solarTransit(jd: Double, longitude: Double): Double {
        val n = jd - 2451545.0 + 0.0008
        val jStar = n - longitude / 360.0
        
        val M = (357.5291 + 0.98560028 * jStar) % 360
        val C = 1.9148 * sin(M * PI / 180) +
                0.0200 * sin(2 * M * PI / 180) +
                0.0003 * sin(3 * M * PI / 180)
        
        val lambda = (M + C + 180 + 102.9372) % 360
        val jTransit = 2451545.0 + jStar + 0.0053 * sin(M * PI / 180) -
                       0.0069 * sin(2 * lambda * PI / 180)
        
        return jTransit
    }

    private fun timeForAngle(
        angle: Double,
        jd: Double,
        latitude: Double,
        longitude: Double,
        transit: Double,
        isSunrise: Boolean
    ): Double {
        val M = (357.5291 + 0.98560028 * (transit - 2451545.0)) % 360
        val C = 1.9148 * sin(M * PI / 180) +
                0.0200 * sin(2 * M * PI / 180) +
                0.0003 * sin(3 * M * PI / 180)
        
        val lambda = (M + C + 180 + 102.9372) % 360
        val delta = asin(sin(lambda * PI / 180) * sin(23.44 * PI / 180)) * 180 / PI
        
        val cosH = (sin(angle * PI / 180) - sin(latitude * PI / 180) * sin(delta * PI / 180)) /
                   (cos(latitude * PI / 180) * cos(delta * PI / 180))
        
        if (cosH > 1.0 || cosH < -1.0) {
            // Sun never reaches this angle (polar regions)
            return transit
        }
        
        val H = acos(cosH) * 180 / PI
        val offset = H / 360.0
        
        return if (isSunrise) transit - offset else transit + offset
    }

    private fun calculateAsr(
        jd: Double,
        latitude: Double,
        longitude: Double,
        transit: Double,
        tz: TimeZone
    ): Long {
        val M = (357.5291 + 0.98560028 * (transit - 2451545.0)) % 360
        val C = 1.9148 * sin(M * PI / 180) +
                0.0200 * sin(2 * M * PI / 180) +
                0.0003 * sin(3 * M * PI / 180)
        
        val lambda = (M + C + 180 + 102.9372) % 360
        val delta = asin(sin(lambda * PI / 180) * sin(23.44 * PI / 180)) * 180 / PI
        
        // Shadow length = factor + tan(|lat - dec|); the Asr altitude is
        // arccot of that (atan of its reciprocal), a positive angle.
        // (0.0.2 fix: the old code subtracted 90° here, which put the sun
        // below the horizon and pushed Asr after Maghrib.)
        val cotan = 1.0 / (config.asrFactor + tan(abs(latitude - delta) * PI / 180))
        val asrAngle = atan(cotan) * 180 / PI
        
        val cosH = (sin(asrAngle * PI / 180) - sin(latitude * PI / 180) * sin(delta * PI / 180)) /
                   (cos(latitude * PI / 180) * cos(delta * PI / 180))
        
        if (cosH > 1.0 || cosH < -1.0) {
            return julianToMillis(transit, tz)
        }
        
        val H = acos(cosH) * 180 / PI
        val asrTime = transit + H / 360.0
        
        return julianToMillis(asrTime, tz)
    }

    private fun julianToMillis(jd: Double, tz: TimeZone): Long {
        val unix = (jd - 2440587.5) * 86400.0
        // Same as PrayerCalculator.java: the JD is already an absolute
        // instant; do NOT subtract the timezone offset (0.0.2 fix — the
        // old subtraction shifted every time 7 h early for Jakarta).
        return (unix * 1000).toLong()
    }
}
