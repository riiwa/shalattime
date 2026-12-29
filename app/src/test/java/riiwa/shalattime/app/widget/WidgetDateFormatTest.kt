package riiwa.shalattime.app.widget

import org.junit.Assert.*
import org.junit.Test
import riiwa.shalattime.app.engine.HijriDate
import java.util.Calendar
import java.util.TimeZone

class WidgetDateFormatTest {

    private val hijri = HijriDate.Hijri(1448, 7, 19) // Rajab 19, 1448
    private val gregorian = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
        set(2026, Calendar.DECEMBER, 29, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
    } // Tuesday 29 December 2026

    @Test
    fun `format 0 is the reference screenshot format`() {
        assertEquals("Rajab 19, 1448", WidgetDateFormat.format(hijri, gregorian, 0, false))
    }

    @Test
    fun `format 1 is weekday plus Hijri`() {
        assertEquals("Tue, Rajab 19, 1448", WidgetDateFormat.format(hijri, gregorian, 1, false))
    }

    @Test
    fun `format 2 is full Gregorian`() {
        assertEquals("29 December 2026", WidgetDateFormat.format(hijri, gregorian, 2, false))
    }

    @Test
    fun `format 3 is weekday plus full Gregorian`() {
        assertEquals("Tuesday, 29 December 2026", WidgetDateFormat.format(hijri, gregorian, 3, false))
    }

    @Test
    fun `format 4 is short Gregorian plus Hijri`() {
        assertEquals("29 Dec | Rajab 19, 1448", WidgetDateFormat.format(hijri, gregorian, 4, false))
    }

    @Test
    fun `format 5 is short weekday plus Hijri`() {
        assertEquals("Tue, 29 Dec | Rajab 19, 1448", WidgetDateFormat.format(hijri, gregorian, 5, false))
    }

    @Test
    fun `Indonesian month names are used when requested`() {
        assertEquals("29 Desember 2026", WidgetDateFormat.format(hijri, gregorian, 2, true))
        assertEquals("Rajab 19, 1448", WidgetDateFormat.format(hijri, gregorian, 0, true))
    }

    @Test
    fun `out of range format clamps to the nearest valid format`() {
        // coerceIn(0, 5): -1 → 0 (Hijri only), 9 → 5 (short weekday + Hijri).
        assertEquals("Rajab 19, 1448", WidgetDateFormat.format(hijri, gregorian, -1, false))
        assertEquals("Tue, 29 Dec | Rajab 19, 1448", WidgetDateFormat.format(hijri, gregorian, 9, false))
    }
}
