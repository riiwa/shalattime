package riiwa.shalattime.app.location

import org.junit.Assert.*
import org.junit.Test

/**
 * Location-label formatter (0.0.4): "<district>, <city>, <postcode> <CC>".
 *
 * Fixtures are real Nominatim reverse-geocode responses fetched
 * 2026-12-29 (only the address block + lat/lon are kept), so the
 * mapping is grounded in what the service actually returns:
 * - Grobogan: point in Kecamatan Grobogan (-7.0247, 110.9240) —
 *   town + county both "Grobogan", postcode 58152.
 * - Jakarta: the bundled city-centre point (-6.2088, 106.8456) —
 *   village Pasar Manggis, city_district Jakarta Selatan, postcode
 *   12850 (the user's example postcode 12970 was illustrative; the
 *   real postcode from the geocode is used, never hardcoded).
 * - Surabaya / Purwodadi / Bandung / Palembang: the other city
 *   centres, covering distinct names, county-before-city, the
 *   "Kota " prefix strip, and the numeric-part drop.
 */
class GeocoderTest {

    // Real response, Kecamatan Grobogan (-7.0247, 110.9240).
    private val groboganJson = """
        {"lat": "-7.0247", "lon": "110.9240", "address": {
          "road": "212", "hamlet": "Krajan", "town": "Grobogan",
          "county": "Grobogan", "state": "Jawa Tengah",
          "ISO3166-2-lvl4": "ID-JT", "postcode": "58152",
          "country": "Indonesia", "country_code": "id"}}
    """.trimIndent()

    private val groboganNoPostcodeJson = """
        {"lat": "-7.0247", "lon": "110.9240", "address": {
          "road": "212", "hamlet": "Krajan", "town": "Grobogan",
          "county": "Grobogan", "state": "Jawa Tengah",
          "ISO3166-2-lvl4": "ID-JT",
          "country": "Indonesia", "country_code": "id"}}
    """.trimIndent()

    // Real response, Jakarta city centre (-6.2088, 106.8456).
    private val jakartaJson = """
        {"lat": "-6.2088", "lon": "106.8456", "address": {
          "highway": "LA", "road": "Jalan Sultan Agung",
          "city_block": "RW 10", "village": "Pasar Manggis",
          "city_district": "Jakarta Selatan",
          "city": "Daerah Khusus Ibukota Jakarta",
          "ISO3166-2-lvl4": "ID-JK", "postcode": "12850",
          "country": "Indonesia", "country_code": "id"}}
    """.trimIndent()

    // Real response, Surabaya city centre (-7.2575, 112.7521).
    private val surabayaJson = """
        {"lat": "-7.2575", "lon": "112.7521", "address": {
          "road": "Jalan Kanginan I", "neighbourhood": "RW 01",
          "village": "Ketabang", "municipality": "Genteng",
          "city": "Surabaya", "state": "Jawa Timur",
          "ISO3166-2-lvl4": "ID-JI", "postcode": "60136",
          "country": "Indonesia", "country_code": "id"}}
    """.trimIndent()

    // Real response, Purwodadi town centre (-7.0864, 110.9174): the
    // town's own `city` (Purwodadi) must not shadow the kabupaten.
    private val purwodadiJson = """
        {"lat": "-7.0864", "lon": "110.9174", "address": {
          "road": "Jl. Laksda Yosudarso", "hamlet": "Purwodadi",
          "city": "Purwodadi", "county": "Grobogan",
          "state": "Jawa Tengah", "postcode": "58111",
          "country": "Indonesia", "country_code": "id"}}
    """.trimIndent()

    // Real response, Bandung city centre (-6.9175, 107.6191).
    private val bandungJson = """
        {"lat": "-6.9175", "lon": "107.6191", "address": {
          "suburb": "Merdeka", "district": "Sumur Bandung",
          "city": "Kota Bandung", "state": "Jawa Barat",
          "ISO3166-2-lvl4": "ID-JB", "postcode": "40112",
          "country": "Indonesia", "country_code": "id"}}
    """.trimIndent()

