package riiwa.shalattime.app.online

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Optional online gold-price fetch for the zakat calculator.
 * Only runs when the user taps "refresh" in ZakatActivity.
 *
 * 0.0.5 fix: the old code required BOTH metals.live AND er-api to
 * succeed, and metals.live is unreachable from some networks (verified
 * 2026-12-29: the endpoint times out from this VM), so the whole fetch
 * failed silently. Now the gold endpoint has a fallback chain —
 * metals.live first, then gold-api.com (`{"price": <USD/oz>}`, verified
 * 200 from the host) — and the FX rate still comes from er-api.
 * IDR per gram = (USD/oz / 31.1034768) * IDR-per-USD.
 *
 * The failure reason travels with the result (see NetworkResult) so
 * the caller can say why the price did not refresh instead of
 * silently keeping the old one.
 */
object GoldPriceClient {

    data class GoldPrice(val idrPerGram: Long, val usdPerOz: Double, val usdIdr: Double, val source: String)

    fun fetch(): GoldPrice? =
        (fetchResult() as? NetworkResult.Success)?.value

    fun fetchResult(): NetworkResult<GoldPrice> {
        var lastReason = "network_error"
        // Gold price: metals.live, falling back to gold-api.com.
        var usdPerOz = 0.0
        var source = ""
        for ((url, parse) in listOf(
            "https://api.metals.live/v1/spot/gold" to ::parseMetals,
            "https://api.gold-api.com/price/XAU" to ::parseGoldApi
        )) {
            when (val r = fetchJsonResult(url)) {
                is NetworkResult.Success -> {
                    usdPerOz = parse(r.value)
                    if (usdPerOz > 0) { source = url; break }
                    lastReason = "empty"
                }
                is NetworkResult.Failure -> lastReason = r.reason
            }
        }
        if (usdPerOz <= 0) return NetworkResult.Failure(lastReason)
        val fx = when (val r = fetchJsonResult("https://open.er-api.com/v6/latest/USD")) {
            is NetworkResult.Success -> parseFx(r.value)
            is NetworkResult.Failure -> return NetworkResult.Failure(r.reason)
        }
        if (fx <= 0) return NetworkResult.Failure("empty")
        val perGram = (usdPerOz / 31.1034768 * fx).toLong()
        if (perGram <= 0) return NetworkResult.Failure("empty")
        return NetworkResult.Success(GoldPrice(perGram, usdPerOz, fx, source))
    }

    /** metals.live body: {"gold": <USD/oz>, ...}. 0 when unusable. */
    fun parseMetals(body: JSONObject): Double = body.optDouble("gold", 0.0)

    /** gold-api.com body: {"price": <USD/oz>, ...}. 0 when unusable. */
    fun parseGoldApi(body: JSONObject): Double = body.optDouble("price", 0.0)

    /** er-api body: {"rates": {"IDR": <rate>, ...}}. 0 when unusable. */
    fun parseFx(body: JSONObject): Double =
        body.optJSONObject("rates")?.optDouble("IDR", 0.0) ?: 0.0

    private fun fetchJsonResult(urlStr: String): NetworkResult<JSONObject> {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "ShalatTime/0.0.5 (Android prayer app)")
            }
            if (conn.responseCode != 200) {
                return NetworkResult.Failure(networkReason(null, conn.responseCode))
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            NetworkResult.Success(JSONObject(body))
        } catch (e: Exception) {
            NetworkResult.Failure(networkReason(e))
        }
    }
}
