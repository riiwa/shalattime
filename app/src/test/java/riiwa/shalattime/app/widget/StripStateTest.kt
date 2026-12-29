package riiwa.shalattime.app.widget

import org.junit.Assert.*
import org.junit.Test

class StripStateTest {

    // Times: Fajr 04:15, Sunrise 05:41, Duha 06:01, Dhuhr 11:55,
    // Asr 15:22, Maghrib 18:09, Isha 19:26 (ms after midnight).
    private fun t(h: Int, m: Int) = (h * 3600 + m * 60) * 1000L
    private val times = listOf(
        t(4, 15), t(5, 41), t(6, 1), t(11, 55), t(15, 22), t(18, 9), t(19, 26)
    )

    @Test
    fun `midday highlights the current prayer (Dhuhr) and next is Asr`() {
        val r = StripState.compute(times, t(12, 30))
        assertEquals(3, r.highlightIndex)
        assertEquals(4, r.nextIndex)
        assertEquals(StripState.Cell.PASSED, r.cells[0]) // Fajr
        assertEquals(StripState.Cell.PASSED, r.cells[1]) // Sunrise
        assertEquals(StripState.Cell.PASSED, r.cells[2]) // Duha
        assertEquals(StripState.Cell.HIGHLIGHT, r.cells[3]) // Dhuhr (current)
        assertEquals(StripState.Cell.UPCOMING, r.cells[4]) // Asr (next)
        assertEquals(StripState.Cell.UPCOMING, r.cells[6]) // Isha
    }

    @Test
    fun `before Fajr the highlight sits on Fajr with nothing passed`() {
        val r = StripState.compute(times, t(3, 0))
        assertEquals(0, r.highlightIndex)
        assertEquals(0, r.nextIndex)
        assertTrue(r.cells.all { it != StripState.Cell.PASSED })
        assertEquals(StripState.Cell.HIGHLIGHT, r.cells[0])
    }

    @Test
    fun `after Isha the highlight stays on Isha and next wraps to Fajr`() {
        val r = StripState.compute(times, t(21, 0))
        assertEquals(6, r.highlightIndex)
        assertEquals(0, r.nextIndex)
        assertEquals(StripState.Cell.HIGHLIGHT, r.cells[6])
        assertTrue(r.cells.subList(0, 6).all { it == StripState.Cell.PASSED })
    }

    @Test
    fun `at the exact prayer moment that prayer becomes current`() {
        val r = StripState.compute(times, t(11, 55))
        assertEquals(3, r.highlightIndex)
        assertEquals(4, r.nextIndex)
        assertEquals(StripState.Cell.HIGHLIGHT, r.cells[3])
        assertEquals(StripState.Cell.UPCOMING, r.cells[4])
    }

    @Test
    fun `next is fard-only - Sunrise and Duha are never next`() {
        // 05:00 (after Fajr, before Sunrise) → Dhuhr, not Sunrise.
        assertEquals(3, StripState.compute(times, t(5, 0)).nextIndex)
        // 05:50 (after Sunrise, before Duha) → Dhuhr, not Duha.
        assertEquals(3, StripState.compute(times, t(5, 50)).nextIndex)
        // Just after Fajr → Dhuhr.
        assertEquals(3, StripState.compute(times, t(4, 16)).nextIndex)
        // After Maghrib → Isha.
        assertEquals(6, StripState.compute(times, t(18, 30)).nextIndex)
    }

    @Test
    fun `highlightNext after Fajr moves the highlight to Dhuhr`() {
        val r = StripState.compute(times, t(5, 0), highlightNext = true)
        assertEquals(3, r.highlightIndex) // Dhuhr (next), not Sunrise (current window)
        assertEquals(3, r.nextIndex)
    }

    @Test
    fun `highlightNext moves the highlight to the next prayer`() {
        val r = StripState.compute(times, t(12, 30), highlightNext = true)
        assertEquals(4, r.highlightIndex) // Asr (next), not Dhuhr (current)
        assertEquals(4, r.nextIndex)
        assertEquals(StripState.Cell.HIGHLIGHT, r.cells[4])
        assertEquals(StripState.Cell.PASSED, r.cells[3]) // Dhuhr now passed
    }

    @Test
    fun `highlightNext after Isha wraps the highlight to Fajr`() {
        val r = StripState.compute(times, t(21, 0), highlightNext = true)
        assertEquals(0, r.highlightIndex)
        assertEquals(0, r.nextIndex)
        assertEquals(StripState.Cell.HIGHLIGHT, r.cells[0])
    }
}
