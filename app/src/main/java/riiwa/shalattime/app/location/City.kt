package riiwa.shalattime.app.location

data class City(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
    /**
     * Offline fallback label in the 0.0.4 format
     * "<district>, <city>, <postcode> <CC>", used when the manual-city
     * fallback has no cached reverse-geocode yet — so the label is
     * never a bare city name. Each label is the real Nominatim
     * reverse-geocode of the city-centre coordinates (fetched
     * 2026-12-29), formatted by Geocoder.formatLabel; a live geocode
     * of the same coordinates replaces it when one lands.
     */
    val fallbackLabel: String
)

/**
 * Bundled Indonesian city list (10 major cities as specified).
 * No network required — fully offline.
 */
object Cities {
    val JAKARTA = City("Jakarta", -6.2088, 106.8456, "Asia/Jakarta", "Pasar Manggis, Jakarta Selatan, 12850 ID")
    val SURABAYA = City("Surabaya", -7.2575, 112.7521, "Asia/Jakarta", "Ketabang, Surabaya, 60136 ID")
    val BANDUNG = City("Bandung", -6.9175, 107.6191, "Asia/Jakarta", "Merdeka, Bandung, 40112 ID")
    val MEDAN = City("Medan", 3.5952, 98.6722, "Asia/Jakarta", "Silalas, Medan Barat, 20114 ID")
    val MAKASSAR = City("Makassar", -5.1477, 119.4327, "Asia/Makassar", "Ballaparang, Rappocini, 92300 ID")
    val YOGYAKARTA = City("Yogyakarta", -7.7956, 110.3695, "Asia/Jakarta", "Suryatmajan, Danurejan, 55213 ID")
    val SEMARANG = City("Semarang", -6.9667, 110.4167, "Asia/Jakarta", "Dadapsari, Semarang, 50178 ID")
    val PALEMBANG = City("Palembang", -2.9761, 104.7754, "Asia/Jakarta", "Ilir Timur II, 30110 ID")
    val DENPASAR = City("Denpasar", -8.6500, 115.2167, "Asia/Makassar", "Dangin Puri Kauh, Denpasar, 80231 ID")
    val BALIKPAPAN = City("Balikpapan", -1.2379, 116.8529, "Asia/Makassar", "Gunung Samarinda, Balikpapan Utara, 76125 ID")

    val ALL = listOf(
        JAKARTA,
        SURABAYA,
        BANDUNG,
        MEDAN,
        MAKASSAR,
        YOGYAKARTA,
        SEMARANG,
        PALEMBANG,
        DENPASAR,
        BALIKPAPAN
    )
}
