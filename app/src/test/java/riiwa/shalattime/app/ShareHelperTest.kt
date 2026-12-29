package riiwa.shalattime.app

import org.junit.Assert.*
import org.junit.Test

class ShareHelperTest {

    @Test
    fun `one prayer with countdown matches the original format`() {
        assertEquals(
            "Subuh 04:15 @ Jakarta. in 2h 15m.",
            ShareHelper.prayerText("Subuh", "04:15", "Jakarta", "in 2h 15m")
        )
    }

    @Test
    fun `one prayer without countdown has no trailing countdown`() {
        assertEquals("Subuh 04:15 @ Jakarta.", ShareHelper.prayerText("Subuh", "04:15", "Jakarta", null))
    }

    @Test
    fun `full day lists title hijri location then one line per prayer`() {
        val text = ShareHelper.dayText(
            "Jadwal Shalat — Jakarta", "Rajab 19, 1448", "Jakarta",
            listOf("Subuh" to "04:15", "Zuhur" to "11:55", "Magrib" to "18:09")
        )
        assertEquals(
            "Jadwal Shalat — Jakarta\nRajab 19, 1448\nJakarta\nSubuh 04:15\nZuhur 11:55\nMagrib 18:09",
            text
        )
    }

    @Test
    fun `full day without hijri skips that line`() {
        val text = ShareHelper.dayText("T", "", "Jakarta", listOf("Subuh" to "04:15"))
        assertEquals("T\nJakarta\nSubuh 04:15", text)
    }
}
