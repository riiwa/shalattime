package riiwa.shalattime.app

import android.content.Context
import android.content.Intent

/**
 * Share text builder (0.0.3, original ShareUtils behavior, re-implemented).
 * Pure string building, unit-testable: the callers supply already-localized
 * prayer names and times.
 */
object ShareHelper {

    /** One prayer: "Subuh 04:15 @ Jakarta. in 2h 15m." (countdown optional). */
    fun prayerText(name: String, time: String, location: String, countdown: String?): String {
        val base = "$name $time @ $location."
        return if (countdown.isNullOrBlank()) base else "$base $countdown."
    }

    /** Full day: title line, then one "Name HH:mm" line per prayer. */
    fun dayText(title: String, hijri: String, location: String, rows: List<Pair<String, String>>): String {
        val sb = StringBuilder()
        sb.append(title).append("\n")
        if (hijri.isNotBlank()) sb.append(hijri).append("\n")
        sb.append(location).append("\n")
        for ((name, time) in rows) sb.append(name).append(" ").append(time).append("\n")
        return sb.toString().trimEnd()
    }

    fun shareDayIntent(text: String): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }

    fun shareText(context: Context, text: String) {
        val chooser = Intent.createChooser(shareDayIntent(text), null)
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
