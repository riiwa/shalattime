package riiwa.shalattime.app.online

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Optional online gold-price fetch for the zakat calculator.
 * Only runs when the user taps "refresh" in ZakatActivity.
 *
 * Two free, keyless endpoints:
 *  - https://api.metals.live/v1/spot/gold — USD per troy ounce
 *  - https://open.er-api.com/v6/latest/USD — USD -> IDR rate
 * IDR per gram = (USD/oz / 31.1034768) * IDR-per-USD.
 *
 * Any failure returns null and the caller keeps the last saved (or
 * manually entered) price — the calculator is never left blank by the
 * network. Plain HttpURLConnection, background thread, no new library.
 */
object GoldPriceClient {

    data class GoldPrice(val idrPerGram: Long, val usdPerOz: Double, val usdIdr: Double)

    fun fetch(): GoldPrice? {
        return try {
            val gold = fetchJson("https://api.metals.live/v1/spot/gold")
                ?: return null
            val usdPerOz = gold.optDouble("gold", 0.0)
            if (usdPerOz <= 0) return null
            val fx = fetchJson("https://open.er-api.com/v6/latest/USD") ?: return null
            val usdIdr = fx.optJSONObject("rates")?.optDouble("IDR", 0.0) ?: 0.0
            if (usdIdr <= 0) return null
            val perGram = (usdPerOz / 31.1034768 * usdIdr).toLong()
            if (perGram <= 0) null else GoldPrice(perGram, usdPerOz, usdIdr)
        } catch (e: Exception) {
            null
        }
    }

    private fun fetchJson(urlStr: String): JSONObject? {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "ShalatTime/0.0.2 (Android prayer app)")
            }
            if (conn.responseCode != 200) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            JSONObject(body)
        } catch (e: Exception) {
            null
        }
    }
}
