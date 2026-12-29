package riiwa.shalattime.app.widget

import riiwa.shalattime.app.data.Prayer

/**
 * Strip-widget prayer labels by country/language (0.0.7).
 *
 * Pure, no Android dependency, so it is unit-testable. The strip's
 * [StripWidget.prayerLabel] delegates here, so the widget times row,
 * labels row AND the notification strip (same RemoteViews builder) all
 * show the same set. "system" follows the device language: Indonesian
 * → Indonesian, Arabic → Arabic, Malay → Malay, Turkish → Turkish,
 * anything else → English.
 */
object WidgetLabels {

    val LANGS = listOf("system", "id", "en", "ar", "ms", "tr")

    /** Resolve the stored choice + device language to a label language. */
    fun resolveLang(stored: String?, localeLanguage: String?): String {
        if (stored != null && stored != "system" && stored in LANGS) return stored
        return when (localeLanguage) {
            "in", "id" -> "id"
            "ar" -> "ar"
            "ms" -> "ms"
            "tr" -> "tr"
            else -> "en"
        }
    }

    /** One prayer label in one language. */
    fun label(lang: String, prayer: Prayer): String = when (lang) {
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
