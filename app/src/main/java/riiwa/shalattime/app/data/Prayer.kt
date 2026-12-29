package riiwa.shalattime.app.data

enum class Prayer {
    FAJR, SUNRISE, DUHA, DHUHR, ASR, MAGHRIB, ISHA
}

data class PrayerTime(
    val prayer: Prayer,
    val time: Long
)
