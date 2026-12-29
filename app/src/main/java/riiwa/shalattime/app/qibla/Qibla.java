package riiwa.shalattime.app.qibla;

/**
 * Qibla bearing calculation using great-circle initial bearing formula.
 * No external dependencies — pure spherical geodesy math.
 */
public class Qibla {
    private static final double KAABA_LAT = 21.4225;
    private static final double KAABA_LNG = 39.8262;

    /**
     * Calculate initial bearing from user location to Kaaba.
     * Uses spherical geodesy great-circle bearing formula.
     * 
     * @param fromLat User latitude in decimal degrees
     * @param fromLng User longitude in decimal degrees
     * @return Bearing in degrees (0-360, clockwise from North)
     */
    public static double calculate(double fromLat, double fromLng) {
        // Handle edge case: already at Kaaba
        if (Math.abs(fromLat - KAABA_LAT) < 0.0001 && Math.abs(fromLng - KAABA_LNG) < 0.0001) {
            return 0.0;
        }

        double lat1 = Math.toRadians(fromLat);
        double lat2 = Math.toRadians(KAABA_LAT);
        double dLng = Math.toRadians(KAABA_LNG - fromLng);

        double y = Math.sin(dLng) * Math.cos(lat2);
        double x = Math.cos(lat1) * Math.sin(lat2) - Math.sin(lat1) * Math.cos(lat2) * Math.cos(dLng);
        
        double bearing = Math.toDegrees(Math.atan2(y, x));
        
        // Normalize to 0-360
        return (bearing + 360) % 360;
    }

    /** Alias for calculate() — the bearing from the user to the Kaaba. */
    public static double bearing(double fromLat, double fromLng) {
        return calculate(fromLat, fromLng);
    }

    /**
     * Great-circle distance from user location to the Kaaba (haversine).
     *
     * @param fromLat User latitude in decimal degrees
     * @param fromLng User longitude in decimal degrees
     * @return Distance in kilometres
     */
    public static double distance(double fromLat, double fromLng) {
        final double R = 6371.0; // Earth radius in km
        double lat1 = Math.toRadians(fromLat);
        double lat2 = Math.toRadians(KAABA_LAT);
        double dLat = Math.toRadians(KAABA_LAT - fromLat);
        double dLng = Math.toRadians(KAABA_LNG - fromLng);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(lat1) * Math.cos(lat2)
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }
}
