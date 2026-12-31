package riiwa.shalattime.app.widget

import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import riiwa.shalattime.app.AppLocale
import riiwa.shalattime.app.R

/**
 * Strip-widget font (0.0.7, extended in 0.0.8 for per-element fonts +
 * real <font-family> XML weights + nested RemoteViews + CJK fallback).
 *
 * SDK 34 verification (`javap` on ~/android-sdk/platforms/android-34/android.jar):
 * - `RemoteViews.setTextViewTypeface` does NOT exist.
 * - `RemoteViews.setTextViewTextAppearance` does NOT exist.
 * - `TextView.setTextAppearance(int)` is NOT @RemotableViewMethod (crashed
 *   0.0.7 preview with ActionException).
 *
 * Mechanism chosen (0.0.8):
 * - Outer shell (`widget_strip_shell.xml` / `widget_strip_shell_rtl.xml`)
 *   holds empty containers `stripTopRow`, `stripTimes`, `stripLabels`.
 * - Each element (header, times, labels) gets its own tiny child
 *   RemoteViews via `removeAllViews` + `addView`, using API 26+
 *   `<font-family>` XML resources (`res/font-v26/ff_*.xml`) binding both
 *   normal (400) and bold (700) TTF weights directly (instead of faux-bold
 *   over a single regular TTF). This avoids a 5×5×5 layout explosion
 *   (only 16 tiny child layouts) AND forces fresh child inflation even
 *   when an OEM launcher calls `reapply()` on the outer shell.
 * - Weight uses `StyleSpan(Typeface.BOLD)` (ParcelableSpan) on ALL three
 *   elements, including header Hijri/location (0.0.7 hardcoded bold on
 *   tvStripHijri with no StyleSpan).
 * - If a label or header string contains CJK ideographs, it selects the
 *   bundled Noto Sans CJK SC subset layout (`*_cjk.xml`) on API 26+ so
 *   Chinese never shows tofu on devices lacking system CJK fonts.
 *
 * Pure mapping + span building, unit-testable.
 */
object WidgetStripFont {

    enum class Element { HEADER, TIMES, LABELS }

    val FONTS = listOf("system", "noto_sans", "amiri", "kfgqpc", "scheherazade")
    val WEIGHTS = listOf("default", "bold", "regular")

    fun fontOrDefault(key: String?): String =
        if (FONTS.contains(key)) key!! else "system"

    fun weightOrDefault(key: String?): String =
        if (WEIGHTS.contains(key)) key!! else "default"

    /** Fallback chain: per-element override → global widget font → "system". */
    fun resolveFont(elementFont: String?, globalFont: String?): String =
        if (!elementFont.isNullOrEmpty() && FONTS.contains(elementFont)) elementFont
        else fontOrDefault(globalFont)

    /** Fallback chain: per-element override → global widget weight → "default". */
    fun resolveWeight(elementWeight: String?, globalWeight: String?): String =
        if (!elementWeight.isNullOrEmpty() && WEIGHTS.contains(elementWeight)) elementWeight
        else weightOrDefault(globalWeight)

    /** Outer shell layout (LTR or RTL). */
    fun shellLayoutRes(rtl: Boolean): Int =
        if (rtl) R.layout.widget_strip_shell_rtl else R.layout.widget_strip_shell

    /** Legacy whole-strip layout helper (kept for compatibility / tests). */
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

    /** Child layout for the header Hijri date TextView. */
    fun headerHijriLayout(fontKey: String?, sdkInt: Int, text: CharSequence? = null): Int {
        if (sdkInt < 26) return R.layout.strip_header_hijri_system
        if (AppLocale.hasCjk(text)) return R.layout.strip_header_hijri_cjk
        return when (fontOrDefault(fontKey)) {
            "noto_sans" -> R.layout.strip_header_hijri_noto_sans
            "amiri" -> R.layout.strip_header_hijri_amiri
            "kfgqpc" -> R.layout.strip_header_hijri_kfgqpc
            "scheherazade" -> R.layout.strip_header_hijri_scheherazade
            else -> R.layout.strip_header_hijri_system
        }
    }

    /** Child layout for the header location TextView. */
    fun headerLocationLayout(fontKey: String?, sdkInt: Int, text: CharSequence? = null): Int {
        if (sdkInt < 26) return R.layout.strip_header_location_system
        if (AppLocale.hasCjk(text)) return R.layout.strip_header_location_cjk
        return when (fontOrDefault(fontKey)) {
            "noto_sans" -> R.layout.strip_header_location_noto_sans
            "amiri" -> R.layout.strip_header_location_amiri
            "kfgqpc" -> R.layout.strip_header_location_kfgqpc
            "scheherazade" -> R.layout.strip_header_location_scheherazade
            else -> R.layout.strip_header_location_system
        }
    }

    /** Child layout for one prayer-time cell TextView. */
    fun timeCellLayout(fontKey: String?, sdkInt: Int): Int {
        if (sdkInt < 26) return R.layout.strip_cell_time_system
        return when (fontOrDefault(fontKey)) {
            "noto_sans" -> R.layout.strip_cell_time_noto_sans
            "amiri" -> R.layout.strip_cell_time_amiri
            "kfgqpc" -> R.layout.strip_cell_time_kfgqpc
            "scheherazade" -> R.layout.strip_cell_time_scheherazade
            else -> R.layout.strip_cell_time_system
        }
    }

    /** Child layout for one prayer-label cell TextView. */
    fun labelCellLayout(fontKey: String?, sdkInt: Int, text: CharSequence? = null): Int {
        if (sdkInt < 26) return R.layout.strip_cell_label_system
        if (AppLocale.hasCjk(text)) return R.layout.strip_cell_label_cjk
        return when (fontOrDefault(fontKey)) {
            "noto_sans" -> R.layout.strip_cell_label_noto_sans
            "amiri" -> R.layout.strip_cell_label_amiri
            "kfgqpc" -> R.layout.strip_cell_label_kfgqpc
            "scheherazade" -> R.layout.strip_cell_label_scheherazade
            else -> R.layout.strip_cell_label_system
        }
    }

    /**
     * Whether an element is bold under the chosen weight.
     * "default" keeps the 0.0.8 baseline: times bold, labels regular,
     * header regular.
     */
    fun isBold(weight: String?, element: Element): Boolean = when (weightOrDefault(weight)) {
        "bold" -> true
        "regular" -> false
        else -> element == Element.TIMES
    }

    /** Legacy overload (kept for existing tests / callers). */
    fun isBold(weight: String?, isTime: Boolean): Boolean =
        isBold(weight, if (isTime) Element.TIMES else Element.LABELS)

    /** Text with the weight applied as a StyleSpan when bold. */
    fun styled(text: String, weight: String?, element: Element): CharSequence {
        if (!isBold(weight, element)) return text
        return SpannableString(text).apply {
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    /** Legacy overload (kept for existing tests / callers). */
    fun styled(text: String, weight: String?, isTime: Boolean): CharSequence =
        styled(text, weight, if (isTime) Element.TIMES else Element.LABELS)
}
