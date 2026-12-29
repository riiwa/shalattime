package riiwa.shalattime.app.engine

import android.os.Build
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Hijri (Islamic) calendar conversion.
 *
 * API 26+: java.time.chrono.HijrahDate (Umm al-Qura) — verified exact
 * against Aladhan (HJCoSA) on 6 dates (2026-01-01, 2026-02-19,
 * 2026-03-20, 2026-06-15, 2026-12-29, 2027-01-01). The brief's
 * "29 Dec 2026 = 10 Rajab 1447" was wrong; the true date is 20 Rajab 1448.
 *
 * API 21-25: tabular (Kuwaiti) algorithm — within 1 day of Umm al-Qura
 * on the same test dates. Never invent a date: both paths are real math.
 */
object HijriDate {

    data class Hijri(val year: Int, val month: Int, val day: Int)

    private val MONTHS_EN = arrayOf(
        "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani",
        "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Shaban",
        "Ramadan", "Shawwal", "Dhu al-Qadah", "Dhu al-Hijjah"
    )
    private val MONTHS_ID = arrayOf(
        "Muharram", "Safar", "Rabiulawal", "Rabiulakhir",
        "Jumadilawal", "Jumadilakhir", "Rajab", "Syaban",
        "Ramadan", "Syawal", "Zulkaidah", "Zulhijah"
    )

    fun monthName(month: Int, indonesian: Boolean): String {
        val names = if (indonesian) MONTHS_ID else MONTHS_EN
        return if (month in 1..12) names[month - 1] else month.toString()
    }

    /** "20 Rajab 1448 H" */
    fun format(h: Hijri, indonesian: Boolean): String =
        "${h.day} ${monthName(h.month, indonesian)} ${h.year} H"

