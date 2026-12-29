package riiwa.shalattime.app.online

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Aladhan prayer-times API (free, no key): https://aladhan.com/prayer-times-api
 * GET https://api.aladhan.com/v1/timings/{dd-MM-yyyy}?latitude=..&longitude=..&method=..
 *
 * Method mapping: Kemenag (Indonesia) = 20, JAKIM (Malaysia) = 17,
 * MUIS (Singapore) = 11. Aladhan IGNORES custom angles for method 99
 * (verified: it always returns 15°/15°), so for Sihat/Custom the caller
 * applies the offline-engine delta (user angles minus Kemenag) on top of
 * the method-20 response instead.
 *
 * Plain HttpURLConnection, no new library. Runs on a background thread;
 * [fetch] keeps the old null-on-failure contract for existing callers;
 * [fetchResult] (0.0.5) returns the failure reason so the UI can show
 * an error state with retry instead of falling back silently.
 */
object AladhanClient {

    data class OnlineResult(
        val fajr: Long,
        val sunrise: Long,
        val dhuhr: Long,
        val asr: Long,
        val maghrib: Long,
        val isha: Long,
        val hijriDay: Int,
        val hijriMonth: Int,
        val hijriYear: Int
    )

    fun fetch(lat: Double, lon: Double, date: Calendar, tzId: String, methodId: Int): OnlineResult? =
        (fetchResult(lat, lon, date, tzId, methodId) as? NetworkResult.Success)?.value

    /** Same fetch, but the failure reason travels with the result (0.0.5). */
    fun fetchResult(lat: Double, lon: Double, date: Calendar, tzId: String, methodId: Int): NetworkResult<OnlineResult> {
        return try {
            val day = SimpleDateFormat("dd-MM-yyyy", Locale.US).apply {
                timeZone = TimeZone.getTimeZone(tzId)
            }.format(date.time)
            val url = URL(
                "https://api.aladhan.com/v1/timings/$day" +
                    "?latitude=$lat&longitude=$lon&method=$methodId"
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "ShalatTime/0.0.5 (Android prayer times app)")
            }
            if (conn.responseCode != 200) {
                return NetworkResult.Failure(networkReason(null, conn.responseCode))
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val parsed = parse(body, date, tzId)
            if (parsed == null) NetworkResult.Failure("parse_error") else NetworkResult.Success(parsed)
        } catch (e: Exception) {
            NetworkResult.Failure(networkReason(e))
        }
    }

    /** Public for unit tests on canned responses (0.0.5). */
    fun parse(body: String, date: Calendar, tzId: String): OnlineResult? {
        return try {
            val root = JSONObject(body)
            if (root.optInt("code", 0) != 200) return null
            val data = root.getJSONObject("data")
            val timings = data.getJSONObject("timings")
            val hijri = data.getJSONObject("date").getJSONObject("hijri")
            val tz = TimeZone.getTimeZone(tzId)
            fun at(hhmm: String): Long {
                val parts = hhmm.trim().split(":")
                val cal = Calendar.getInstance(tz).apply {
                    set(date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH),
                        parts[0].toInt(), parts[1].toInt(), 0)
                    set(Calendar.MILLISECOND, 0)
                }
                return cal.timeInMillis
            }
            OnlineResult(
                fajr = at(timings.getString("Fajr")),
                sunrise = at(timings.getString("Sunrise")),
                dhuhr = at(timings.getString("Dhuhr")),
                asr = at(timings.getString("Asr")),
                maghrib = at(timings.getString("Maghrib")),
                isha = at(timings.getString("Isha")),
                hijriDay = hijri.getInt("day"),
                hijriMonth = hijri.getJSONObject("month").getInt("number"),
                hijriYear = hijri.getInt("year")
            )
        } catch (e: Exception) {
            null
        }
    }
}
