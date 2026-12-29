package riiwa.shalattime.app.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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

    /** How long a fresh-fix request waits before giving up (0.0.5). */
    private const val FRESH_TIMEOUT_MS = 15_000L

    /**
     * Ask the device for ONE fresh fix (0.0.5) — GPS first, then the
     * network provider; first fix wins, 15 s timeout. The callback runs
     * on the main thread with the fix, or null + a reason
     * ("gps_disabled" | "no_fix" | "permission_denied"). The fix is
     * stored as the last location so the next resolveSync uses it.
     * Callers must already hold the fine-location permission (checked
     * here again for safety); never call from a background thread.
     */
    fun requestFreshLocation(
        context: Context, prefs: Prefs,
        callback: (Pair<Double, Double>?, String?) -> Unit
    ) {
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            callback(null, "permission_denied")
            return
        }
        val lm = try {
            context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        } catch (e: Exception) {
            callback(null, "gps_disabled")
            return
        }
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { p ->
                try { lm.isProviderEnabled(p) } catch (e: Exception) { false }
            }
        if (providers.isEmpty()) {
            callback(null, "gps_disabled")
            return
        }
        val main = Handler(Looper.getMainLooper())
        var done = false
        var timeout: Runnable? = null
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (done) return
                done = true
                finish(location.latitude to location.longitude)
            }
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
            private fun finish(fix: Pair<Double, Double>) {
                timeout?.let { main.removeCallbacks(it) }
                try { lm.removeUpdates(this) } catch (e: Exception) {}
                prefs.lastLat = fix.first
                prefs.lastLon = fix.second
                callback(fix, null)
            }
        }
        timeout = Runnable {
            if (done) return@Runnable
            done = true
            try { lm.removeUpdates(listener) } catch (e: Exception) {}
            // Last chance: a fresh-enough last-known fix beats nothing.
            val fix = newestFix(context)
            if (fix != null && System.currentTimeMillis() - fix.second < MAX_FIX_AGE_MS) {
                prefs.lastLat = fix.first.first
                prefs.lastLon = fix.first.second
                callback(fix.first, null)
            } else {
                callback(null, "no_fix")
            }
        }
        val timeoutTask = timeout as Runnable
        main.postDelayed(timeoutTask, FRESH_TIMEOUT_MS)
        try {
            for (p in providers) {
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(p, listener, Looper.getMainLooper())
            }
        } catch (e: SecurityException) {
            main.removeCallbacks(timeoutTask)
            callback(null, "permission_denied")
        } catch (e: Exception) {
            main.removeCallbacks(timeoutTask)
            callback(null, "gps_disabled")
        }
    }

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
        // cached label when online. A DB city (0.0.5) has no bundled
        // fallback label, so its label is "<city>, <CC>" via the same
        // formatter until a live geocode replaces it.
        val cityName = prefs.selectedCity ?: Cities.JAKARTA.name
        val bundled = Cities.ALL.find { it.name == cityName }
        val dbLat = prefs.selectedCityLat
        val dbLon = prefs.selectedCityLon
        val reason = when {
            !prefs.autoLocation -> null // manual city is the user's choice
            !hasPermission -> "permission_denied"
            else -> "gps_unavailable"
        }
        if (bundled != null) {
            val label = cachedLabelOrNull(prefs, bundled.latitude, bundled.longitude)
                ?: bundled.fallbackLabel
            return ResolvedLocation(label, bundled.latitude, bundled.longitude, bundled.timeZoneId, false, reason)
        }
        if (dbLat != null && dbLon != null) {
            val cc = prefs.selectedCityCountry
            val label = cachedLabelOrNull(prefs, dbLat, dbLon)
                ?: Geocoder.formatLabel(null, cityName, null, cc, dbLat, dbLon)
                ?: "$cityName, ${cc ?: ""}".trimEnd(',', ' ')
            return ResolvedLocation(
                label, dbLat, dbLon,
                prefs.selectedCityTz ?: TimeZone.getDefault().id, false, reason
            )
        }
        // Stored name with no coords (e.g. from an older build): fall
        // back to Jakarta rather than failing.
        return ResolvedLocation(
            Cities.JAKARTA.fallbackLabel, Cities.JAKARTA.latitude,
            Cities.JAKARTA.longitude, Cities.JAKARTA.timeZoneId, false, reason
        )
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
