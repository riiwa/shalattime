package riiwa.shalattime.app.widget

import android.app.Activity
import android.content.Context
import android.content.Intent

/**
 * Strip-widget tap targets (0.0.5).
 *
 * - Top line (Hijri date + location icon + location label) -> the widget
 *   settings screen ([WidgetPreviewActivity], the widget options screen),
 *   NOT the main screen and NOT a refresh. The top row is
 *   `match_parent` wide, and the same PendingIntent is also set on each
 *   of its three children, so the whole top-line region is the target
 *   even if a child view ever becomes clickable on its own.
 * - A prayer time/label cell -> [WakeActivity] for that prayer (unchanged).
 * - Anywhere else on the widget (root gaps, divider) -> the main screen.
 *
 * The targets are fully-qualified class-name strings, and the Intents
 * are built from those strings with [Class.forName] — so the constants
 * below ARE the wiring (not a parallel copy of it), and a plain-JVM
 * unit test can assert the exact target of each region without an
 * Android runtime. Request codes are distinct per target so the
 * PendingIntents can never overwrite each other (prayer cells use
 * 100 + index; see [StripWidget]).
 */
object WidgetTapTargets {

    /** Widget settings / options screen. */
    const val TOP_LINE_TARGET_CLASS_NAME =
        "riiwa.shalattime.app.widget.WidgetPreviewActivity"

    /** App main screen. */
    const val MAIN_TARGET_CLASS_NAME = "riiwa.shalattime.app.MainActivity"

    /** Per-prayer popup. */
    const val PRAYER_TARGET_CLASS_NAME = "riiwa.shalattime.app.WakeActivity"

    const val TOP_LINE_REQUEST_CODE = 200
    const val MAIN_REQUEST_CODE = 201

    @Suppress("UNCHECKED_CAST")
    private fun intentFor(context: Context, className: String): Intent {
        val cls = Class.forName(className) as Class<out Activity>
        return Intent(context, cls)
    }

    /** Intent opened by a tap on the strip's top line. */
    fun topLineIntent(context: Context): Intent =
        intentFor(context, TOP_LINE_TARGET_CLASS_NAME)

    /** Intent opened by a tap elsewhere on the strip widget. */
    fun mainIntent(context: Context): Intent =
        intentFor(context, MAIN_TARGET_CLASS_NAME)

    /** Intent opened by a tap on one prayer cell. */
    fun prayerIntent(context: Context, prayerName: String): Intent =
        intentFor(context, PRAYER_TARGET_CLASS_NAME).apply {
            putExtra("prayer", prayerName)
        }
}
