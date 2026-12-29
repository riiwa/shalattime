package riiwa.shalattime.app.data

import org.junit.Assert.*
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Custom timetable CSV (0.0.6, original-apk fidelity).
 * Format: `date,fajr,sunrise,dhuhr,asr,maghrib,isha`, date `d/M/yyyy`,
 * times `HH:mm` — the original's community timetable-file format.
 */
class TimetableFileTest {

    private val csv = """
        date,fajr,sunrise,dhuhr,asr,maghrib,isha
        29/12/2026,04:15,05:41,11:55,15:22,18:09,19:26
        30/12/2026,04:16,05:42,11:56,15:23,18:10,19:27
        bad,row,here
        31/12/2026,04:17,05:43,11:56,15:23,18:10,19:27
        01/01/2027,25:00,05:44,11:57,15:24,18:11,19:28
    """.trimIndent()

    @Test
    fun `parse skips header and bad rows`() {
        val rows = TimetableFile.parseCsv(csv)
        assertEquals(3, rows.size)
        assertEquals(29, rows[0].day)
        assertEquals(12, rows[0].month)
        assertEquals(2026, rows[0].year)
        assertEquals(4 * 60 + 15, rows[0].fajrMin)
        assertEquals(19 * 60 + 26, rows[0].ishaMin)
    }

    @Test
    fun `parse accepts ISO dates too`() {
        val rows = TimetableFile.parseCsv("2026-12-29,04:15,05:41,11:55,15:22,18:09,19:26")
        assertEquals(1, rows.size)
        assertEquals(2026, rows[0].year)
        assertEquals(29, rows[0].day)
    }

    @Test
    fun `findRow hits and misses`() {
        val rows = TimetableFile.parseCsv(csv)
        assertNotNull(TimetableFile.findRow(rows, 2026, 12, 30))
        assertNull(TimetableFile.findRow(rows, 2026, 12, 28))
        assertNull(TimetableFile.findRow(rows, 2027, 1, 1))
    }

    @Test
    fun `time parsing rejects out of range`() {
        assertEquals(4 * 60 + 5, TimetableFile.parseTimeMin("4:05"))
        assertNull(TimetableFile.parseTimeMin("24:00"))
        assertNull(TimetableFile.parseTimeMin("04:60"))
        assertNull(TimetableFile.parseTimeMin("nope"))
    }

    @Test
    fun `toDayTimes derives imsak and duha`() {
        val rows = TimetableFile.parseCsv(csv)
        val tz = TimeZone.getTimeZone("Asia/Jakarta")
        val date = Calendar.getInstance(tz).apply { set(2026, Calendar.DECEMBER, 29, 0, 0, 0) }
        val times = TimetableFile.toDayTimes(rows[0], 20, "Asia/Jakarta", date)
        val fmt = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = tz }
        assertEquals("04:15", fmt.format(times.fajr))
        assertEquals("04:05", fmt.format(times.imsak)) // Fajr - 10 min
        assertEquals("05:41", fmt.format(times.sunrise))
        assertEquals("06:01", fmt.format(times.duha)) // sunrise + 20
        assertEquals("11:55", fmt.format(times.dhuhr))
        assertEquals("19:26", fmt.format(times.isha))
        assertFalse(times.isFriday)
        // Friday 2027-01-01 is a Friday.
        val friday = Calendar.getInstance(tz).apply { set(2027, Calendar.JANUARY, 1, 0, 0, 0) }
        val row = TimetableFile.Row(2027, 1, 1, 280, 344, 717, 924, 1091, 1168)
        assertTrue(TimetableFile.toDayTimes(row, 20, "Asia/Jakarta", friday).isFriday)
    }
}
