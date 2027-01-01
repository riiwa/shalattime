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
 *
 * 0.0.9: [showJumuah] controls whether Friday shows Jumuah (ON) or
 * Dhuhr (OFF, default). When OFF, Friday displays DHUHR everywhere.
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
    val isFriday: Boolean = false,
    val showJumuah: Boolean = false
) {
    /**
     * Pure calculation parameters (0.0.7, unit-testable): everything
     * the engine needs, with no Android dependency. [createCalculator]
     * maps [Prefs] onto this; the mapping (method defaults vs the
     * user's advanced values) is the only prefs-aware part.
     * A direct nested class of DayTimes (not inside the companion):
     * a class nested in a companion object is NOT reachable as
     * `DayTimes.CalcParams` — only `DayTimes.Companion.CalcParams`.
     */
    data class CalcParams(
        val fajrAngle: Double,
        val ishaAngle: Double,
        val asrFactor: Int,
        /** Maghrib: minutes after sunset when [maghribMode] is "time". */
        val maghribMinutes: Int,
        /** Maghrib: sun angle below the horizon when [maghribMode] is "angle". */
        val maghribAngle: Double,
        val maghribMode: String,
        /** Isha: minutes after Maghrib when [ishaMode] is "time" (Makkah-style). */
        val ishaMinutes: Int,
        val ishaMode: String,
        /** High-latitude adjustment: "none" | "middle" | "seventh" | "angle". */
        val highLat: String,
        val fajrOffset: Int,
        val sunriseOffset: Int,
        val dhuhrOffset: Int,
        val asrOffset: Int,
        val maghribOffset: Int,
        val ishaOffset: Int
    )

    /** Main-list rows: Imsak, Fajr, Sunrise, Duha, Dhuhr/Jumuah, Asr, Maghrib, Isha. */
    fun list(): List<PrayerTime> {
        val effectiveIsFriday = isFriday && showJumuah
        return listOf(
            PrayerTime(Prayer.IMSAK, imsak),
            PrayerTime(Prayer.FAJR, fajr),
            PrayerTime(Prayer.SUNRISE, sunrise),
            PrayerTime(Prayer.DUHA, duha),
            PrayerTime(if (effectiveIsFriday) Prayer.JUMUAH else Prayer.DHUHR, dhuhr),
            PrayerTime(Prayer.ASR, asr),
            PrayerTime(Prayer.MAGHRIB, maghrib),
            PrayerTime(Prayer.ISHA, isha)
        )
    }

    /** Strip-widget rows: the fixed 7 columns (no Imsak), Dhuhr → Jumuah on Friday. */
    fun stripList(): List<PrayerTime> {
        val effectiveIsFriday = isFriday && showJumuah
        return listOf(
            PrayerTime(Prayer.FAJR, fajr),
            PrayerTime(Prayer.SUNRISE, sunrise),
            PrayerTime(Prayer.DUHA, duha),
            PrayerTime(if (effectiveIsFriday) Prayer.JUMUAH else Prayer.DHUHR, dhuhr),
            PrayerTime(Prayer.ASR, asr),
            PrayerTime(Prayer.MAGHRIB, maghrib),
            PrayerTime(Prayer.ISHA, isha)
        )
    }

    /** Index of the next FARD prayer (0.0.7): only Fajr, Dhuhr/Jumuah,
     *  Asr, Maghrib, Isha are eligible — Imsak, Sunrise and Duha are
     *  never the "next prayer" (after Fajr the next prayer is Dhuhr,
     *  not Sunrise/Duha; after Isha it wraps to Fajr, not Imsak).
     *  Returns an index into [list()], so all call sites keep working. */
    fun nextIndex(now: Long = System.currentTimeMillis()): Int {
        val l = list()
        // Indices into list(): Fajr 1, Dhuhr/Jumuah 4, Asr 5, Maghrib 6, Isha 7.
        val fard = listOf(1, 4, 5, 6, 7)
        val i = fard.indexOfFirst { l[it].time > now }
        return if (i == -1) 1 else fard[i]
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
            val isFriday = date.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
            val showJumuah = prefs.showJumuah
            if (prefs.useFileTime && prefs.useCustomTimetable && fileRows != null) {
                val row = TimetableFile.findRow(
                    fileRows, date.get(Calendar.YEAR), date.get(Calendar.MONTH) + 1,
                    date.get(Calendar.DAY_OF_MONTH)
                )
                if (row != null) return TimetableFile.toDayTimes(row, prefs.duhaOffsetMin, tzId, date, showJumuah)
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
                isFriday = isFriday, showJumuah = showJumuah
            )
        }

        /** Offline times with the Kemenag preset and no offsets (base for online delta). */
        fun kemenagBase(lat: Double, lon: Double, tzId: String, date: Calendar, showJumuah: Boolean = false): DayTimes {
            val calc = PrayerCalculator(20.0, 18.0, 1, 0, 0, 0, 0, 0, 0, 0)
            val cal = Calendar.getInstance(TimeZone.getTimeZone(tzId)).apply {
                set(date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val t = calc.calculate(lat, lon, cal)
            return DayTimes(
                t.fajr, t.sunrise, t.sunrise + 20 * 60_000L, t.dhuhr, t.asr, t.maghrib, t.isha,
                isFriday = date.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY,
                showJumuah = showJumuah
            )
        }

        /** Pure: parameters → engine. No prefs, no Android — unit-testable. */
        fun createCalculator(params: CalcParams): PrayerCalculator {
            return PrayerCalculator(
                params.fajrAngle, params.ishaAngle, params.asrFactor,
                if (params.maghribMode == "time") params.maghribMinutes else 0,
                params.fajrOffset, params.sunriseOffset, params.dhuhrOffset,
                params.asrOffset, params.maghribOffset, params.ishaOffset,
                if (params.maghribMode == "angle") params.maghribAngle else 0.833,
                if (params.ishaMode == "time") params.ishaMinutes else 0,
                when (params.highLat) {
                    "middle" -> 1
                    "seventh" -> 2
                    "angle" -> 3
                    else -> 0
                }
            )
        }

        fun createCalculator(prefs: Prefs): PrayerCalculator {
            val asrFactor = if (prefs.asrJuristic == "hanafi") 2 else 1
            val offsets = listOf(
                prefs.fajrOffset, prefs.sunriseOffset, prefs.dhuhrOffset,
                prefs.asrOffset, prefs.maghribOffset, prefs.ishaOffset
            )
            return if (prefs.calcUseDefaults) {
                // Method defaults (0.0.7): the method table's angles +
                // its tune (minute offsets baked into the method, e.g.
                // Sihat Kemenag's 0,-3,3,2,3,4 from the original) on
                // top of the user's own per-prayer corrections.
                // Maghrib is sunset (+0 min), Isha is angle-based,
                // no high-latitude adjustment.
                val method = CalculationMethods.forKey(prefs.methodPreset)
                val fajr = if (method.key == "custom") prefs.fajrAngle.toDouble() else method.fajrAngle
                val isha = if (method.key == "custom") prefs.ishaAngle.toDouble() else method.ishaAngle
                createCalculator(
                    CalcParams(
                        fajr, isha, asrFactor, 0, 0.833, "time", 0, "angle", "none",
                        offsets[0] + method.tune[0], offsets[1] + method.tune[1],
                        offsets[2] + method.tune[2], offsets[3] + method.tune[3],
                        offsets[4] + method.tune[4], offsets[5] + method.tune[5]
                    )
                )
            } else {
                // Advanced: the user's own values, as shown in Settings.
                createCalculator(
                    CalcParams(
                        prefs.fajrAngle.toDouble(), prefs.ishaAngle.toDouble(), asrFactor,
                        prefs.maghribMinutes, prefs.maghribAngle.toDouble(), prefs.maghribMode,
                        prefs.ishaMinutes, prefs.ishaMode, prefs.highLat,
                        offsets[0], offsets[1], offsets[2], offsets[3], offsets[4], offsets[5]
                    )
                )
            }
        }
    }
}
