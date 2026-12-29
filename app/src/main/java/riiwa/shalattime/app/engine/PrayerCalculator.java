package riiwa.shalattime.app.engine;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Clean-room implementation of angle-based prayer times calculation.
 * Based on standard astronomical formulas for solar position.
 * No Android framework dependencies — pure math, unit-testable.
 */
public class PrayerCalculator {
    private final double fajrAngle;
    private final double ishaAngle;
    private final int asrFactor;
    private final int maghribMinutes;
    private final int fajrOffset;
    private final int sunriseOffset;
    private final int dhuhrOffset;
    private final int asrOffset;
    private final int maghribOffset;
    private final int ishaOffset;

    public PrayerCalculator(double fajrAngle, double ishaAngle) {
        this(fajrAngle, ishaAngle, 1, 0, 0, 0, 0, 0, 0, 0);
    }

    public PrayerCalculator(double fajrAngle, double ishaAngle, int asrFactor, int maghribMinutes,
                           int fajrOffset, int sunriseOffset, int dhuhrOffset, int asrOffset,
                           int maghribOffset, int ishaOffset) {
        this.fajrAngle = fajrAngle;
        this.ishaAngle = ishaAngle;
        this.asrFactor = asrFactor;
        this.maghribMinutes = maghribMinutes;
        this.fajrOffset = fajrOffset;
        this.sunriseOffset = sunriseOffset;
        this.dhuhrOffset = dhuhrOffset;
        this.asrOffset = asrOffset;
        this.maghribOffset = maghribOffset;
        this.ishaOffset = ishaOffset;
    }

    public static class PrayerTimes {
        public final long fajr;
        public final long sunrise;
        public final long dhuhr;
        public final long asr;
        public final long maghrib;
        public final long isha;

        public PrayerTimes(long fajr, long sunrise, long dhuhr, long asr, long maghrib, long isha) {
            this.fajr = fajr;
            this.sunrise = sunrise;
            this.dhuhr = dhuhr;
            this.asr = asr;
            this.maghrib = maghrib;
            this.isha = isha;
        }
    }

    public PrayerTimes calculate(double latitude, double longitude, Calendar date) {
        TimeZone tz = date.getTimeZone();
        double jd = julianDay(date);
        
        // Solar noon (Dhuhr)
        double transit = solarTransit(jd, longitude);
        long dhuhr = julianToMillis(transit, tz) + dhuhrOffset * 60_000L;
        
        // Sunrise and sunset
        double sunriseTime = timeForAngle(-0.833, jd, latitude, longitude, transit, true);
        long sunrise = julianToMillis(sunriseTime, tz) + sunriseOffset * 60_000L;
        
        double sunsetTime = timeForAngle(-0.833, jd, latitude, longitude, transit, false);
        long maghrib = julianToMillis(sunsetTime, tz) + (maghribMinutes + maghribOffset) * 60_000L;
        
        // Fajr and Isha (twilight angles)
        double fajrTime = timeForAngle(-fajrAngle, jd, latitude, longitude, transit, true);
        long fajr = julianToMillis(fajrTime, tz) + fajrOffset * 60_000L;
        
        double ishaTime = timeForAngle(-ishaAngle, jd, latitude, longitude, transit, false);
        long isha = julianToMillis(ishaTime, tz) + ishaOffset * 60_000L;
        
        // Asr (shadow factor)
        long asr = calculateAsr(jd, latitude, longitude, transit, tz) + asrOffset * 60_000L;
        
        return new PrayerTimes(fajr, sunrise, dhuhr, asr, maghrib, isha);
    }

    private double julianDay(Calendar date) {
        int year = date.get(Calendar.YEAR);
        int month = date.get(Calendar.MONTH) + 1;
        int day = date.get(Calendar.DAY_OF_MONTH);
        
        int a = (14 - month) / 12;
        int y = year + 4800 - a;
        int m = month + 12 * a - 3;
        
        return day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045.0;
    }

