package riiwa.shalattime.app.data

import riiwa.shalattime.app.engine.PrayerCalculator
import java.util.Calendar
import java.util.TimeZone

/**
 * One day of prayer times, computed by the offline engine.
 * Duha = sunrise + duhaOffsetMin (default 20). No alarm for Sunrise/Duha.
 *
 * 0.0.3 (original-apk fidelity): Imsak = Fajr − 10 min (the original's
 * `calculateImsak`: Subuh + offset − 10 min), and on Friday the Dhuhr
 * slot is shown as Jumuah (the original's `skipTime`: Dhuhr hidden on
 * Friday, Jumaat hidden otherwise). The strip widget keeps its fixed
 * 7 columns via [stripList]; the main list uses [list] (9 rows).
 */
data class DayTimes(
    val fajr: Long,
    val sunrise: Long,
    val duha: Long,
    val dhuhr: Long,
    val asr: Long,
    val maghrib: Long,
    val isha: Long,
    val imsak: Long = fajr - 10 * 60_000L,
    val isFriday: Boolean = false
) {
    /** Main-list rows: Imsak, Fajr, Sunrise, Duha, Dhuhr/Jumuah, Asr, Maghrib, Isha. */
    fun list(): List<PrayerTime> = listOf(
        PrayerTime(Prayer.IMSAK, imsak),
        PrayerTime(Prayer.FAJR, fajr),
        PrayerTime(Prayer.SUNRISE, sunrise),
        PrayerTime(Prayer.DUHA, duha),
        PrayerTime(if (isFriday) Prayer.JUMUAH else Prayer.DHUHR, dhuhr),
        PrayerTime(Prayer.ASR, asr),
        PrayerTime(Prayer.MAGHRIB, maghrib),
        PrayerTime(Prayer.ISHA, isha)
    )

    /** Strip-widget rows: the fixed 7 columns (no Imsak), Dhuhr → Jumuah on Friday. */
    fun stripList(): List<PrayerTime> = listOf(
        PrayerTime(Prayer.FAJR, fajr),
        PrayerTime(Prayer.SUNRISE, sunrise),
        PrayerTime(Prayer.DUHA, duha),
        PrayerTime(if (isFriday) Prayer.JUMUAH else Prayer.DHUHR, dhuhr),
        PrayerTime(Prayer.ASR, asr),
        PrayerTime(Prayer.MAGHRIB, maghrib),
        PrayerTime(Prayer.ISHA, isha)
    )

    /** Index of the next prayer (wraps to Fajr after Isha). */
    fun nextIndex(now: Long = System.currentTimeMillis()): Int {
        val l = list()
        val i = l.indexOfFirst { it.time > now }
        return if (i == -1) 0 else i
    }

    companion object {
        /**
         * One day of times. When a custom timetable file is active
         * ([Prefs.useCustomTimetable] + [Prefs.useFileTime]) and it
         * has a row for this day, the file times win over the
         * calculation (the original's "use file time if available");
         * otherwise the offline engine runs — never an empty screen.
         * Callers pass `TimetableFile.load(context)` (null = no file).
         */
        fun offline(
            prefs: Prefs, lat: Double, lon: Double, tzId: String, date: Calendar,
            fileRows: List<TimetableFile.Row>? = null
        ): DayTimes {
            if (prefs.useFileTime && prefs.useCustomTimetable && fileRows != null) {
                val row = TimetableFile.findRow(
                    fileRows, date.get(Calendar.YEAR), date.get(Calendar.MONTH) + 1,
                    date.get(Calendar.DAY_OF_MONTH)
                )
                if (row != null) return TimetableFile.toDayTimes(row, prefs.duhaOffsetMin, tzId, date)
            }
            val calc = createCalculator(prefs)
            val cal = Calendar.getInstance(TimeZone.getTimeZone(tzId)).apply {
                set(date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val t = calc.calculate(lat, lon, cal)
            return DayTimes(
                fajr = t.fajr, sunrise = t.sunrise,
                duha = t.sunrise + prefs.duhaOffsetMin * 60_000L,
                dhuhr = t.dhuhr, asr = t.asr, maghrib = t.maghrib, isha = t.isha,
                isFriday = date.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
            )
        }

        /** Offline times with the Kemenag preset and no offsets (base for online delta). */
        fun kemenagBase(lat: Double, lon: Double, tzId: String, date: Calendar): DayTimes {
            val calc = PrayerCalculator(20.0, 18.0, 1, 0, 0, 0, 0, 0, 0, 0)
            val cal = Calendar.getInstance(TimeZone.getTimeZone(tzId)).apply {
                set(date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val t = calc.calculate(lat, lon, cal)
            return DayTimes(
                t.fajr, t.sunrise, t.sunrise + 20 * 60_000L, t.dhuhr, t.asr, t.maghrib, t.isha,
                isFriday = date.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
            )
        }

        fun createCalculator(prefs: Prefs): PrayerCalculator {
            val asrFactor = if (prefs.asrJuristic == "hanafi") 2 else 1
            val method = CalculationMethods.forKey(prefs.methodPreset)
            // Custom keeps the user's own slider angles; every named
            // method uses its table angles (0.0.5: single source).
            val fajr = if (method.key == "custom") prefs.fajrAngle.toDouble() else method.fajrAngle
            val isha = if (method.key == "custom") prefs.ishaAngle.toDouble() else method.ishaAngle
            return PrayerCalculator(fajr, isha, asrFactor, 0,
                prefs.fajrOffset, prefs.sunriseOffset, prefs.dhuhrOffset,
                prefs.asrOffset, prefs.maghribOffset, prefs.ishaOffset)
        }
    }
}
