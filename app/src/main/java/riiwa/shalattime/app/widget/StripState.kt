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
 * nextIndex is the first future FARD prayer (0.0.7, same rule as
 * [DayTimes.nextIndex]): in the 7-column strip list the fard indices
 * are 0 (Fajr), 3 (Dhuhr/Jumuah), 4 (Asr), 5 (Maghrib), 6 (Isha) —
 * Sunrise/Duha are never the next prayer, and after Isha it wraps to
 * Fajr. It drives the exact refresh alarm, so the widget/notification
 * only refresh at fard transitions. The highlight stays the current
 * prayer window (most recent prayer started), which can be Sunrise or
 * Duha — only the next-prayer determination changed.
 *
 * Column visibility is NOT decided here: the strip builder hides
 * columns not in [WidgetShown] (Prefs.widgetShownPrayers) by setting
 * them GONE, so the remaining columns re-lay out with no dead gaps.
 * The highlight/next indices are still computed over the full 7-list
 * — a hidden next prayer simply has no column for the box to land on.
 */
object StripState {

    enum class Cell { HIGHLIGHT, PASSED, UPCOMING }

    data class Result(val highlightIndex: Int, val nextIndex: Int, val cells: List<Cell>)

    /** Fard indices in the 7-column strip list. */
    private val FARD_STRIP = listOf(0, 3, 4, 5, 6)

    fun compute(times: List<Long>, now: Long, highlightNext: Boolean = false): Result {
        val next = FARD_STRIP.indexOfFirst { times[it] > now }
            .let { if (it == -1) 0 else FARD_STRIP[it] }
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
}
