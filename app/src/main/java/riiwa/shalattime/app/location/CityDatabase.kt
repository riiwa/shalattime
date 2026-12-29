package riiwa.shalattime.app.location

import android.content.Context
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

/**
 * Bundled city database (0.0.5) — the full manual-location picker.
 *
 * Source: GeoNames `cities15000` (https://download.geonames.org/export/dump/cities15000.zip,
 * CC BY 4.0, see THIRD_PARTY_NOTICES.md §1.12), filtered to 6,511 rows:
 * every Indonesian city with ≥15k inhabitants (446) plus every other
 * country's cities with ≥100k inhabitants, deduped by name+country
 * keeping the largest population, sorted by population descending.
 * Format per line: `name|countryCode|lat|lon|timezone|population`.
 * 342 KB in `res/raw/cities.txt` — no network, no database library.
 *
 * The 10-city `Cities.ALL` list stays for backward compatibility
 * (stored prefs + fallback labels); the database is the picker and
 * the lookup source for any other city.
 */
data class DbCity(
    val name: String,
    val countryCode: String,
    val lat: Double,
    val lon: Double,
    val tzId: String,
    val population: Long
) {
    /** Picker row: "Jakarta, ID" — the label format stays the 0.0.4
     * "<city>, <CC>" form until a live geocode replaces it (see
     * [Geocoder.formatLabel] with a null district). */
    val displayName: String get() = "$name, $countryCode"
}

object CityDatabase {

    /** Pure parse of the bundled lines (unit-tested on canned rows). */
    fun parse(lines: List<String>): List<DbCity> {
        val out = ArrayList<DbCity>(lines.size)
        for (line in lines) {
            val p = line.split("|")
            if (p.size != 6) continue
            val lat = p[2].toDoubleOrNull() ?: continue
            val lon = p[3].toDoubleOrNull() ?: continue
            val pop = p[5].toLongOrNull() ?: 0L
            if (p[0].isBlank() || p[1].isBlank() || p[4].isBlank()) continue
            out.add(DbCity(p[0], p[1].uppercase(), lat, lon, p[4], pop))
        }
        return out
    }

    /**
     * Type-to-filter search: substring match on the city name first,
     * then on "name, CC" / country code, capped at [limit] rows.
     * Empty query returns Indonesian cities first (the app is
     * Indonesian-first and its users open the picker looking for
     * one — 0.0.5 listed the 100 largest cities on Earth, so the
     * first screen showed no Indonesian city at all and users
     * concluded there were none), then the rest by population.
     * The file is already population-sorted, so both halves keep
     * that order.
     */
    fun search(cities: List<DbCity>, query: String, limit: Int = 100): List<DbCity> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            val idFirst = ArrayList<DbCity>(limit)
            for (c in cities) {
                if (c.countryCode == "ID") {
                    idFirst.add(c)
                    if (idFirst.size >= limit) return idFirst
                }
            }
            for (c in cities) {
                if (c.countryCode != "ID") {
                    idFirst.add(c)
                    if (idFirst.size >= limit) break
                }
            }
            return idFirst
        }
        val nameHits = ArrayList<DbCity>()
        val ccHits = ArrayList<DbCity>()
        for (c in cities) {
            if (c.name.lowercase().contains(q)) nameHits.add(c)
            else if (c.countryCode.lowercase() == q || c.displayName.lowercase().contains(q)) ccHits.add(c)
            if (nameHits.size >= limit) break
        }
        return (nameHits + ccHits).take(limit)
    }

    /** First row whose name matches (case-insensitive), largest pop first. */
    fun findByName(cities: List<DbCity>, name: String): DbCity? =
        cities.firstOrNull { it.name.equals(name, ignoreCase = true) }

    @Volatile
    private var cached: List<DbCity>? = null

    /**
     * Lazy load from the raw resource, cached for the process lifetime.
     * The resource id is a parameter (not `R.raw.cities` directly) so
     * the pure parse/search stays unit-testable without generated R.
     */
    fun load(context: Context, rawResId: Int): List<DbCity> {
        cached?.let { return it }
        val parsed = context.resources.openRawResource(rawResId).use { stream ->
            loadFromStream(stream)
        }
        cached = parsed
        return parsed
    }

    /** Parse from any stream (the raw resource, or a test fixture). */
    fun loadFromStream(stream: InputStream): List<DbCity> =
        parse(BufferedReader(InputStreamReader(stream)).readLines())
}
