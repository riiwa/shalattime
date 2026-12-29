package riiwa.shalattime.app.widget

import riiwa.shalattime.app.engine.HijriDate
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Widget header date formats (0.0.3, original `date_format` option).
 * Pure Kotlin + java.util, unit-testable. Format 0 is the reference
 * screenshot's format: "Rajab 19, 1448" (month day, year, no suffix).
 */
object WidgetDateFormat {

    /**
     * @param hijri the Hijri date to show (already shift/maghrib adjusted)
     * @param gregorian the Gregorian date (Calendar in the location timezone)
     * @param format 0–5 (see Prefs.widgetDateFormat); out of range → 0
     * @param indonesian whether to use Indonesian month names
     */
    fun format(hijri: HijriDate.Hijri, gregorian: Calendar, format: Int, indonesian: Boolean): String {
        val hijriRef = "${HijriDate.monthName(hijri.month, indonesian)} ${hijri.day}, ${hijri.year}"
        val locale = if (indonesian) Locale("id") else Locale.ENGLISH
        return when (format.coerceIn(0, 5)) {
            1 -> {
                val wd = SimpleDateFormat("EEE", locale).apply { timeZone = gregorian.timeZone }.format(gregorian.time)
                "$wd, $hijriRef"
            }
            2 -> SimpleDateFormat("d MMMM yyyy", locale).apply { timeZone = gregorian.timeZone }.format(gregorian.time)
            3 -> SimpleDateFormat("EEEE, d MMMM yyyy", locale).apply { timeZone = gregorian.timeZone }.format(gregorian.time)
            4 -> {
                val g = SimpleDateFormat("d MMM", locale).apply { timeZone = gregorian.timeZone }.format(gregorian.time)
                "$g | $hijriRef"
            }
            5 -> {
                val g = SimpleDateFormat("EEE, d MMM", locale).apply { timeZone = gregorian.timeZone }.format(gregorian.time)
                "$g | $hijriRef"
            }
            else -> hijriRef
        }
    }
}
