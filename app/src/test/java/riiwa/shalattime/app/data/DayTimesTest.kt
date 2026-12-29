package riiwa.shalattime.app.data

import org.junit.Assert.*
import org.junit.Test

class DayTimesTest {

    // Times as ms after midnight: Imsak 04:05, Fajr 04:15, Sunrise 05:41,
    // Duha 06:01, Dhuhr 11:55, Asr 15:22, Maghrib 18:09, Isha 19:26.
    private fun t(h: Int, m: Int) = (h * 3600 + m * 60) * 1000L
    private val day = DayTimes(
        fajr = t(4, 15), sunrise = t(5, 41), duha = t(6, 1), dhuhr = t(11, 55),
        asr = t(15, 22), maghrib = t(18, 9), isha = t(19, 26)
    )

    @Test
    fun `imsak defaults to ten minutes before Fajr`() {
        assertEquals(t(4, 5), day.imsak)
    }

    @Test
    fun `main list has eight rows starting with Imsak`() {
        val rows = day.list()
        assertEquals(8, rows.size)
        assertEquals(Prayer.IMSAK, rows[0].prayer)
        assertEquals(Prayer.FAJR, rows[1].prayer)
        assertEquals(Prayer.DHUHR, rows[4].prayer)
        assertEquals(Prayer.ISHA, rows[7].prayer)
    }

    @Test
    fun `Friday swaps Dhuhr for Jumuah in both lists`() {
        val friday = day.copy(isFriday = true)
        assertEquals(Prayer.JUMUAH, friday.list()[4].prayer)
        assertEquals(Prayer.JUMUAH, friday.stripList()[3].prayer)
        assertEquals(Prayer.DHUHR, day.stripList()[3].prayer)
    }

    @Test
    fun `strip list has the fixed seven columns without Imsak`() {
        val rows = day.stripList()
        assertEquals(7, rows.size)
        assertEquals(Prayer.FAJR, rows[0].prayer)
        assertEquals(Prayer.SUNRISE, rows[1].prayer)
        assertEquals(Prayer.DUHA, rows[2].prayer)
        assertEquals(Prayer.MAGHRIB, rows[5].prayer)
        assertEquals(Prayer.ISHA, rows[6].prayer)
    }

    @Test
    fun `nextIndex wraps to Fajr after Isha`() {
        assertEquals(2, day.nextIndex(t(5, 0))) // next is Sunrise (index 2)
        assertEquals(4, day.nextIndex(t(10, 0))) // next is Dhuhr
        assertEquals(0, day.nextIndex(t(21, 0))) // after Isha → Fajr
    }
}