    // Real response, Palembang city centre (-2.9761, 104.7754):
    // the only district-level part is the numeric "03".
    private val palembangJson = """
        {"lat": "-2.9761", "lon": "104.7754", "address": {
          "neighbourhood": "03", "city_district": "Ilir Timur II",
          "city": "Palembang", "state": "Sumatera Selatan",
          "ISO3166-2-lvl4": "ID-SS", "postcode": "30110",
          "country": "Indonesia", "country_code": "id"}}
    """.trimIndent()

    // Same as Grobogan but with no country_code at all.
    private val groboganNoCountryCodeJson = """
        {"lat": "-7.0247", "lon": "110.9240", "address": {
          "road": "212", "hamlet": "Krajan", "town": "Grobogan",
          "county": "Grobogan", "state": "Jawa Tengah",
          "postcode": "58152", "country": "Indonesia"}}
    """.trimIndent()

    @Test
    fun `identical kecamatan and kabupaten names are both shown with postcode`() {
        val place = Geocoder.parse(groboganJson)
        assertNotNull(place)
        assertEquals("Grobogan, Grobogan, 58152 ID", place!!.label)
        assertEquals("id", place.countryCode)
    }

    @Test
    fun `missing postcode falls back cleanly with no dangling comma`() {
        val place = Geocoder.parse(groboganNoPostcodeJson)
        assertNotNull(place)
        assertEquals("Grobogan, Grobogan, ID", place!!.label)
    }

    @Test
    fun `Jakarta renders kecamatan plus kota with the real postcode`() {
        val place = Geocoder.parse(jakartaJson)
        assertNotNull(place)
        assertEquals("Pasar Manggis, Jakarta Selatan, 12850 ID", place!!.label)
    }

    @Test
    fun `distinct district and city names with postcode`() {
        val place = Geocoder.parse(surabayaJson)
        assertNotNull(place)
        assertEquals("Ketabang, Surabaya, 60136 ID", place!!.label)
    }

    @Test
    fun `county wins over the town's own city name`() {
        val place = Geocoder.parse(purwodadiJson)
        assertNotNull(place)
        assertEquals("Purwodadi, Grobogan, 58111 ID", place!!.label)
    }

    @Test
    fun `Kota prefix is stripped for Indonesian results`() {
        val place = Geocoder.parse(bandungJson)
        assertNotNull(place)
        assertEquals("Merdeka, Bandung, 40112 ID", place!!.label)
    }

    @Test
    fun `numeric-only district part is dropped, not shown as a name`() {
        val place = Geocoder.parse(palembangJson)
        assertNotNull(place)
        assertEquals("Ilir Timur II, 30110 ID", place!!.label)
    }

    @Test
    fun `missing country code falls back to ID for Indonesian coordinates`() {
        val place = Geocoder.parse(groboganNoCountryCodeJson)
        assertNotNull(place)
        assertEquals("Grobogan, Grobogan, 58152 ID", place!!.label)
        assertEquals("id", place.countryCode)
    }

    @Test
    fun `formatLabel returns null with no usable parts`() {
        assertNull(Geocoder.formatLabel(null, null, "58152", "id", -7.02, 110.92))
        assertNull(Geocoder.formatLabel("03", null, null, "id", -2.97, 104.77))
        assertNull(Geocoder.formatLabel("RW 01", " ", null, "id", -7.25, 112.75))
    }

    @Test
    fun `formatLabel without a country code or Indonesian coords shows names only`() {
        // Paris: no country code in the response, coords outside
        // Indonesia, so no ID fallback and no dangling suffix.
        assertEquals(
            "Le Marais, Paris",
            Geocoder.formatLabel("Le Marais", "Paris", null, null, 48.85, 2.35)
        )
    }

    @Test
    fun `resolveCountryCode prefers the geocode value and uppercases it`() {
        assertEquals("ID", Geocoder.resolveCountryCode("id", -7.0, 110.9))
        assertEquals("MY", Geocoder.resolveCountryCode("my", 3.1, 101.6))
        assertEquals("ID", Geocoder.resolveCountryCode(null, -7.0, 110.9))
        assertEquals("ID", Geocoder.resolveCountryCode("  ", -7.0, 110.9))
        assertNull(Geocoder.resolveCountryCode(null, 48.85, 2.35))
    }
}
