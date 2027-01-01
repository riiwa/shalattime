package riiwa.shalattime.app.data

import android.content.Context
import java.io.File
import java.util.Calendar
import java.util.TimeZone

/**
 * Custom timetable file (0.0.6, original-apk fidelity).
 *
 * The original's Location dialog offers two paths: "Search location"
 * and "Use timetable file". The file is a user-supplied CSV (the
 * original's community format, from its custom-timetable page): one
 * row per day, `date,fajr,sunrise,dhuhr,asr,maghrib,isha` where the
 * date is `d/M/yyyy` (the original's `ParseUtils.GetDateInList`
 * reads the date separator from the first row) and times are
 * `HH:mm`. Imsak is derived as Fajr − 10 min and Duha as
 * sunrise + offset, exactly like the original's `rowToMilis`.
 *
 * Semantics, matching the original (`SolatData.GetCustomFileTimes` /
 * `CheckFileTimes` + `KEY_USE_FILE` default true):
 * - file times win over the offline calculation when "use file time"
 *   is on and the file has a row for the day;
 * - when the file is missing, empty, or has no row for the day, the
 *   calculation is used — never an empty screen;
 * - the file only overrides times. Location (coords, qibla, mosque
 *   search) still comes from the selected city, and the label is the
 *   name the user typed when picking the file.
 * The file lives in internal storage as `timetable.csv`, like the
 * original's `getDir("user", 0)/timetable.csv`.
 */
object TimetableFile {
    const val FILE_NAME = "timetable.csv"

    data class Row(
        val year: Int, val month: Int, val day: Int,
        val fajrMin: Int, val sunriseMin: Int, val dhuhrMin: Int,
        val asrMin: Int, val maghribMin: Int, val ishaMin: Int
    )

    /** Parse the CSV; skips the header and any malformed row. */
    fun parseCsv(text: String): List<Row> {
        val rows = mutableListOf<Row>()
        for (raw in text.lines()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            val cols = line.split(",").map { it.trim() }
            if (cols.size < 7) continue
            val date = parseDate(cols[0]) ?: continue
            val mins = (1..6).map { parseTimeMin(cols[it]) }
            if (mins.any { it == null }) continue
            rows += Row(
                date.first, date.second, date.third,
                mins[0]!!, mins[1]!!, mins[2]!!, mins[3]!!, mins[4]!!, mins[5]!!
            )
        }
        return rows
    }

    /** `d/M/yyyy` (any single-char separator) or ISO `yyyy-MM-dd`. */
    fun parseDate(s: String): Triple<Int, Int, Int>? {
        val iso = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})$""").matchEntire(s)
        if (iso != null) {
            val (y, m, d) = iso.destructured
            return Triple(y.toInt(), m.toInt(), d.toInt())
        }
        val sep = s.firstOrNull { !it.isDigit() } ?: return null
        val parts = s.split(sep)
        if (parts.size != 3) return null
        val d = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val y = parts[2].toIntOrNull() ?: return null
        if (d !in 1..31 || m !in 1..12 || y < 1900) return null
        return Triple(y, m, d)
    }

    /** `HH:mm` (seconds, if present, are ignored). Null when malformed. */
    fun parseTimeMin(s: String): Int? {
        val parts = s.split(":")
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun findRow(rows: List<Row>, year: Int, month: Int, day: Int): Row? =
        rows.firstOrNull { it.year == year && it.month == month && it.day == day }

    /** Build a [DayTimes] from a file row (Imsak = Fajr − 10 min). */
    fun toDayTimes(row: Row, duhaOffsetMin: Int, tzId: String, date: Calendar, showJumuah: Boolean = false): DayTimes {
        val base = Calendar.getInstance(TimeZone.getTimeZone(tzId)).apply {
            set(row.year, row.month - 1, row.day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        fun at(min: Int): Long {
            val c = base.clone() as Calendar
            c.set(Calendar.HOUR_OF_DAY, min / 60)
            c.set(Calendar.MINUTE, min % 60)
            return c.timeInMillis
        }
        val fajr = at(row.fajrMin)
        val sunrise = at(row.sunriseMin)
        return DayTimes(
            fajr = fajr, sunrise = sunrise,
            duha = sunrise + duhaOffsetMin * 60_000L,
            dhuhr = at(row.dhuhrMin), asr = at(row.asrMin),
            maghrib = at(row.maghribMin), isha = at(row.ishaMin),
            isFriday = date.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY,
            showJumuah = showJumuah
        )
    }

    fun load(context: Context): List<Row>? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return null
        return try {
            parseCsv(file.readText()).ifEmpty { null }
        } catch (e: Exception) {
            null
        }
    }

    fun save(context: Context, text: String) {
        File(context.filesDir, FILE_NAME).writeText(text)
    }

    fun delete(context: Context) {
        File(context.filesDir, FILE_NAME).delete()
    }

    fun exists(context: Context): Boolean = File(context.filesDir, FILE_NAME).exists()
}