    private double solarTransit(double jd, double longitude) {
        double n = jd - 2451545.0 + 0.0008;
        double jStar = n - longitude / 360.0;
        
        double M = (357.5291 + 0.98560028 * jStar) % 360;
        double C = 1.9148 * Math.sin(Math.toRadians(M)) +
                   0.0200 * Math.sin(Math.toRadians(2 * M)) +
                   0.0003 * Math.sin(Math.toRadians(3 * M));
        
        double lambda = (M + C + 180 + 102.9372) % 360;
        double jTransit = 2451545.0 + jStar + 0.0053 * Math.sin(Math.toRadians(M)) -
                          0.0069 * Math.sin(Math.toRadians(2 * lambda));
        
        return jTransit;
    }

    private double timeForAngle(double angle, double jd, double latitude, double longitude,
                               double transit, boolean isSunrise) {
        double M = (357.5291 + 0.98560028 * (transit - 2451545.0)) % 360;
        double C = 1.9148 * Math.sin(Math.toRadians(M)) +
                   0.0200 * Math.sin(Math.toRadians(2 * M)) +
                   0.0003 * Math.sin(Math.toRadians(3 * M));
        
        double lambda = (M + C + 180 + 102.9372) % 360;
        double delta = Math.toDegrees(Math.asin(Math.sin(Math.toRadians(lambda)) * 
                                                 Math.sin(Math.toRadians(23.44))));
        
        double cosH = (Math.sin(Math.toRadians(angle)) - 
                      Math.sin(Math.toRadians(latitude)) * Math.sin(Math.toRadians(delta))) /
                      (Math.cos(Math.toRadians(latitude)) * Math.cos(Math.toRadians(delta)));
        
        if (cosH > 1.0 || cosH < -1.0) {
            return transit; // Sun never reaches this angle (polar regions)
        }
        
        double H = Math.toDegrees(Math.acos(cosH));
        double offset = H / 360.0;
        
        return isSunrise ? transit - offset : transit + offset;
    }

    private long calculateAsr(double jd, double latitude, double longitude, double transit, TimeZone tz) {
        double M = (357.5291 + 0.98560028 * (transit - 2451545.0)) % 360;
        double C = 1.9148 * Math.sin(Math.toRadians(M)) +
                   0.0200 * Math.sin(Math.toRadians(2 * M)) +
                   0.0003 * Math.sin(Math.toRadians(3 * M));
        
        double lambda = (M + C + 180 + 102.9372) % 360;
        double delta = Math.toDegrees(Math.asin(Math.sin(Math.toRadians(lambda)) * 
                                                 Math.sin(Math.toRadians(23.44))));
        
        // Asr: shadow length = factor + tan(|lat - dec|)
        // Sun altitude angle when shadow is t times object length: arctan(1/t)
        double t = asrFactor + Math.tan(Math.toRadians(Math.abs(latitude - delta)));
        double asrAlt = Math.toDegrees(Math.atan(1.0 / t));
        double asrAngle = 90 - asrAlt;  // Convert altitude to zenith angle
        
        double cosH = (Math.cos(Math.toRadians(asrAngle)) - 
                      Math.sin(Math.toRadians(latitude)) * Math.sin(Math.toRadians(delta))) /
                      (Math.cos(Math.toRadians(latitude)) * Math.cos(Math.toRadians(delta)));
        
        if (cosH > 1.0 || cosH < -1.0) {
            return julianToMillis(transit, tz);
        }
        
        double H = Math.toDegrees(Math.acos(cosH));
        double asrTime = transit + H / 360.0;
        
        return julianToMillis(asrTime, tz);
    }

    private long julianToMillis(double jd, TimeZone tz) {
        double unix = (jd - 2440587.5) * 86400.0;
        long millis = (long)(unix * 1000);
        // getOffset expects local time, adjust for UTC
        return millis;
    }
}
