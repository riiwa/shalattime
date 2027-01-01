package riiwa.shalattime.app

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import java.util.Locale

/**
 * Per-app locale override (0.0.8) that works down to minSdk 21
 * without requiring API 33+ per-app locales or AppCompatDelegate.
 *
 * Language order: Muslim-majority languages first, then the rest
 * (15 languages total + "system").
 */
object AppLocale {

    data class LangOption(
        val code: String,
        val nativeName: String,
        val englishName: String,
        val isRtl: Boolean = false
    )

    val LANGUAGES = listOf(
        LangOption("id", "Bahasa Indonesia", "Indonesian"),
        LangOption("ar", "العربية", "Arabic", isRtl = true),
        LangOption("ms", "Bahasa Melayu", "Malay"),
        LangOption("tr", "Türkçe", "Turkish"),
        LangOption("ur", "اردو", "Urdu", isRtl = true),
        LangOption("fa", "فارسی", "Persian", isRtl = true),
        LangOption("bn", "বাংলা", "Bengali"),
        LangOption("fr", "Français", "French"),
        LangOption("en", "English", "English"),
        LangOption("es", "Español", "Spanish"),
        LangOption("pt", "Português", "Portuguese"),
        LangOption("ru", "Русский", "Russian"),
        LangOption("zh", "简体中文", "Chinese (Simplified)"),
        LangOption("hi", "हिन्दी", "Hindi"),
        LangOption("de", "Deutsch", "German")
    )

    val CODES: List<String> = listOf("system") + LANGUAGES.map { it.code }
    val RTL_CODES: Set<String> = LANGUAGES.filter { it.isRtl }.map { it.code }.toSet()

    /**
     * Display name for a language row, e.g. "العربية (Arabic)".
     * The native name is wrapped in bidi isolates (LRI…PDI) so an RTL
     * name keeps its position in an LTR list instead of visually
     * flipping to "(Arabic) العربية".
     */
    fun displayName(opt: LangOption): String =
        "\u2066${opt.nativeName}\u2069 (${opt.englishName})"

    const val PREF_NAME = "shalat"
    const val PREF_KEY = "app_language"

    fun normalizeCode(code: String?): String = when (code?.lowercase(Locale.ROOT)) {
        null, "", "system" -> "system"
        "in", "id" -> "id"
        "zh-cn", "zh_cn", "zh-hans", "zh" -> "zh"
        else -> {
            val base = code.lowercase(Locale.ROOT).substringBefore('-').substringBefore('_')
            if (LANGUAGES.any { it.code == base }) base else "system"
        }
    }

    /** True when the effective language is right-to-left (Arabic, Urdu, Persian). */
    fun isRtl(stored: String?, systemLang: String? = null): Boolean {
        val eff = effectiveCode(stored, systemLang)
        return eff in RTL_CODES
    }

    /** Resolve stored app language + device language to one of the 15 codes (fallback "en"). */
    fun effectiveCode(stored: String?, systemLang: String? = null): String {
        val norm = normalizeCode(stored)
        if (norm != "system") return norm
        val sys = normalizeCode(systemLang ?: Locale.getDefault().language)
        return if (sys != "system") sys else "en"
    }

    fun toLocale(code: String): Locale = when (normalizeCode(code)) {
        "id" -> Locale("in", "ID")
        "ar" -> Locale("ar")
        "ms" -> Locale("ms", "MY")
        "tr" -> Locale("tr", "TR")
        "ur" -> Locale("ur", "PK")
        "fa" -> Locale("fa", "IR")
        "bn" -> Locale("bn", "BD")
        "fr" -> Locale("fr", "FR")
        "es" -> Locale("es", "ES")
        "pt" -> Locale("pt", "BR")
        "ru" -> Locale("ru", "RU")
        "zh" -> Locale.SIMPLIFIED_CHINESE
        "hi" -> Locale("hi", "IN")
        "de" -> Locale("de", "DE")
        else -> Locale("en", "US")
    }

    fun storedLanguage(context: Context): String =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(PREF_KEY, "system") ?: "system"

    /**
     * Wrap [base] with a Configuration matching the user's chosen language.
     * Safe to call from Activity.attachBaseContext and RemoteViews builders.
     */
    fun wrapContext(base: Context): Context {
        val stored = storedLanguage(base)
        if (normalizeCode(stored) == "system") {
            // 0.0.9: reset any earlier override so "system" really means
            // the device locale for Locale.getDefault() formatting too.
            val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                base.resources.configuration.locales.get(0)
            } else {
                @Suppress("DEPRECATION") base.resources.configuration.locale
            }
            Locale.setDefault(device)
            return base
        }
        val locale = toLocale(stored)
        // 0.0.9: make the app language the process default too, so
        // Locale.getDefault() formatting (Gregorian date, month names,
        // Geocoder) follows the app language instead of the device one.
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            config.setLayoutDirection(locale)
        }
        return base.createConfigurationContext(config)
    }

    /** True when [text] contains any CJK Unified Ideograph or CJK punctuation. */
    fun hasCjk(text: CharSequence?): Boolean {
        if (text.isNullOrEmpty()) return false
        for (ch in text) {
            val code = ch.code
            if (code in 0x3000..0x303F || code in 0x3400..0x4DBF ||
                code in 0x4E00..0x9FFF || code in 0xF900..0xFAFF ||
                code in 0xFF00..0xFFEF
            ) return true
        }
        return false
    }

    /** True when [text] contains Arabic/Urdu/Persian script characters. */
    fun hasArabic(text: CharSequence?): Boolean {
        if (text.isNullOrEmpty()) return false
        for (ch in text) {
            val code = ch.code
            if (code in 0x0600..0x06FF || code in 0x0750..0x077F ||
                code in 0x08A0..0x08FF || code in 0xFB50..0xFDFF ||
                code in 0xFE70..0xFEFF
            ) return true
        }
        return false
    }

    /** True when [text] contains Bengali script characters. */
    fun hasBengali(text: CharSequence?): Boolean {
        if (text.isNullOrEmpty()) return false
        return text.any { it.code in 0x0980..0x09FF }
    }

    /** True when [text] contains Devanagari (Hindi) script characters. */
    fun hasDevanagari(text: CharSequence?): Boolean {
        if (text.isNullOrEmpty()) return false
        return text.any { it.code in 0x0900..0x097F }
    }
}
