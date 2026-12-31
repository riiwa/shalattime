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
 * Loads and applies the user's font choices (0.0.5, extended 0.0.8).
 *
 * 0.0.8 Unicode coverage fix:
 * A bundled `res/font` file is NOT automatically in Android's system
 * fallback chain. Previously, when `uiFont == "system"`, `applyUiFont`
 * returned early — leaving Arabic/Urdu/Persian/Chinese/Bengali/Hindi
 * UI TextViews completely dependent on whatever fonts the ROM shipped
 * (so minimal AOSP / custom ROMs rendered tofu boxes).
 *
 * Now:
 * - On API 29+, `CustomFallbackBuilder` chains:
 *     primary → noto_naskh_arabic → noto_sans_cjk_sc_subset
 *             → noto_sans_bengali → noto_sans_devanagari
 *             → setSystemFallback("sans-serif")
 * - When `uiFont == "system"`, pure Latin TextViews still keep the
 *   device's own font untouched. Only when the app language OR the
 *   TextView's own text uses Arabic/Urdu/Persian, CJK, Bengali, or
 *   Devanagari does `applyUiFont` install the bundled fallback chain.
 * - Below API 29, the script-specific bundled font is used directly
 *   for CJK/Bengali/Devanagari/Arabic TextViews when needed.
 */
object FontManager {

    private val cache = mutableMapOf<Int, Typeface?>()
    private val chainCache = mutableMapOf<String, Typeface?>()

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
        val cacheKey = "$primaryRes:" + fallbackRes.joinToString(",")
        return chainCache.getOrPut(cacheKey) {
            if (Build.VERSION.SDK_INT < 29) {
                fontRes(context, primaryRes)
            } else {
                try {
                    val primary = FontFamily.Builder(
                        Font.Builder(context.resources, primaryRes).build()
                    ).build()
                    val builder = Typeface.CustomFallbackBuilder(primary)
                    for (res in fallbackRes) {
                        builder.addCustomFallback(
                            FontFamily.Builder(Font.Builder(context.resources, res).build()).build()
                        )
                    }
                    builder.setSystemFallback("sans-serif")
                    builder.build()
                } catch (e: Exception) {
                    fontRes(context, primaryRes)
                }
            }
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
            context, quranRes(key, bold),
            R.font.noto_naskh_arabic_regular,
            R.font.noto_sans_regular,
            R.font.noto_sans_cjk_sc_subset
        ) ?: return Typeface.DEFAULT
        return if (bold && key == "kfgqpc") Typeface.create(primary, Typeface.BOLD) else primary
    }

    /** Typeface with full bundled script fallback chain (Latin + Arabic/Urdu/Persian + CJK + Bengali + Hindi). */
    fun uiFallbackTypeface(context: Context, bold: Boolean = false): Typeface {
        val primary = if (bold) R.font.noto_sans_bold else R.font.noto_sans_regular
        return chained(
            context, primary,
            R.font.noto_naskh_arabic_regular,
            R.font.noto_sans_cjk_sc_subset,
            R.font.noto_sans_bengali_regular,
            R.font.noto_sans_devanagari_regular
        ) ?: if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    /** Typeface for UI text, per the user's UI font (system default if unset). */
    fun uiTypeface(context: Context, prefs: Prefs? = null, bold: Boolean = false): Typeface {
        val key = AppFonts.uiFontOrDefault(prefs?.uiFont)
        if (key == "system") return if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        return uiFallbackTypeface(context, bold)
    }

    /** Pre-API 29 direct font for non-Latin scripts when system font may miss glyphs. */
    private fun scriptTypefacePre29(context: Context, text: CharSequence?, bold: Boolean): Typeface? {
        val res = when {
            AppLocale.hasCjk(text) -> R.font.noto_sans_cjk_sc_subset
            AppLocale.hasBengali(text) -> R.font.noto_sans_bengali_regular
            AppLocale.hasDevanagari(text) -> R.font.noto_sans_devanagari_regular
            AppLocale.hasArabic(text) -> R.font.noto_naskh_arabic_regular
            else -> return null
        }
        val tf = fontRes(context, res) ?: return null
        return if (bold) Typeface.create(tf, Typeface.BOLD) else tf
    }

    private fun needsBundledScriptFont(text: CharSequence?, appLangCode: String): Boolean {
        if (appLangCode in setOf("ar", "ur", "fa", "zh", "bn", "hi")) return true
        return AppLocale.hasArabic(text) || AppLocale.hasCjk(text) ||
            AppLocale.hasBengali(text) || AppLocale.hasDevanagari(text)
    }

    /**
     * Apply the UI font + bundled script fallbacks to every TextView under [root]
     * (recursively), skipping monospace views (times/countdowns keep their font).
     */
    fun applyUiFont(root: View, prefs: Prefs) {
        val useNoto = AppFonts.uiFontOrDefault(prefs.uiFont) != "system"
        val appLang = AppLocale.effectiveCode(prefs.appLanguage)
        applyTo(root, useNoto, appLang)
    }

    private fun applyTo(view: View, useNoto: Boolean, appLang: String) {
        if (view is TextView) {
            val tf = view.typeface
            if (tf != null && tf == Typeface.MONOSPACE) return
            val bold = tf?.isBold == true
            val text = view.text
            if (useNoto || needsBundledScriptFont(text, appLang)) {
                val chosen = if (Build.VERSION.SDK_INT >= 29) {
                    uiFallbackTypeface(view.context, bold)
                } else {
                    scriptTypefacePre29(view.context, text, bold)
                        ?: if (useNoto) uiFallbackTypeface(view.context, bold)
                        else null
                }
                if (chosen != null) view.typeface = chosen
            }
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) applyTo(view.getChildAt(i), useNoto, appLang)
        }
    }
}
