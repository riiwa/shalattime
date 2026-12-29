package riiwa.shalattime.app.location

import org.junit.Assert.*
import org.junit.Test

/**
 * City database (0.0.5): parse + search on canned rows. The bundled
 * file itself (6,511 rows) is checked by the build (res/raw/cities.txt
 * present, header row sane) — these tests cover the logic.
 */
class CityDatabaseTest {

    private val rows = listOf(
        "Jakarta|ID|-6.21462|106.84513|Asia/Jakarta|8540121",
        "Bandung|ID|-6.91747|107.61912|Asia/Jakarta|2345162",
        "Surabaya|ID|-7.25747|112.75209|Asia/Jakarta|2613748",
        "Singapore|SG|1.28967|103.85007|Asia/Singapore|5638700",
        "Kuala Lumpur|MY|3.13900|101.68685|Asia/Kuala_Lumpur|1588275",
        "Mecca|SA|21.38908|39.85791|Asia/Riyadh|1500000",
        "bad|row",
        "Nowhere|XX|not-a-number|0|Asia/Nowhere|0"
    )

    @Test
    fun `parse reads good rows and skips bad ones`() {
        val cities = CityDatabase.parse(rows)
        assertEquals(6, cities.size)
        val jakarta = cities[0]
        assertEquals("Jakarta", jakarta.name)
        assertEquals("ID", jakarta.countryCode)
        assertEquals(-6.21462, jakarta.lat, 0.00001)
        assertEquals("Asia/Jakarta", jakarta.tzId)
        assertEquals(8540121L, jakarta.population)
    }

    @Test
    fun `search jakarta bandung surabaya returns the ID cities`() {
        val cities = CityDatabase.parse(rows)
        for (q in listOf("jakarta", "bandung", "surabaya")) {
            val hits = CityDatabase.search(cities, q)
            assertEquals(1, hits.size)
            assertEquals("ID", hits[0].countryCode)
        }
        // Mixed case + surrounding spaces still match.
        assertEquals("Jakarta", CityDatabase.search(cities, "  JAKARTA ").first().name)
        assertEquals("Bandung", CityDatabase.search(cities, "Bandung").first().name)
    }

    @Test
    fun `empty query lists Indonesian cities first`() {
        val cities = CityDatabase.parse(rows)
        val hits = CityDatabase.search(cities, "")
        // ID first, in file (population) order, then the rest.
        assertEquals(listOf("Jakarta", "Bandung", "Surabaya"), hits.take(3).map { it.name })
        assertEquals(listOf("Singapore", "Kuala Lumpur", "Mecca"), hits.drop(3).map { it.name })
        // The first screen of the picker shows an Indonesian city.
        assertEquals("ID", hits.first().countryCode)
        // Limit still caps the total.
        assertEquals(2, CityDatabase.search(cities, "", limit = 2).size)
        assertEquals("Jakarta", CityDatabase.search(cities, "", limit = 2).first().name)
    }

    @Test
    fun `search matches names first and caps results`() {
        val cities = CityDatabase.parse(rows)
        val hits = CityDatabase.search(cities, "jak")
        assertEquals(1, hits.size)
        assertEquals("Jakarta", hits[0].name)
        // Country-code search finds the Indonesian cities.
        val id = CityDatabase.search(cities, "ID")
        assertEquals(3, id.size)
        // Empty query returns the largest first (file order).
        assertEquals("Jakarta", CityDatabase.search(cities, "").first().name)
        assertEquals(2, CityDatabase.search(cities, "a", limit = 2).size)
        assertTrue(CityDatabase.search(cities, "zzz").isEmpty())
    }

    @Test
    fun `findByName is case-insensitive, displayName is city plus CC`() {
        val cities = CityDatabase.parse(rows)
        assertEquals("Singapore", CityDatabase.findByName(cities, "singapore")?.name)
        assertNull(CityDatabase.findByName(cities, "Atlantis"))
        assertEquals("Mecca, SA", CityDatabase.findByName(cities, "Mecca")?.displayName)
    }

    @Test
    fun `DB city label uses the 004 format city plus CC`() {
        val mecca = CityDatabase.findByName(CityDatabase.parse(rows), "Mecca")!!
        val label = Geocoder.formatLabel(null, mecca.name, null, mecca.countryCode, mecca.lat, mecca.lon)
        assertEquals("Mecca, SA", label)
    }
}
