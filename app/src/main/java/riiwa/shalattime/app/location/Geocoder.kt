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
 *
 * Label format (0.0.4): "<district>, <city>, <postcode> <CC>" — names
 * only, no "Kecamatan"/"Kabupaten" words, both names shown even when
 * identical ("Grobogan, Grobogan, 58152 ID"), postcode omitted cleanly
 * when the geocode has none ("Grobogan, Grobogan, ID"). The district
 * is the most specific named place (village/suburb/town); the city
 * part is the kabupaten/kota (Nominatim county, else city_district /
 * city — Jakarta's kota administrasi comes through city_district, so
 * "Pasar Manggis, Jakarta Selatan, 12850 ID"). The country code is
 * always present: from the geocode, else "ID" for Indonesian
 * coordinates. The original APK built its label the same way at the
 * top level — a stored place name + ", " + country code — but with a
 * single name; the two-level form here follows the user's reference
 * screenshot. Widget and main screen share the one string
 * (ResolvedLocation.label).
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
            // District first (village/suburb/town), then the
            // kabupaten/kota: county first so a regency town's own
            // `city` (the town itself, e.g. Purwodadi) never shadows
            // the kabupaten (Grobogan); Jakarta's kota comes through
            // city_district.
            val district = firstNonBlank(
                address, "village", "suburb", "town", "hamlet", "neighbourhood"
            )
            val city = firstNonBlank(
                address, "county", "city_district", "city", "state"
            )
            val postcode = address.optString("postcode", "").ifBlank { null }
            val lat = root.optString("lat", "").toDoubleOrNull()
            val lon = root.optString("lon", "").toDoubleOrNull()
            val label = formatLabel(district, city, postcode, countryCode, lat, lon)
                ?: address.optString("country", "").ifBlank { null } ?: return null
            // The resolved code (with the ID fallback) is what gets
            // cached, so method detection still works when the
            // geocode omits country_code.
            Place(label, resolveCountryCode(countryCode, lat, lon)?.lowercase())
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Pure label formatter (unit-tested with canned Nominatim
     * responses): "<district>, <city>, <postcode> <CC>".
     *
     * - Names only: a leading "Kecamatan"/"Kabupaten"/"Kota " is
     *   stripped for Indonesian results (Android's Geocoder returns
     *   e.g. "Kabupaten Grobogan" / "Kota Bandung" as subAdminArea /
     *   city).
     * - No dedupe: identical district and city names are both shown.
     * - Parts that carry no name are dropped: blank, digits-only
     *   ("03"), or an RW/RT block ("RW 01") — never a label.
     * - Postcode omitted cleanly when unknown (no dangling comma).
     * - Country code always present when known: from the geocode,
     *   else "ID" for Indonesian coordinates; without either, the
     *   label is just the names. Null when there is no usable part.
     */
    fun formatLabel(
        district: String?,
        city: String?,
        postcode: String?,
        countryCode: String?,
        lat: Double?,
        lon: Double?
    ): String? {
        val cc = resolveCountryCode(countryCode, lat, lon)
        val stripPrefix = cc == "ID"
        val parts = listOfNotNull(
            cleanPart(district, stripPrefix),
            cleanPart(city, stripPrefix)
        )
        if (parts.isEmpty()) return null
        val head = parts.joinToString(", ")
        val pc = postcode?.trim()?.ifBlank { null }
        return when {
            pc != null && cc != null -> "$head, $pc $cc"
            pc != null -> "$head, $pc"
            cc != null -> "$head, $cc"
            else -> head
        }
    }

    /** Country code, uppercased; "ID" when the geocode has none but
     * the coordinates are Indonesian; null otherwise. */
    fun resolveCountryCode(countryCode: String?, lat: Double?, lon: Double?): String? =
        countryCode?.trim()?.uppercase()?.ifBlank { null }
            ?: if (lat != null && lon != null &&
                lat in -11.0..6.0 && lon in 94.0..141.0
            ) "ID" else null

    private fun cleanPart(part: String?, stripIdPrefix: Boolean): String? {
        val t = part?.trim() ?: return null
        if (t.isEmpty()) return null
        // No name in it: digits-only ("03") or an RW/RT block ("RW 01").
        if (t.all { it.isDigit() || it.isWhitespace() || it == '-' }) return null
        if (Regex("^(RW|RT)\\s*\\d+", RegexOption.IGNORE_CASE).containsMatchIn(t)) return null
        if (!t.any { it.isLetter() }) return null
        if (!stripIdPrefix) return t
        val lower = t.lowercase()
        for (p in listOf("kabupaten ", "kecamatan ", "kota ")) {
            if (lower.startsWith(p)) return t.substring(p.length).trim()
        }
        return t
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
            // subAdminArea is the kabupaten/kota (e.g. "Kabupaten
            // Grobogan", "Jakarta Selatan"); adminArea the province.
            val city = firstNonBlank(a.subAdminArea, a.adminArea)
            val cc = a.countryCode?.lowercase()
            val label = formatLabel(district, city, a.postalCode, cc, lat, lon)
                ?: a.countryName ?: return null
            Place(label, resolveCountryCode(cc, lat, lon)?.lowercase())
        } catch (e: Exception) {
            null
        }
    }

    private fun firstNonBlank(vararg values: String?): String? {
        for (v in values) if (!v.isNullOrBlank()) return v
        return null
    }
}