    /** Hijri date for a Gregorian date (Calendar in any timezone). */
    fun fromGregorian(cal: Calendar): Hijri {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return if (Build.VERSION.SDK_INT >= 26) {
            val h = HijrahDate.from(LocalDate.of(y, m, d))
            Hijri(h.get(ChronoField.YEAR), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.DAY_OF_MONTH))
        } else {
            tabularFromGregorian(y, m, d)
        }
    }

    /**
     * Hijri date for a moment in time, with the maghrib day-start rule
     * (al-azan-compose): after today's Maghrib the Hijri day has flipped,
     * so the date is tomorrow's. [shift] is the user's ±1 day adjustment.
     * [rolloverAtMaghrib] is the 0.0.7 toggle (default ON, the original's
     * General setting): when OFF the day flips at midnight instead.
     * The result is a calculated civil date (±1 day vs Kemenag rukyat).
     */
    fun forMoment(
        nowMillis: Long, tzId: String, maghribMillis: Long, shift: Int = 0,
        rolloverAtMaghrib: Boolean = true
    ): Hijri {
        val tz = TimeZone.getTimeZone(tzId)
        val cal = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            if (rolloverAtMaghrib && nowMillis >= maghribMillis) add(Calendar.DAY_OF_MONTH, 1)
            if (shift != 0) add(Calendar.DAY_OF_MONTH, shift)
        }
        return fromGregorian(cal)
    }

    /** Next Hijri day, handling month/year rollover. */
    fun nextDay(h: Hijri): Hijri {
        return if (h.day < monthLength(h.year, h.month)) {
            h.copy(day = h.day + 1)
        } else if (h.month < 12) {
            Hijri(h.year, h.month + 1, 1)
        } else {
            Hijri(h.year + 1, 1, 1)
        }
    }

    /** Shift a Hijri date by a number of days (via Gregorian round-trip). */
    fun shiftDays(h: Hijri, days: Int): Hijri {
        if (days == 0) return h
        val (y, m, d) = toGregorian(h)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(y, m - 1, d, 0, 0, 0); set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, days)
        }
        return fromGregorian(cal)
    }

    /**
     * The Hijri date to DISPLAY for a moment: online value when available
     * (Aladhan cross-check), else the local calculation; the maghrib
     * day-start rule and the user's ±1 day shift apply to both.
     * [rolloverAtMaghrib] OFF means the day flips at midnight instead.
     */
    fun displayHijri(
        nowMillis: Long, tzId: String, maghribMillis: Long,
        shift: Int, online: Hijri?, indonesian: Boolean,
        rolloverAtMaghrib: Boolean = true
    ): String {
        val h = if (online != null) {
            var base = online
            if (rolloverAtMaghrib && nowMillis >= maghribMillis) base = nextDay(base)
            shiftDays(base, shift)
        } else {
            forMoment(nowMillis, tzId, maghribMillis, shift, rolloverAtMaghrib)
        }
        return format(h, indonesian)
    }

    /** Gregorian date of a Hijri date. */
    fun toGregorian(h: Hijri): Triple<Int, Int, Int> {
        return if (Build.VERSION.SDK_INT >= 26) {
            val d = LocalDate.ofEpochDay(HijrahDate.of(h.year, h.month, h.day).toEpochDay())
            Triple(d.year, d.monthValue, d.dayOfMonth)
        } else {
            jdToGregorian(islamicToJd(h.year, h.month, h.day))
        }
    }

    /** Length of a Hijri month (29 or 30). */
    fun monthLength(year: Int, month: Int): Int {
        val first = toGregorian(Hijri(year, month, 1))
        val nextMonth = if (month == 12) Hijri(year + 1, 1, 1) else Hijri(year, month + 1, 1)
        val next = toGregorian(nextMonth)
        val c1 = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(first.first, first.second - 1, first.third, 0, 0, 0); set(Calendar.MILLISECOND, 0)
        }
        val c2 = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(next.first, next.second - 1, next.third, 0, 0, 0); set(Calendar.MILLISECOND, 0)
        }
        return ((c2.timeInMillis - c1.timeInMillis) / 86400000L).toInt()
    }

    // ---- Tabular (Kuwaiti) fallback for API 21-25 ----

    private fun islamicToJd(y: Int, m: Int, d: Int): Double =
        d + ceil(29.5 * (m - 1)) + (y - 1) * 354 + floor((3 + 11.0 * y) / 30) + 1948439.5 - 1

    private fun gregorianToJd(y: Int, m: Int, d: Int): Double {
        val a = (14 - m) / 12
        val yy = y + 4800 - a
        val mm = m + 12 * a - 3
        return (d + (153 * mm + 2) / 5 + 365 * yy + yy / 4 - yy / 100 + yy / 400 - 32045).toDouble()
    }

    private fun tabularFromGregorian(y: Int, m: Int, d: Int): Hijri {
        val jd = gregorianToJd(y, m, d)
        val j = floor(jd) + 0.5
        val year = floor((30 * (j - 1948439.5) + 10646) / 10631).toInt()
        val month = minOf(12, ceil((j - (29 + islamicToJd(year, 1, 1))) / 29.5).toInt() + 1)
        val day = (j - islamicToJd(year, month, 1) + 1).toInt()
        return Hijri(year, month, day)
    }

    /** Fliegel & Van Flandern inverse: JD -> Gregorian (y, m, d). */
    private fun jdToGregorian(jd: Double): Triple<Int, Int, Int> {
        val l = floor(jd + 0.5).toLong() + 68569
        val n = 4 * l / 146097
        val l2 = l - (146097 * n + 3) / 4
        val i = 4000 * (l2 + 1) / 1461001
        val l3 = l2 - 1461 * i / 4 + 31
        val j = 80 * l3 / 2447
        val day = (l3 - 2447 * j / 80).toInt()
        val l4 = j / 11
        val month = (j + 2 - 12 * l4).toInt()
        val year = (100 * (n - 49) + i + l4).toInt()
        return Triple(year, month, day)
    }
}
