package riiwa.shalattime.app.engine

import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/**
 * "Update Hijri date at Maghrib" toggle (0.0.7): the same instant in
 * the evening must land on the next Hijri day with the toggle ON and
 * the current day with it OFF. Unit tests run with SDK_INT = 0, so the
 * tabular path is used — the assertions are relative (ON = next day
 * of OFF), never an absolute date.
 */
class HijriDateTest {

    private val tz = TimeZone.getTimeZone("Asia/Jakarta")

    private fun millis(day: Int, h: Int, m: Int): Long =
        Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, day, h, m, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun `rollover ON at 20_00 gives the next Hijri day, OFF gives the current day`() {
        val now = millis(29, 20, 0) // after Maghrib 18:09, before midnight
        val maghrib = millis(29, 18, 9)
        val off = HijriDate.forMoment(now, "Asia/Jakarta", maghrib, 0, rolloverAtMaghrib = false)
        val on = HijriDate.forMoment(now, "Asia/Jakarta", maghrib, 0, rolloverAtMaghrib = true)
        assertEquals(HijriDate.nextDay(off), on)
    }

    @Test
    fun `before Maghrib the toggle makes no difference`() {
        val now = millis(29, 12, 0)
        val maghrib = millis(29, 18, 9)
        assertEquals(
            HijriDate.forMoment(now, "Asia/Jakarta", maghrib, 0, rolloverAtMaghrib = false),
            HijriDate.forMoment(now, "Asia/Jakarta", maghrib, 0, rolloverAtMaghrib = true)
        )
    }

    @Test
    fun `after midnight both agree again`() {
        // 01:00 on Dec 30, against Dec 30's Maghrib (not yet reached).
        val now = millis(30, 1, 0)
        val maghrib = millis(30, 18, 9)
        assertEquals(
            HijriDate.forMoment(now, "Asia/Jakarta", maghrib, 0, rolloverAtMaghrib = false),
            HijriDate.forMoment(now, "Asia/Jakarta", maghrib, 0, rolloverAtMaghrib = true)
        )
    }

    @Test
    fun `the Hijri shift still applies on top of either rollover rule`() {
        val now = millis(29, 20, 0)
        val maghrib = millis(29, 18, 9)
        val offShifted = HijriDate.forMoment(now, "Asia/Jakarta", maghrib, 1, rolloverAtMaghrib = false)
        val onShifted = HijriDate.forMoment(now, "Asia/Jakarta", maghrib, 1, rolloverAtMaghrib = true)
        assertEquals(HijriDate.nextDay(offShifted), onShifted)
        val off = HijriDate.forMoment(now, "Asia/Jakarta", maghrib, 0, rolloverAtMaghrib = false)
        assertEquals(HijriDate.nextDay(off), offShifted)
    }

    @Test
    fun `displayHijri follows the toggle for the online path too`() {
        val now = millis(29, 20, 0)
        val maghrib = millis(29, 18, 9)
        val online = HijriDate.forMoment(now, "Asia/Jakarta", maghrib, 0, rolloverAtMaghrib = false)
        val off = HijriDate.displayHijri(now, "Asia/Jakarta", maghrib, 0, online, true, rolloverAtMaghrib = false)
        val on = HijriDate.displayHijri(now, "Asia/Jakarta", maghrib, 0, online, true, rolloverAtMaghrib = true)
        assertNotEquals(off, on)
        assertEquals(
            HijriDate.format(HijriDate.nextDay(online), true), on
        )
    }
}
