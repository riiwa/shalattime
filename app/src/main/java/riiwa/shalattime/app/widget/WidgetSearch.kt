package riiwa.shalattime.app.widget

/**
 * Widget-options search matching (0.0.9). Pure, unit-testable: the
 * activity collects each section's visible text as one haystack and
 * calls [matches] per section (same pattern as the Settings search
 * in 0.0.7 — filter by title/subtitle, case-insensitive).
 */
object WidgetSearch {

    /** True when [query] is blank or appears in [haystack] (case-insensitive). */
    fun matches(haystack: String, query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return haystack.lowercase().contains(q)
    }

    /** True when any haystack in the section matches the query. */
    fun sectionMatches(haystacks: List<String>, query: String): Boolean =
        haystacks.any { matches(it, query) }
}
