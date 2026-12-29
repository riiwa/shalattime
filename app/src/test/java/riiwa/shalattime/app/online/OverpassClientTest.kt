package riiwa.shalattime.app.online

import org.junit.Assert.*
import org.junit.Test

/**
 * Overpass response parsing with a canned body (the live Overpass API is
 * not reachable from this VM — overpass-api.de returns 406 for this
 * egress IP — so the fetch itself stays declared-only; this proves the
 * parse / distance / bearing / compass chain works on a real-shaped
 * response, which is exactly what the Mosques screen renders).
 */
class OverpassClientTest {

    private val canned = """
        {"elements":[
          {"type":"node","id":1,"lat":-6.2088,"lon":106.8456,
           "tags":{"name":"Masjid Istiqlal","amenity":"place_of_worship","religion":"muslim"}},
          {"type":"way","id":2,"center":{"lat":-6.21,"lon":106.85},
           "tags":{"name":"Masjid Al-Azhar","amenity":"place_of_worship","religion":"muslim"}},
          {"type":"node","id":3,"lat":-6.19,"lon":106.83,
           "tags":{"amenity":"place_of_worship","religion":"muslim"}},
          {"type":"relation","id":4,"center":{"lat":-6.205,"lon":106.81},
           "tags":{"name:id":"Masjid Raya","amenity":"place_of_worship","religion":"muslim"}}
        ]}
    """.trimIndent()

    @Test
    fun `parse handles nodes, ways and relations via center`() {
        val list = OverpassClient.parse(canned, -6.2, 106.8)!!
        assertEquals(4, list.size)
        // Sorted by distance ascending.
        assertTrue(list.zipWithNext().all { (a, b) -> a.distanceM <= b.distanceM })
        assertEquals("Masjid Istiqlal", list.first { it.name == "Masjid Istiqlal" }.name)
        assertEquals("Masjid Al-Azhar", list.first { it.name == "Masjid Al-Azhar" }.name)
        // name:id fallback, and unnamed elements get an empty name.
        assertEquals("Masjid Raya", list.first { it.name == "Masjid Raya" }.name)
        assertTrue(list.any { it.name.isEmpty() })
    }

    @Test
    fun `haversine and bearing agree with known geometry`() {
        // ~1.11 km due north.
        val d = OverpassClient.haversineM(-6.2, 106.8, -6.19, 106.8)
        assertTrue(d in 1000.0..1200.0)
        assertTrue(OverpassClient.bearing(-6.2, 106.8, -6.19, 106.8) in 0.0..10.0)
        // Due east: bearing ~90, compass index 2 (E).
        assertTrue(OverpassClient.bearing(-6.2, 106.8, -6.2, 106.81) in 80.0..100.0)
        assertEquals(2, OverpassClient.compassIndex(90.0))
        assertEquals(0, OverpassClient.compassIndex(0.0))
        assertEquals(4, OverpassClient.compassIndex(180.0))
    }

    @Test
    fun `parse returns empty list for empty elements and null for garbage`() {
        assertEquals(emptyList<OverpassClient.Mosque>(), OverpassClient.parse("{\"elements\":[]}", -6.2, 106.8))
        assertNull(OverpassClient.parse("not json", -6.2, 106.8))
    }
}
