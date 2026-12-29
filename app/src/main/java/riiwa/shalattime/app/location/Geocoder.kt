package riiwa.shalattime.app.location

import android.content.Context
import org.json.JSONObject
import riiwa.shalattime.app.data.Prefs
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Reverse-geocoding via Nominatim (OpenStreetMap, free, no key).
 * https://nominatim.openstreetmap.org/reverse?format=json&lat=..&lon=..
 *
 * Usage policy: one request per second max, identifying User-Agent.
 * Result is cached in prefs keyed by rounded coords, so a fix only ever
 * triggers one lookup. Any failure -> null; the caller keeps showing
 * coordinates / "Current location" instead of failing.
 */
object Geocoder {

    data class Place(val label: String, val countryCode: String?)

    fun cacheKey(lat: Double, lon: Double): String =
        "%.2f,%.2f".format(lat, lon)

    /**
     * Runs on the calling thread — call from a background thread.
     * Returns null on any failure.
     */
    fun reverse(lat: Double, lon: Double): Place? {
        return try {
            val url = URL(
                "https://nominatim.openstreetmap.org/reverse?format=json" +
                    "&lat=$lat&lon=$lon&zoom=10&addressdetails=1"
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty(
                    "User-Agent",
                    "ShalatTime/0.0.2 (riiwa.shalattime.app; Android prayer times app)"
                )
            }
            if (conn.responseCode != 200) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            parse(body)
        } catch (e: Exception) {
            null
        }
    }

    fun parse(body: String): Place? {
        return try {
            val root = JSONObject(body)
            val address = root.optJSONObject("address") ?: return null
            val countryCode = address.optString("country_code", "").ifBlank { null }
            // District first (village/suburb/town), then city-level, max 2 parts.
            val district = firstNonBlank(
                address, "village", "suburb", "town", "hamlet", "neighbourhood"
            )
            val city = firstNonBlank(
                address, "city_district", "city", "county", "state"
            )
            val parts = listOfNotNull(district, city).distinct()
            val label = when {
                parts.isNotEmpty() && countryCode != null ->
                    parts.joinToString(", ") + ", " + countryCode.uppercase()
                parts.isNotEmpty() -> parts.joinToString(", ")
                else -> address.optString("country", "").ifBlank { null } ?: return null
            }
            Place(label, countryCode)
        } catch (e: Exception) {
            null
        }
    }

    private fun firstNonBlank(obj: JSONObject, vararg keys: String): String? {
        for (k in keys) {
            val v = obj.optString(k, "")
            if (v.isNotBlank()) return v
        }
        return null
    }

    /** Fetch in background and store the result in prefs. */
    fun reverseAndCache(
        context: Context, prefs: Prefs, lat: Double, lon: Double,
        onDone: ((Place?) -> Unit)? = null
    ) {
        val key = cacheKey(lat, lon)
        if (prefs.lastGeocodeKey == key && !prefs.lastPlaceLabel.isNullOrBlank()) {
            onDone?.invoke(Place(prefs.lastPlaceLabel!!, prefs.lastCountryCode))
            return
        }
        Thread {
            // Platform Geocoder first (free, no network, no rate limit) —
            // jadwal-shalat-widget and salah-app both use it. Tinydroid/AOSP
            // usually has no Geocoder backend, so Nominatim is the fallback.
            val place = platformReverse(context, lat, lon) ?: reverse(lat, lon)
            if (place != null) {
                prefs.lastGeocodeKey = key
                prefs.lastPlaceLabel = place.label
                prefs.lastCountryCode = place.countryCode
                prefs.detectedMethodId =
                    LocationResolver.countryToAladhanMethod(place.countryCode)
            }
            onDone?.invoke(place)
        }.start()
    }

    private fun platformReverse(context: Context, lat: Double, lon: Double): Place? {
        return try {
            val geocoder = android.location.Geocoder(context, Locale.getDefault())
            if (!android.location.Geocoder.isPresent()) return null
            @Suppress("DEPRECATION")
            val list = geocoder.getFromLocation(lat, lon, 1) ?: return null
            if (list.isEmpty()) return null
            val a = list[0]
            val district = firstNonBlank(a.subLocality, a.locality)
            val city = firstNonBlank(a.subAdminArea, a.adminArea)
            val parts = listOfNotNull(district, city).distinct()
            val cc = a.countryCode?.lowercase()
            val label = when {
                parts.isNotEmpty() && cc != null -> parts.joinToString(", ") + ", " + cc.uppercase()
                parts.isNotEmpty() -> parts.joinToString(", ")
                else -> a.countryName ?: return null
            }
            Place(label, cc)
        } catch (e: Exception) {
            null
        }
    }

    private fun firstNonBlank(vararg values: String?): String? {
        for (v in values) if (!v.isNullOrBlank()) return v
        return null
    }
}
