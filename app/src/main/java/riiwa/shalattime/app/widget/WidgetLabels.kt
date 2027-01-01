package riiwa.shalattime.app.widget

import riiwa.shalattime.app.data.Prayer

/**
 * Strip-widget prayer labels in all 15 supported languages (0.0.8;
 * expanded from 5 in 0.0.7).
 *
 * Pure, no Android dependency, so it is unit-testable.
 * Order matches the app language picker (Muslim-majority first).
 * Resolution chain (0.0.9 — app language is the master, so widget
 * and app display names stay in sync):
 * 1. App language choice (if != "system")
 * 2. Explicit widget label-language choice (only when the app
 *    language is "system" — a per-widget override for users who
 *    keep the app itself on the device language)
 * 3. Device locale language
 * 4. English fallback
 */
object WidgetLabels {

    /**
     * Indonesian spelling systems (0.0.10): "ebi" is the Baku/KBBI
     * spelling (Zuhur, Asar, Magrib), "kemenag" is the Kemenag
     * spelling (Dhuhur, Ashar, Maghrib). Only Indonesian is affected;
     * every other language ignores the spelling. Default is "ebi".
     */
    const val SPELLING_EBI = "ebi"
    const val SPELLING_KEMENAG = "kemenag"

    /** Max length of a custom prayer name (0.0.10): long names must
     * not break the no-scroll main screen or the strip widget — the
     * rows already ellipsize, this caps the stored value as well. */
    const val MAX_CUSTOM_NAME_LEN = 20

    /**
     * Clean a raw custom prayer name for storage / display (0.0.10).
     * Trims whitespace; blank (or null) means "no custom name" and
     * returns null so the caller falls back to the preset; newlines
     * and other control characters are stripped (a name is one line);
     * anything longer than [MAX_CUSTOM_NAME_LEN] is truncated.
     */
    fun sanitizeCustomName(raw: String?): String? {
        val stripped = raw?.filter { it.code >= 0x20 && it.code != 0x7F }.orEmpty()
        val trimmed = stripped.trim()
        if (trimmed.isEmpty()) return null
        return trimmed.take(MAX_CUSTOM_NAME_LEN)
    }

    /** Normalize a stored spelling value: anything unknown is "ebi". */
    fun normalizeSpelling(raw: String?): String =
        if (raw == SPELLING_KEMENAG) SPELLING_KEMENAG else SPELLING_EBI

    val LANGS = listOf(
        "system", "id", "ar", "ms", "tr", "ur", "fa", "bn", "fr",
        "en", "es", "pt", "ru", "zh", "hi", "de"
    )

    /** Normalize device/ISO language tag to a supported label key. */
    private fun normalize(lang: String?): String? = when (lang?.lowercase()) {
        null, "", "system" -> null
        "in", "id" -> "id"
        "zh-cn", "zh_cn", "zh-hans", "zh" -> "zh"
        else -> {
            val base = lang.lowercase().substringBefore('-').substringBefore('_')
            if (base in LANGS && base != "system") base else null
        }
    }

    /** Resolve stored widget choice + device language (0.0.7 compatible). */
    fun resolveLang(stored: String?, localeLanguage: String?): String =
        resolveLang(stored, appLanguage = null, localeLanguage = localeLanguage)

    /** Resolve stored widget choice + app language + device language (0.0.9: app first). */
    fun resolveLang(stored: String?, appLanguage: String?, localeLanguage: String?): String {
        val fromApp = normalize(appLanguage)
        if (fromApp != null) return fromApp
        val explicit = normalize(stored)
        if (explicit != null) return explicit
        val fromLocale = normalize(localeLanguage)
        if (fromLocale != null) return fromLocale
        return "en"
    }

