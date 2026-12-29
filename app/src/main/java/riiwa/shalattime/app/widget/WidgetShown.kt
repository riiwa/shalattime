package riiwa.shalattime.app.widget

import riiwa.shalattime.app.data.Prayer

/**
 * "Widget to display" (0.0.7): which prayers get a column on the strip
 * widget. Pure logic (no Android dependencies) so it is unit-testable.
 *
 * Defaults match the original's dialog: everything checked EXCEPT
 * Imsak. Imsak has no strip column (the strip's 7 columns start at
 * Fajr), so unchecking it is a no-op on the strip — but the choice is
 * still stored, and the dialog shows it. Jumuah is its own entry: on
 * Friday the strip column IS Jumuah, so unchecking Jumat hides the
 * Friday column while Zuhur controls the other days.
 *
 * Display only: hiding a prayer never changes the next-prayer rule
 * (still fard-only) — the highlight simply has no column to land on
 * when the next/current prayer is hidden.
 */
object WidgetShown {

    /** Dialog order: the 9 prayers, Imsak first like the original. */
    val ALL: List<Prayer> = listOf(
        Prayer.IMSAK, Prayer.FAJR, Prayer.SUNRISE, Prayer.DUHA, Prayer.DHUHR,
        Prayer.JUMUAH, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA
    )

    /** Everything except Imsak — the original's defaults. */
    val DEFAULTS: Set<Prayer> = ALL.filter { it != Prayer.IMSAK }.toSet()

    fun parse(csv: String?): Set<Prayer> {
        if (csv.isNullOrBlank()) return DEFAULTS
        val parsed = csv.split(",").mapNotNull { token ->
            runCatching { Prayer.valueOf(token.trim()) }.getOrNull()
        }.toSet()
        return if (parsed.isEmpty()) DEFAULTS else parsed
    }

    fun toCsv(set: Set<Prayer>): String =
        ALL.filter { it in set }.joinToString(",") { it.name }
}
