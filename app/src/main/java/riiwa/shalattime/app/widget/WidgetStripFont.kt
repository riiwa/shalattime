package riiwa.shalattime.app.widget

import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import riiwa.shalattime.app.R

/**
 * Strip-widget font (0.0.7, reworked after the preview crash).
 *
 * The first implementation applied the font via
 * `RemoteViews.setInt(id, "setTextAppearance", style)` — that crashed
 * the in-app preview with `RemoteViews$ActionException: MaterialTextView
 * can't use method with RemoteViews: setTextAppearance(int)`, and
 * checking the AOSP source (TextView.java, master) showed the framework
 * method carries NO `@RemotableViewMethod` either — only
 * `@SuppressWarnings("deprecation")` — so it would fail in the launcher
 * and SystemUI too, not just the preview. `setTextAppearance` is not
 * a RemoteViews-safe mechanism at all.
 *
 * The replacement uses two mechanisms that ARE RemoteViews-safe:
 * - Font family: a layout per font. `StripWidget` builds its
 *   RemoteViews from the variant whose TextViews carry
 *   `android:fontFamily="@font/…"`. The host (launcher / SystemUI)
 *   inflates the layout with the app's Resources, so the bundled
 *   font file resolves there. Font resources in XML need API 26+,
 *   so below that only the system layout is used.
 * - Weight: a [StyleSpan] (BOLD) inside the cell text, set via
 *   `RemoteViews.setCharSequence(id, "setText", …)`. StyleSpan is a
 *   ParcelableSpan, so it survives the parcel to the host process.
 *   The strip layout itself carries no textStyle on the times/labels
 *   rows — weight comes only from the span.
 *
 * Weight "default" keeps the reference look (times bold, labels
 * regular); "bold" bolds both rows, "regular" neither. All fonts are
 * already bundled (Quran reader / UI fallbacks) — no new font files:
 * system (device font), Noto Sans, Amiri, KFGQPC Uthmanic Hafs
 * (single weight; bold is synthesized), Scheherazade New.
 *
 * Pure mapping + span building, so it is unit-testable.
 */
object WidgetStripFont {

    val FONTS = listOf("system", "noto_sans", "amiri", "kfgqpc", "scheherazade")
    val WEIGHTS = listOf("default", "bold", "regular")

    fun fontOrDefault(key: String?): String =
        if (FONTS.contains(key)) key!! else "system"

    fun weightOrDefault(key: String?): String =
        if (WEIGHTS.contains(key)) key!! else "default"

    /**
     * Strip layout for the chosen font. Bundled fonts need API 26+
     * (font resources in XML); on older devices the system layout is
     * used even if a bundled font is stored.
     */
    fun layoutRes(fontKey: String?, sdkInt: Int): Int {
        if (sdkInt < 26) return R.layout.widget_strip
        return when (fontOrDefault(fontKey)) {
            "noto_sans" -> R.layout.widget_strip_noto_sans
            "amiri" -> R.layout.widget_strip_amiri
            "kfgqpc" -> R.layout.widget_strip_kfgqpc
            "scheherazade" -> R.layout.widget_strip_scheherazade
            else -> R.layout.widget_strip
        }
    }

    /** Whether this cell is bold under the chosen weight. */
    fun isBold(weight: String?, isTime: Boolean): Boolean = when (weightOrDefault(weight)) {
        "bold" -> true
        "regular" -> false
        else -> isTime
    }

    /** Cell text with the weight applied as a StyleSpan when bold. */
    fun styled(text: String, weight: String?, isTime: Boolean): CharSequence {
        if (!isBold(weight, isTime)) return text
        return SpannableString(text).apply {
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
}
