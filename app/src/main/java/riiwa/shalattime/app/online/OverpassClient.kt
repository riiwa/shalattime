package riiwa.shalattime.app.online

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Nearby mosques via OpenStreetMap / Overpass API (free, no key, no
 * Google Maps). Only runs on demand — when the screen opens or the user
 * taps refresh — never in the background.
 *
 * Query: nodes/ways/relations tagged amenity=place_of_worship +
 * religion=muslim within 5 km, up to 30 results. Results are cached in
 * TrackerStore so the list still shows (marked as cached) when the
 * network fails. Endpoints (0.0.5): overpass-api.de, then the
 * overpass.kumi.systems mirror when the first fails.
 * plus its own resource/asset tree to the manual aapt2 build, so the
 * screen ships list + distance + compass direction + an "open in maps"
 * intent instead.
 */
object OverpassClient {

    data class Mosque(
        val name: String,
        val lat: Double,
        val lon: Double,
        val distanceM: Double,
        val bearingDeg: Double
    )

    private const val RADIUS_M = 5000
    private const val LIMIT = 30

    fun fetch(lat: Double, lon: Double): List<Mosque>? {
        val body = fetchRaw(lat, lon) ?: return null
        return parse(body, lat, lon)
    }

    /** Raw Overpass JSON body (also what gets cached for the offline path). */
    fun fetchRaw(lat: Double, lon: Double): String? =
        (fetchRawResult(lat, lon) as? NetworkResult.Success)?.value

    /**
     * Same fetch, with the failure reason (0.0.5). Tries the main
     * endpoint, then the kumi.systems mirror — overpass-api.de answers
     * 406 to some egress IPs (verified 2026-12-29 from this VM), so a
     * single-endpoint fetch is not reliable everywhere.
     */
    fun fetchRawResult(lat: Double, lon: Double): NetworkResult<String> {
        val query = "[out:json][timeout:25];" +
            "(nwr[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"]" +
            "(around:$RADIUS_M,$lat,$lon););out center $LIMIT;"
        var lastReason = "network_error"
        for (host in ENDPOINTS) {
            val result = fetchFrom(host, query)
            if (result is NetworkResult.Success) return result
            lastReason = (result as NetworkResult.Failure).reason
        }
        return NetworkResult.Failure(lastReason)
    }

    private fun fetchFrom(host: String, query: String): NetworkResult<String> {
        return try {
            val url = URL(
                "https://$host/api/interpreter?data=" +
                    URLEncoder.encode(query, "UTF-8")
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 25000
                setRequestProperty("User-Agent", "ShalatTime/0.0.5 (Android prayer app)")
            }
            if (conn.responseCode != 200) {
                return NetworkResult.Failure(networkReason(null, conn.responseCode))
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            NetworkResult.Success(body)
        } catch (e: Exception) {
            NetworkResult.Failure(networkReason(e))
        }
    }

    private val ENDPOINTS = listOf("overpass-api.de", "overpass.kumi.systems")

    /** Parse an Overpass JSON body (also used for the cached copy). */
    fun parse(body: String, lat: Double, lon: Double): List<Mosque>? {
        return try {
            val root = JSONObject(body)
            val elements = root.optJSONArray("elements") ?: return emptyList()
            val out = mutableListOf<Mosque>()
            for (i in 0 until elements.length()) {
                val el = elements.getJSONObject(i)
                val mLat: Double
                val mLon: Double
                when (el.optString("type")) {
                    "node" -> {
                        mLat = el.optDouble("lat", Double.NaN)
                        mLon = el.optDouble("lon", Double.NaN)
                    }
                    else -> {
                        val c = el.optJSONObject("center") ?: continue
                        mLat = c.optDouble("lat", Double.NaN)
                        mLon = c.optDouble("lon", Double.NaN)
                    }
                }
                if (mLat.isNaN() || mLon.isNaN()) continue
                val tags = el.optJSONObject("tags")
                val name = tags?.optString("name")?.takeIf { it.isNotBlank() }
                    ?: tags?.optString("name:id")?.takeIf { it.isNotBlank() }
                    ?: ""
                out.add(
                    Mosque(
                        name = name,
                        lat = mLat, lon = mLon,
                        distanceM = haversineM(lat, lon, mLat, mLon),
                        bearingDeg = bearing(lat, lon, mLat, mLon)
                    )
                )
            }
            out.sortedBy { it.distanceM }
        } catch (e: Exception) {
            null
        }
    }

    fun haversineM(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }

    /** Initial bearing from (lat1,lon1) to (lat2,lon2), degrees 0-360. */
    fun bearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLon = Math.toRadians(lon2 - lon1)
        val y = sin(dLon) * cos(Math.toRadians(lat2))
        val x = cos(Math.toRadians(lat1)) * sin(Math.toRadians(lat2)) -
            sin(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * cos(dLon)
        return (Math.toDegrees(atan2(y, x)) + 360) % 360
    }

    /** 8-point compass label index for a bearing (0=N, 1=NE, ... 7=NW). */
    fun compassIndex(bearingDeg: Double): Int =
        (((bearingDeg + 22.5) / 45).toInt()) % 8
}
