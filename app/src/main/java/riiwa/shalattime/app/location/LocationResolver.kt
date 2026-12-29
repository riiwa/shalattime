package riiwa.shalattime.app.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import riiwa.shalattime.app.data.Prefs
import java.util.TimeZone

/**
 * Resolves where prayer times are computed for.
 *
 * Priority (auto location ON, permission granted): newest last-known GPS /
 * network fix under 30 min old (newest across providers, as in
 * metinkale38/prayer-times-android) -> stored last location (cold start)
 * -> manual city. Auto OFF or no permission: manual city.
 *
 * GPS mode uses the device timezone; city mode uses the city's timezone.
 */
data class ResolvedLocation(
    val label: String,
    val lat: Double,
    val lon: Double,
    val tzId: String,
    val fromGps: Boolean,
    /** Why we fell back to the manual city, if we did. */
    val fallbackReason: String? = null // "gps_unavailable" | "permission_denied" | null
)

object LocationResolver {

    // Last-known first if under 15 min old (al-azan-compose's discipline).
    private const val MAX_FIX_AGE_MS = 15 * 60 * 1000L

    /** Aladhan method id per country (pattern: prayer-time-plus country map). */
    fun countryToAladhanMethod(code: String?): Int = when (code?.lowercase()) {
        "id" -> 20 // Kemenag
        "my" -> 17 // JAKIM
        "sg" -> 11 // MUIS
        else -> 0 // no confident mapping: keep the current method
    }

    fun resolveSync(context: Context, prefs: Prefs): ResolvedLocation {
        val hasPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (prefs.autoLocation && hasPermission) {
            val fix = newestFix(context)
            if (fix != null && System.currentTimeMillis() - fix.second < MAX_FIX_AGE_MS) {
                prefs.lastLat = fix.first.first
                prefs.lastLon = fix.first.second
                return ResolvedLocation(
                    label = cachedLabel(prefs, fix.first.first, fix.first.second),
                    lat = fix.first.first, lon = fix.first.second,
                    tzId = TimeZone.getDefault().id, fromGps = true
                )
            }
        }
        if (prefs.autoLocation && prefs.lastLat != 0.0 && prefs.lastLon != 0.0) {
            return ResolvedLocation(
                label = cachedLabel(prefs, prefs.lastLat, prefs.lastLon),
                lat = prefs.lastLat, lon = prefs.lastLon,
                tzId = TimeZone.getDefault().id, fromGps = true
            )
        }
        // Manual city fallback — surface WHY, don't silently keep stale data.
        // The label is the cached reverse-geocode of the city centre
        // when one exists, else the city's bundled fallback label
        // (0.0.4: always kecamatan + kota + postcode + CC, never a bare
        // city name). MainActivity's reverseAndCache refreshes the
        // cached label when online.
        val cityName = prefs.selectedCity ?: Cities.JAKARTA.name
        val city = Cities.ALL.find { it.name == cityName } ?: Cities.JAKARTA
        val reason = when {
            !prefs.autoLocation -> null // manual city is the user's choice
            !hasPermission -> "permission_denied"
            else -> "gps_unavailable"
        }
        val label = cachedLabelOrNull(prefs, city.latitude, city.longitude)
            ?: city.fallbackLabel
        return ResolvedLocation(label, city.latitude, city.longitude, city.timeZoneId, false, reason)
    }

    /** Cached reverse-geocode label for coords, or null when uncached. */
    private fun cachedLabelOrNull(prefs: Prefs, lat: Double, lon: Double): String? {
        val key = Geocoder.cacheKey(lat, lon)
        return if (prefs.lastGeocodeKey == key && !prefs.lastPlaceLabel.isNullOrBlank()) {
            prefs.lastPlaceLabel
        } else {
            null
        }
    }

    private fun cachedLabel(prefs: Prefs, lat: Double, lon: Double): String {
        val key = Geocoder.cacheKey(lat, lon)
        return if (prefs.lastGeocodeKey == key && !prefs.lastPlaceLabel.isNullOrBlank()) {
            prefs.lastPlaceLabel!!
        } else {
            "Current location"
        }
    }

    /** Newest last-known fix across all enabled providers, or null. */
    private fun newestFix(context: Context): Pair<Pair<Double, Double>, Long>? {
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            lm.getProviders(true).mapNotNull { provider ->
                try {
                    lm.getLastKnownLocation(provider)
                } catch (e: SecurityException) {
                    null
                }
            }.maxByOrNull { it.time }?.let { (it.latitude to it.longitude) to it.time }
        } catch (e: Exception) {
            null
        }
    }
}
