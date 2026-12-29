package riiwa.shalattime.app.data

enum class Prayer {
    IMSAK, FAJR, SUNRISE, DUHA, DHUHR, JUMUAH, ASR, MAGHRIB, ISHA
}

data class PrayerTime(
    val prayer: Prayer,
    val time: Long
)
