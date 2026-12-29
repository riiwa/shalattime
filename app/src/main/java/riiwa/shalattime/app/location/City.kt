package riiwa.shalattime.app.location

data class City(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
)

/**
 * Bundled Indonesian city list (10 major cities as specified).
 * No network required — fully offline.
 */
object Cities {
    val JAKARTA = City("Jakarta", -6.2088, 106.8456, "Asia/Jakarta")
    val SURABAYA = City("Surabaya", -7.2575, 112.7521, "Asia/Jakarta")
    val BANDUNG = City("Bandung", -6.9175, 107.6191, "Asia/Jakarta")
    val MEDAN = City("Medan", 3.5952, 98.6722, "Asia/Jakarta")
    val MAKASSAR = City("Makassar", -5.1477, 119.4327, "Asia/Makassar")
    val YOGYAKARTA = City("Yogyakarta", -7.7956, 110.3695, "Asia/Jakarta")
    val SEMARANG = City("Semarang", -6.9667, 110.4167, "Asia/Jakarta")
    val PALEMBANG = City("Palembang", -2.9761, 104.7754, "Asia/Jakarta")
    val DENPASAR = City("Denpasar", -8.6500, 115.2167, "Asia/Makassar")
    val BALIKPAPAN = City("Balikpapan", -1.2379, 116.8529, "Asia/Makassar")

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
