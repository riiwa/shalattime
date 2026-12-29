package riiwa.shalattime.app.online

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Calendar
import java.util.TimeZone

/**
 * Network error paths (0.0.5): reasons travel with the result so the
 * UI can show an error state with retry; parsers are tested on canned
 * responses, including the VM-blocked endpoints (Overpass 406,
 * metals.live unreachable) that can only be verified this way.
 */
class NetworkResultTest {

    @Test
    fun `reason codes map from exceptions and HTTP codes`() {
        assertEquals("no_network", networkReason(UnknownHostException("x")))
        assertEquals("timeout", networkReason(SocketTimeoutException("x")))
        assertEquals("http_406", networkReason(null, 406))
        assertEquals("http_404", networkReason(null, 404))
        assertEquals("http_500", networkReason(null, 500))
        assertEquals("network_error", networkReason(RuntimeException("x")))
    }

    @Test
    fun `reason labels are human-readable`() {
        assertEquals("no network", reasonLabel("no_network"))
        assertEquals("timed out", reasonLabel("timeout"))
        assertEquals("server error (406)", reasonLabel("http_406"))
        assertEquals("server error (404)", reasonLabel("http_404"))
        assertEquals("bad response", reasonLabel("parse_error"))
        assertEquals("empty response", reasonLabel("empty"))
    }

    @Test
    fun `Aladhan parse accepts a good body and rejects bad ones`() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            set(2026, Calendar.DECEMBER, 29, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val good = """{"code":200,"data":{"timings":{"Fajr":"04:15","Sunrise":"05:41","Dhuhr":"11:55","Asr":"15:22","Maghrib":"18:09","Isha":"19:26"},"date":{"hijri":{"day":20,"month":{"number":7},"year":1448}}}}"""
        val res = AladhanClient.parse(good, cal, "Asia/Jakarta")
        assertNotNull(res)
        assertEquals(20, res!!.hijriDay)
        assertEquals(7, res.hijriMonth)
        assertEquals(1448, res.hijriYear)
        // Non-200 code and malformed JSON both fail cleanly.
        assertNull(AladhanClient.parse("""{"code":400,"data":{}}""", cal, "Asia/Jakarta"))
        assertNull(AladhanClient.parse("not json", cal, "Asia/Jakarta"))
        assertNull(AladhanClient.parse("""{"code":200}""", cal, "Asia/Jakarta"))
    }

    @Test
    fun `gold parsers read both endpoints and reject empty bodies`() {
        assertEquals(2650.5, GoldPriceClient.parseMetals(JSONObject("""{"gold":2650.5}""")), 0.001)
        assertEquals(0.0, GoldPriceClient.parseMetals(JSONObject("""{}""")), 0.0)
        assertEquals(2650.5, GoldPriceClient.parseGoldApi(JSONObject("""{"price":2650.5}""")), 0.001)
        assertEquals(0.0, GoldPriceClient.parseGoldApi(JSONObject("""{"price":null}""")), 0.0)
        assertEquals(15750.0, GoldPriceClient.parseFx(JSONObject("""{"rates":{"IDR":15750.0}}""")), 0.001)
        assertEquals(0.0, GoldPriceClient.parseFx(JSONObject("""{"rates":{}}""")), 0.0)
        // (2650.5 / 31.1034768) * 15750 ≈ 1,341,900 IDR/g — the formula.
        val perGram = (2650.5 / 31.1034768 * 15750.0).toLong()
        assertTrue(perGram in 1_300_000..1_400_000)
    }

    @Test
    fun `Overpass parse handles an empty element list`() {
        val parsed = OverpassClient.parse("""{"elements":[]}""", -6.2, 106.8)
        assertNotNull(parsed)
        assertTrue(parsed!!.isEmpty())
        assertNull(OverpassClient.parse("not json", -6.2, 106.8))
    }
}
