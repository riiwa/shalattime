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
    /** Sun angle below the horizon for Maghrib when angle-based (0.833 = sunset). */
    private final double maghribAngle;
    /** Isha as minutes after Maghrib when > 0 (Makkah-style); 0 = angle-based. */
    private final int ishaMinutes;
    /** High-latitude adjustment: 0 none, 1 middle of night, 2 one seventh, 3 angle-based. */
    private final int highLat;

    public PrayerCalculator(double fajrAngle, double ishaAngle) {
        this(fajrAngle, ishaAngle, 1, 0, 0, 0, 0, 0, 0, 0);
    }

    public PrayerCalculator(double fajrAngle, double ishaAngle, int asrFactor, int maghribMinutes,
                           int fajrOffset, int sunriseOffset, int dhuhrOffset, int asrOffset,
                           int maghribOffset, int ishaOffset) {
        this(fajrAngle, ishaAngle, asrFactor, maghribMinutes,
             fajrOffset, sunriseOffset, dhuhrOffset, asrOffset,
             maghribOffset, ishaOffset, 0.833, 0, 0);
    }

    /**
     * Full constructor (0.0.7, advanced calculation): [maghribAngle] is
     * the sun angle for Maghrib (used when Maghrib is angle-based;
     * 0.833 reproduces sunset), [ishaMinutes] makes Isha Maghrib +
     * minutes when > 0, [highLat] selects the high-latitude adjustment
     * (PrayTimes' night-portion clamp — inert near the equator, where
     * the sun always reaches every angle).
     */
    public PrayerCalculator(double fajrAngle, double ishaAngle, int asrFactor, int maghribMinutes,
                           int fajrOffset, int sunriseOffset, int dhuhrOffset, int asrOffset,
                           int maghribOffset, int ishaOffset,
                           double maghribAngle, int ishaMinutes, int highLat) {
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
        this.maghribAngle = maghribAngle;
        this.ishaMinutes = ishaMinutes;
        this.highLat = highLat;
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

        // Sunrise and sunset (Maghrib's base is the sunset angle, or the
        // angle-based Maghrib angle when the advanced setting says so).
        double sunriseTime = timeForAngle(-0.833, jd, latitude, longitude, transit, true);
        double sunsetTime = timeForAngle(-maghribAngle, jd, latitude, longitude, transit, false);

        // Fajr and Isha (twilight angles); Isha may instead be Maghrib
        // + minutes (Makkah-style time-based Isha).
        double fajrTime = timeForAngle(-fajrAngle, jd, latitude, longitude, transit, true);
        double maghribTime = sunsetTime + maghribMinutes / 1440.0;
        double ishaTime = ishaMinutes > 0
            ? maghribTime + ishaMinutes / 1440.0
            : timeForAngle(-ishaAngle, jd, latitude, longitude, transit, false);

        // Asr (shadow factor)
        double asrTime = calculateAsrTime(jd, latitude, longitude, transit);

        // High-latitude adjustment (PrayTimes' night-portion clamp):
        // when a time falls further from sunrise/sunset than the allowed
        // portion of the night, pull it back to the portion boundary.
        // Night = sunset today to sunrise tomorrow (≈ sunrise + 24h).
        if (highLat != 0) {
            double night = (sunriseTime + 1.0) - sunsetTime; // in days
            fajrTime = adjustHL(fajrTime, sunriseTime, nightPortion(fajrAngle, night), true);
            ishaTime = adjustHL(ishaTime, sunsetTime, nightPortion(ishaAngle, night), false);
            maghribTime = adjustHL(maghribTime, sunsetTime, nightPortion(maghribAngle, night), false);
        }

        long dhuhr = julianToMillis(transit, tz) + dhuhrOffset * 60_000L;
        long sunrise = julianToMillis(sunriseTime, tz) + sunriseOffset * 60_000L;
        long maghrib = julianToMillis(maghribTime, tz) + maghribOffset * 60_000L;
        long fajr = julianToMillis(fajrTime, tz) + fajrOffset * 60_000L;
        long isha = julianToMillis(ishaTime, tz) + ishaOffset * 60_000L;
        long asr = julianToMillis(asrTime, tz) + asrOffset * 60_000L;

        return new PrayerTimes(fajr, sunrise, dhuhr, asr, maghrib, isha);
    }

    /** Allowed night portion for one angle (PrayTimes' nightPortion). */
    private double nightPortion(double angle, double night) {
        double portion = 0.5; // middle of the night
        if (highLat == 2) portion = 1.0 / 7.0; // one seventh
        if (highLat == 3) portion = angle / 60.0; // angle-based
        return portion * night;
    }

    /**
     * Pull [time] back to the portion boundary when it lies further
     * than [portion] before [base] (beforeSunrise, e.g. Fajr) or after
     * [base] (e.g. Isha/Maghrib). Times are Julian days.
     */
    private double adjustHL(double time, double base, double portion, boolean beforeBase) {
        double diff = beforeBase ? base - time : time - base;
        if (Double.isNaN(time) || diff > portion) {
            return beforeBase ? base - portion : base + portion;
        }
        return time;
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

    private double calculateAsrTime(double jd, double latitude, double longitude, double transit) {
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
            return transit;
        }

        double H = Math.toDegrees(Math.acos(cosH));
        return transit + H / 360.0;
    }

    private long julianToMillis(double jd, TimeZone tz) {
        double unix = (jd - 2440587.5) * 86400.0;
        long millis = (long)(unix * 1000);
        // getOffset expects local time, adjust for UTC
        return millis;
    }
}
