package riiwa.shalattime.app.widget

import org.junit.Assert.*
import org.junit.Test
import riiwa.shalattime.app.data.Prayer

/** "Widget to display" (0.0.7): the shown-prayer set. */
class WidgetShownTest {

    @Test
    fun `defaults are everything except Imsak, like the original`() {
        assertEquals(
            setOf(
                Prayer.FAJR, Prayer.SUNRISE, Prayer.DUHA, Prayer.DHUHR,
                Prayer.JUMUAH, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA
            ),
            WidgetShown.DEFAULTS
        )
        assertFalse(Prayer.IMSAK in WidgetShown.DEFAULTS)
    }

    @Test
    fun `parse and toCsv round-trip in stable dialog order`() {
        val set = setOf(Prayer.ISHA, Prayer.FAJR, Prayer.DUHA)
        assertEquals("FAJR,DUHA,ISHA", WidgetShown.toCsv(set))
        assertEquals(set, WidgetShown.parse(WidgetShown.toCsv(set)))
        assertEquals(WidgetShown.DEFAULTS, WidgetShown.parse(WidgetShown.toCsv(WidgetShown.DEFAULTS)))
        // Unknown names are skipped; blank falls back to the defaults.
        assertEquals(setOf(Prayer.FAJR), WidgetShown.parse("FAJR,BOGUS"))
        assertEquals(WidgetShown.DEFAULTS, WidgetShown.parse(null))
        assertEquals(WidgetShown.DEFAULTS, WidgetShown.parse(""))
    }

    @Test
    fun `hiding a prayer removes it from the shown set only`() {
        val reduced = WidgetShown.DEFAULTS - Prayer.DUHA - Prayer.SUNRISE
        assertFalse(Prayer.DUHA in reduced)
        assertFalse(Prayer.SUNRISE in reduced)
        assertTrue(Prayer.FAJR in reduced)
        assertTrue(Prayer.DHUHR in reduced)
        assertTrue(Prayer.MAGHRIB in reduced)
        // The next-prayer rule does not read this set: it is display
        // only (see DayTimesTest / StripStateTest for the fard rule).
        assertEquals(6, reduced.size)
    }

    @Test
    fun `Jumuah and Dhuhr are separate entries`() {
        val fridayOnly = WidgetShown.DEFAULTS - Prayer.DHUHR
        assertTrue(Prayer.JUMUAH in fridayOnly)
        assertFalse(Prayer.DHUHR in fridayOnly)
    }
}