    /**
     * One prayer label in one language.
     *
     * @param spelling "ebi" (default, Baku/KBBI) or "kemenag" —
     *   only Indonesian is affected; other languages ignore it.
     * @param customName a user custom name for this prayer (0.0.10):
     *   when non-blank (after [sanitizeCustomName]) it wins over
     *   both spelling presets, for that prayer only.
     */
    fun label(
        lang: String,
        prayer: Prayer,
        spelling: String = SPELLING_EBI,
        customName: String? = null
    ): String {
        sanitizeCustomName(customName)?.let { return it }
        if (lang == "id" && normalizeSpelling(spelling) == SPELLING_KEMENAG) {
            when (prayer) {
                Prayer.DHUHR -> return "Dhuhur"
                Prayer.ASR -> return "Ashar"
                Prayer.MAGHRIB -> return "Maghrib"
                else -> Unit
            }
        }
        return when (lang) {
        "id" -> when (prayer) {
            Prayer.IMSAK -> "Imsak"
            Prayer.FAJR -> "Subuh"
            Prayer.SUNRISE -> "Terbit"
            Prayer.DUHA -> "Duha"
            Prayer.DHUHR -> "Zuhur"
            Prayer.JUMUAH -> "Jumat"
            Prayer.ASR -> "Asar"
            Prayer.MAGHRIB -> "Magrib"
            Prayer.ISHA -> "Isya"
        }
        "ar" -> when (prayer) {
            Prayer.IMSAK -> "إمساك"
            Prayer.FAJR -> "الفجر"
            Prayer.SUNRISE -> "الشروق"
            Prayer.DUHA -> "الضحى"
            Prayer.DHUHR -> "الظهر"
            Prayer.JUMUAH -> "الجمعة"
            Prayer.ASR -> "العصر"
            Prayer.MAGHRIB -> "المغرب"
            Prayer.ISHA -> "العشاء"
        }
        "ms" -> when (prayer) {
            Prayer.IMSAK -> "Imsak"
            Prayer.FAJR -> "Subuh"
            Prayer.SUNRISE -> "Terbit"
            Prayer.DUHA -> "Dhuha"
            Prayer.DHUHR -> "Zohor"
            Prayer.JUMUAH -> "Jumaat"
            Prayer.ASR -> "Asar"
            Prayer.MAGHRIB -> "Maghrib"
            Prayer.ISHA -> "Isyak"
        }
        "tr" -> when (prayer) {
            Prayer.IMSAK -> "İmsak"
            Prayer.FAJR -> "Sabah"
            Prayer.SUNRISE -> "Güneş"
            Prayer.DUHA -> "Kuşluk"
            Prayer.DHUHR -> "Öğle"
            Prayer.JUMUAH -> "Cuma"
            Prayer.ASR -> "İkindi"
            Prayer.MAGHRIB -> "Akşam"
            Prayer.ISHA -> "Yatsı"
        }
        "ur" -> when (prayer) {
            Prayer.IMSAK -> "امساک"
            Prayer.FAJR -> "فجر"
            Prayer.SUNRISE -> "طلوع"
            Prayer.DUHA -> "چاشت"
            Prayer.DHUHR -> "ظہر"
            Prayer.JUMUAH -> "جمعہ"
            Prayer.ASR -> "عصر"
            Prayer.MAGHRIB -> "مغرب"
            Prayer.ISHA -> "عشاء"
        }
        "fa" -> when (prayer) {
            Prayer.IMSAK -> "امساک"
            Prayer.FAJR -> "صبح"
            Prayer.SUNRISE -> "طلوع"
            Prayer.DUHA -> "ضحی"
            Prayer.DHUHR -> "ظهر"
            Prayer.JUMUAH -> "جمعه"
            Prayer.ASR -> "عصر"
            Prayer.MAGHRIB -> "مغرب"
            Prayer.ISHA -> "عشاء"
        }
        "bn" -> when (prayer) {
            Prayer.IMSAK -> "ইমসাক"
            Prayer.FAJR -> "ফজর"
            Prayer.SUNRISE -> "সূর্যোদয়"
            Prayer.DUHA -> "দুহা"
            Prayer.DHUHR -> "যোহর"
            Prayer.JUMUAH -> "জুমা"
            Prayer.ASR -> "আসর"
            Prayer.MAGHRIB -> "মাগরিব"
            Prayer.ISHA -> "ইশা"
        }
        "fr" -> when (prayer) {
            Prayer.IMSAK -> "Imsak"
            Prayer.FAJR -> "Fajr"
            Prayer.SUNRISE -> "Lever"
            Prayer.DUHA -> "Douha"
            Prayer.DHUHR -> "Dhuhr"
            Prayer.JUMUAH -> "Joumou'a"
            Prayer.ASR -> "Asr"
            Prayer.MAGHRIB -> "Maghrib"
            Prayer.ISHA -> "Isha"
        }
        "es" -> when (prayer) {
            Prayer.IMSAK -> "Imsak"
            Prayer.FAJR -> "Fajr"
            Prayer.SUNRISE -> "Alba"
            Prayer.DUHA -> "Duha"
            Prayer.DHUHR -> "Dhuhr"
            Prayer.JUMUAH -> "Yumu'ah"
            Prayer.ASR -> "Asr"
            Prayer.MAGHRIB -> "Maghrib"
            Prayer.ISHA -> "Isha"
        }
        "pt" -> when (prayer) {
            Prayer.IMSAK -> "Imsak"
            Prayer.FAJR -> "Fajr"
            Prayer.SUNRISE -> "Nascer"
            Prayer.DUHA -> "Duha"
            Prayer.DHUHR -> "Dhuhr"
            Prayer.JUMUAH -> "Jumuah"
            Prayer.ASR -> "Asr"
            Prayer.MAGHRIB -> "Maghrib"
            Prayer.ISHA -> "Isha"
        }
        "ru" -> when (prayer) {
            Prayer.IMSAK -> "Имсак"
            Prayer.FAJR -> "Фаджр"
            Prayer.SUNRISE -> "Восход"
            Prayer.DUHA -> "Духа"
            Prayer.DHUHR -> "Зухр"
            Prayer.JUMUAH -> "Джума"
            Prayer.ASR -> "Аср"
            Prayer.MAGHRIB -> "Магриб"
            Prayer.ISHA -> "Иша"
        }
        "zh" -> when (prayer) {
            Prayer.IMSAK -> "封斋"
            Prayer.FAJR -> "晨礼"
            Prayer.SUNRISE -> "日出"
            Prayer.DUHA -> "杜哈"
            Prayer.DHUHR -> "晌礼"
            Prayer.JUMUAH -> "聚礼"
            Prayer.ASR -> "晡礼"
            Prayer.MAGHRIB -> "昏礼"
            Prayer.ISHA -> "宵礼"
        }
        "hi" -> when (prayer) {
            Prayer.IMSAK -> "इमसाक"
            Prayer.FAJR -> "फ़ज्र"
            Prayer.SUNRISE -> "सूर्योदय"
            Prayer.DUHA -> "दुहा"
            Prayer.DHUHR -> "ज़ुहर"
            Prayer.JUMUAH -> "जुमा"
            Prayer.ASR -> "अस्र"
            Prayer.MAGHRIB -> "मग़रिब"
            Prayer.ISHA -> "इशा"
        }
        "de" -> when (prayer) {
            Prayer.IMSAK -> "Imsak"
            Prayer.FAJR -> "Fadschr"
            Prayer.SUNRISE -> "Aufgang"
            Prayer.DUHA -> "Duha"
            Prayer.DHUHR -> "Dhuhr"
            Prayer.JUMUAH -> "Dschum'a"
            Prayer.ASR -> "Asr"
            Prayer.MAGHRIB -> "Maghrib"
            Prayer.ISHA -> "Ischa"
        }
        else -> when (prayer) {
            Prayer.IMSAK -> "Imsak"
            Prayer.FAJR -> "Fajr"
            Prayer.SUNRISE -> "Sunrise"
            Prayer.DUHA -> "Duha"
            Prayer.DHUHR -> "Dhuhr"
            Prayer.JUMUAH -> "Jumuah"
            Prayer.ASR -> "Asr"
            Prayer.MAGHRIB -> "Maghrib"
            Prayer.ISHA -> "Isha"
        }
        }
    }
}
