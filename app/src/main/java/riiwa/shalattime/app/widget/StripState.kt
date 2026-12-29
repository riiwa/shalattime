package riiwa.shalattime.app.widget

/**
 * Pure strip-widget state computation (no Android dependencies, so it
 * is unit-testable): given today's prayer times and "now", which cell
 * is the CURRENT prayer (highlight), which have passed, and which are
 * still upcoming — plus which time is next (for the refresh alarm).
 *
 * Highlight semantics follow the reference screenshot: the highlight is
 * the prayer window we are IN (the most recent prayer whose time has
 * started), not the next one. Before Fajr the highlight sits on Fajr
 * (the upcoming one); after Isha it stays on Isha until midnight.
 * nextIndex is the first future prayer (DayTimes.nextIndex's rule, with
 * the same wrap to Fajr after Isha) and drives the exact refresh alarm.
 * With highlightNext (the original's `hlg_next` option) the highlight
 * sits on the NEXT prayer instead of the current one.
 */
object StripState {

    enum class Cell { HIGHLIGHT, PASSED, UPCOMING }

    data class Result(val highlightIndex: Int, val nextIndex: Int, val cells: List<Cell>)

    fun compute(times: List<Long>, now: Long, highlightNext: Boolean = false): Result {
        val next = times.indexOfFirst { it > now }.let { if (it == -1) 0 else it }
        // Last prayer whose time has started (<= now); before Fajr, 0.
        // With highlightNext, the highlight is the next prayer instead.
        val highlight = if (highlightNext) next
        else times.indexOfLast { it <= now }.let { if (it == -1) 0 else it }
        val cells = times.mapIndexed { i, t ->
            when {
                i == highlight -> Cell.HIGHLIGHT
                t < now -> Cell.PASSED
                else -> Cell.UPCOMING
            }
        }
        return Result(highlight, next, cells)
    }

    /** Whether a prayer column is shown (Terbit/Duha are toggleable). */
    fun isVisible(prayerIndex: Int, showSunrise: Boolean, showDuha: Boolean): Boolean =
        when (prayerIndex) {
            1 -> showSunrise // Sunrise
            2 -> showDuha // Duha
            else -> true
        }
}
