package riiwa.shalattime.app

import android.content.Context
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFamily
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import riiwa.shalattime.app.data.Prefs

/**
 * Loads and applies the user's font choices (0.0.5).
 *
 * - UI text: the device's system font by default — nothing is forced
 *   on the UI. When the user picks Noto Sans, that becomes the UI
 *   typeface. Either way, on API 29+ the typeface is built as a
 *   fallback chain (primary + bundled Noto Sans + Noto Naskh Arabic)
 *   with [Typeface.CustomFallbackBuilder], so a glyph the primary font
 *   lacks still renders from a bundled fallback instead of a tofu box.
 *   Below API 29 the platform's own fallback applies and the bundled
 *   fonts are used directly where a specific script needs them.
 * - Quran Arabic: the chosen Quran font (Amiri / KFGQPC / Scheherazade
 *   New) with Noto Naskh Arabic as the fallback for any glyph it does
 *   not cover (e.g. in duas).
 * - Monospace views (prayer times, countdowns) are left alone:
 *   [applyUiFont] skips any TextView whose typeface is MONOSPACE.
 *
 * Typefaces are cached per resource id; [ResourcesCompat.getFont] is
 * the pre-29 path and the fallback for a failed chain build.
 */
object FontManager {

    private val cache = mutableMapOf<Int, Typeface?>()

    private fun fontRes(context: Context, resId: Int): Typeface? {
        return cache.getOrPut(resId) {
            try {
                ResourcesCompat.getFont(context, resId)
            } catch (e: Exception) {
                null
            }
        }
    }

    /** Fallback chain: primary, then each fallback family in order (API 29+). */
    private fun chained(
        context: Context, primaryRes: Int, vararg fallbackRes: Int
    ): Typeface? {
        if (Build.VERSION.SDK_INT < 29) return fontRes(context, primaryRes)
        return try {
            val primary = FontFamily.Builder(
                Font.Builder(context.resources, primaryRes).build()
            ).build()
            val builder = Typeface.CustomFallbackBuilder(primary)
            for (res in fallbackRes) {
                builder.addCustomFallback(
                    FontFamily.Builder(Font.Builder(context.resources, res).build()).build()
                )
            }
            builder.build()
        } catch (e: Exception) {
            fontRes(context, primaryRes)
        }
    }

    private fun quranRes(key: String, bold: Boolean): Int = when (key) {
        "kfgqpc" -> R.font.kfgqpc_hafs // single weight; bold is synthesized
        "scheherazade" -> if (bold) R.font.scheherazade_new_bold else R.font.scheherazade_new_regular
        else -> if (bold) R.font.amiri_bold else R.font.amiri_regular
    }

    /** Typeface for Quranic / dua Arabic text, per the user's Quran font. */
    fun quranTypeface(context: Context, prefs: Prefs? = null, bold: Boolean = false): Typeface =
        quranTypeface(context, AppFonts.quranFontOrDefault(prefs?.quranFont), bold)

    /** Same, for an explicit font key (font-test rows, previews). */
    fun quranTypeface(context: Context, fontKey: String, bold: Boolean = false): Typeface {
        val key = AppFonts.quranFontOrDefault(fontKey)
        val primary = chained(
            context, quranRes(key, bold), R.font.noto_naskh_arabic_regular
        ) ?: return Typeface.DEFAULT
        return if (bold && key == "kfgqpc") Typeface.create(primary, Typeface.BOLD) else primary
    }

    /** Typeface for UI text, per the user's UI font (system default if unset). */
    fun uiTypeface(context: Context, prefs: Prefs? = null, bold: Boolean = false): Typeface {
        val key = AppFonts.uiFontOrDefault(prefs?.uiFont)
        if (key == "system") return if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        val res = if (bold) R.font.noto_sans_bold else R.font.noto_sans_regular
        return chained(context, res, R.font.noto_naskh_arabic_regular)
            ?: if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    /**
     * Apply the UI font to every TextView under [root] (recursively),
     * skipping monospace views (times/countdowns keep their font).
     * No-op when the UI font is the system default.
     */
    fun applyUiFont(root: View, prefs: Prefs) {
        if (AppFonts.uiFontOrDefault(prefs.uiFont) == "system") return
        applyTo(root, prefs)
    }

    private fun applyTo(view: View, prefs: Prefs) {
        if (view is TextView) {
            val tf = view.typeface
            if (tf != null && tf == Typeface.MONOSPACE) return
            val bold = tf?.isBold == true
            view.typeface = uiTypeface(view.context, prefs, bold)
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) applyTo(view.getChildAt(i), prefs)
        }
    }
}
