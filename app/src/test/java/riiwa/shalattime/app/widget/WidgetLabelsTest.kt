package riiwa.shalattime.app.widget

import org.junit.Assert.*
import org.junit.Test
import riiwa.shalattime.app.data.Prayer

/** Widget prayer labels (0.0.7): five languages, default from locale. */
class WidgetLabelsTest {

    @Test
    fun `all five languages have a label for every prayer`() {
        for (lang in listOf("id", "en", "ar", "ms", "tr")) {
            for (prayer in Prayer.values()) {
                val l = WidgetLabels.label(lang, prayer)
                assertTrue("$lang/$prayer is blank", l.isNotBlank())
            }
        }
    }

    @Test
    fun `Indonesian labels match the original`() {
        assertEquals("Subuh", WidgetLabels.label("id", Prayer.FAJR))
        assertEquals("Terbit", WidgetLabels.label("id", Prayer.SUNRISE))
        assertEquals("Duha", WidgetLabels.label("id", Prayer.DUHA))
        assertEquals("Zuhur", WidgetLabels.label("id", Prayer.DHUHR))
        assertEquals("Asar", WidgetLabels.label("id", Prayer.ASR))
        assertEquals("Magrib", WidgetLabels.label("id", Prayer.MAGHRIB))
        assertEquals("Isya", WidgetLabels.label("id", Prayer.ISHA))
    }

    @Test
    fun `English labels match the original`() {
        assertEquals("Fajr", WidgetLabels.label("en", Prayer.FAJR))
        assertEquals("Sunrise", WidgetLabels.label("en", Prayer.SUNRISE))
        assertEquals("Dhuhr", WidgetLabels.label("en", Prayer.DHUHR))
        assertEquals("Asr", WidgetLabels.label("en", Prayer.ASR))
        assertEquals("Maghrib", WidgetLabels.label("en", Prayer.MAGHRIB))
        assertEquals("Isha", WidgetLabels.label("en", Prayer.ISHA))
    }

    @Test
    fun `Arabic Malay Turkish spot checks`() {
        assertEquals("الفجر", WidgetLabels.label("ar", Prayer.FAJR))
        assertEquals("الظهر", WidgetLabels.label("ar", Prayer.DHUHR))
        assertEquals("العشاء", WidgetLabels.label("ar", Prayer.ISHA))
        assertEquals("Zohor", WidgetLabels.label("ms", Prayer.DHUHR))
        assertEquals("Isyak", WidgetLabels.label("ms", Prayer.ISHA))
        assertEquals("Sabah", WidgetLabels.label("tr", Prayer.FAJR))
        assertEquals("Öğle", WidgetLabels.label("tr", Prayer.DHUHR))
        assertEquals("Yatsı", WidgetLabels.label("tr", Prayer.ISHA))
    }

    @Test
    fun `resolveLang defaults from the device language and stored wins`() {
        assertEquals("id", WidgetLabels.resolveLang("system", "in"))
        assertEquals("id", WidgetLabels.resolveLang("system", "id"))
        assertEquals("ar", WidgetLabels.resolveLang("system", "ar"))
        assertEquals("ms", WidgetLabels.resolveLang("system", "ms"))
        assertEquals("tr", WidgetLabels.resolveLang("system", "tr"))
        assertEquals("fr", WidgetLabels.resolveLang("system", "fr"))
        assertEquals("en", WidgetLabels.resolveLang("system", "sv"))
        assertEquals("en", WidgetLabels.resolveLang("system", null))
        assertEquals("de", WidgetLabels.resolveLang(null, "de"))
        assertEquals("en", WidgetLabels.resolveLang(null, "sv"))
        // An explicit choice beats the locale.
        assertEquals("ar", WidgetLabels.resolveLang("ar", "in"))
        assertEquals("tr", WidgetLabels.resolveLang("tr", "en"))
        // Unknown stored values fall back to the locale.
        assertEquals("id", WidgetLabels.resolveLang("xx", "in"))
    }

    @Test
    fun `all fifteen languages have a non-blank label for every prayer`() {
        assertEquals(16, WidgetLabels.LANGS.size) // "system" + 15 languages
        for (lang in WidgetLabels.LANGS.filter { it != "system" }) {
            for (prayer in Prayer.values()) {
                val l = WidgetLabels.label(lang, prayer)
                assertTrue("$lang/$prayer is blank", l.isNotBlank())
            }
        }
    }

    @Test
    fun `resolveLang obeys app language over widget choice over system locale`() {
        assertEquals("zh", WidgetLabels.resolveLang("ar", "zh", "id"))
        assertEquals("zh", WidgetLabels.resolveLang("system", "zh", "id"))
        assertEquals("id", WidgetLabels.resolveLang("system", "system", "in"))
        assertEquals("ur", WidgetLabels.resolveLang("system", "ur", "en"))
        assertEquals("en", WidgetLabels.resolveLang("system", "system", "xx"))
    }

    @Test
    fun `app language is the master for label sync 009`() {
        // App set beats an explicit widget choice: widget and app stay in sync.
        assertEquals("id", WidgetLabels.resolveLang("ar", "id", "en"))
        assertEquals("ar", WidgetLabels.resolveLang("id", "ar", "en"))
        assertEquals("tr", WidgetLabels.resolveLang("ar", "tr", "id"))
        // App "system": the widget choice still applies, then the locale.
        assertEquals("ar", WidgetLabels.resolveLang("ar", "system", "id"))
        assertEquals("id", WidgetLabels.resolveLang("system", "system", "id"))
        assertEquals("en", WidgetLabels.resolveLang("system", "system", "sv"))
        assertEquals("en", WidgetLabels.resolveLang("system", "system", null))
        // Unknown app value falls through to the widget choice.
        assertEquals("ar", WidgetLabels.resolveLang("ar", "xx", "id"))
    }

    @Test
    fun `Indonesian and Arabic Jumuah and Dhuhr labels`() {
        assertEquals("Jumat", WidgetLabels.label("id", Prayer.JUMUAH))
        assertEquals("Zuhur", WidgetLabels.label("id", Prayer.DHUHR))
        assertEquals("الجمعة", WidgetLabels.label("ar", Prayer.JUMUAH))
        assertEquals("الظهر", WidgetLabels.label("ar", Prayer.DHUHR))
        assertEquals("Subuh", WidgetLabels.label("id", Prayer.FAJR))
        assertEquals("الفجر", WidgetLabels.label("ar", Prayer.FAJR))
        assertEquals("Isya", WidgetLabels.label("id", Prayer.ISHA))
        assertEquals("العشاء", WidgetLabels.label("ar", Prayer.ISHA))
    }

    // --- 0.0.10: Indonesian spelling (EBI default, Kemenag option) ---

    @Test
    fun `default spelling is EBI on both surfaces`() {
        // The default parameter is EBI, and the app path
        // (PrayerLabels.name) delegates to this same table for "id",
        // so the default is EBI in the app and on the strip alike.
        assertEquals(WidgetLabels.SPELLING_EBI, WidgetLabels.normalizeSpelling(null))
        assertEquals(WidgetLabels.SPELLING_EBI, WidgetLabels.normalizeSpelling("bogus"))
        assertEquals("Zuhur", WidgetLabels.label("id", Prayer.DHUHR))
        assertEquals("Zuhur", WidgetLabels.label("id", Prayer.DHUHR, WidgetLabels.SPELLING_EBI))
        assertEquals("Asar", WidgetLabels.label("id", Prayer.ASR, WidgetLabels.SPELLING_EBI))
        assertEquals("Magrib", WidgetLabels.label("id", Prayer.MAGHRIB, WidgetLabels.SPELLING_EBI))
    }

    @Test
    fun `Kemenag spelling changes only Dhuhr Asr Maghrib`() {
        assertEquals("Dhuhur", WidgetLabels.label("id", Prayer.DHUHR, WidgetLabels.SPELLING_KEMENAG))
        assertEquals("Ashar", WidgetLabels.label("id", Prayer.ASR, WidgetLabels.SPELLING_KEMENAG))
        assertEquals("Maghrib", WidgetLabels.label("id", Prayer.MAGHRIB, WidgetLabels.SPELLING_KEMENAG))
        // The other six are identical in both spellings.
        for (prayer in listOf(Prayer.IMSAK, Prayer.FAJR, Prayer.SUNRISE, Prayer.DUHA, Prayer.JUMUAH, Prayer.ISHA)) {
            assertEquals(
                "id/$prayer differs across spelling flip",
                WidgetLabels.label("id", prayer, WidgetLabels.SPELLING_EBI),
                WidgetLabels.label("id", prayer, WidgetLabels.SPELLING_KEMENAG)
            )
        }
        assertEquals("Subuh", WidgetLabels.label("id", Prayer.FAJR, WidgetLabels.SPELLING_KEMENAG))
        assertEquals("Isya", WidgetLabels.label("id", Prayer.ISHA, WidgetLabels.SPELLING_KEMENAG))
    }

    @Test
    fun `Jumat is unchanged in both spellings`() {
        assertEquals("Jumat", WidgetLabels.label("id", Prayer.JUMUAH, WidgetLabels.SPELLING_EBI))
        assertEquals("Jumat", WidgetLabels.label("id", Prayer.JUMUAH, WidgetLabels.SPELLING_KEMENAG))
    }

    @Test
    fun `non-Indonesian languages are unaffected by the spelling pref`() {
        for (lang in listOf("en", "ar", "ms", "tr", "ur", "fa", "bn", "fr", "es", "pt", "ru", "zh", "hi", "de")) {
            for (prayer in Prayer.values()) {
                assertEquals(
                    "$lang/$prayer differs across spelling flip",
                    WidgetLabels.label(lang, prayer, WidgetLabels.SPELLING_EBI),
                    WidgetLabels.label(lang, prayer, WidgetLabels.SPELLING_KEMENAG)
                )
            }
        }
        assertEquals("Dhuhr", WidgetLabels.label("en", Prayer.DHUHR, WidgetLabels.SPELLING_KEMENAG))
        assertEquals("Zohor", WidgetLabels.label("ms", Prayer.DHUHR, WidgetLabels.SPELLING_KEMENAG))
        assertEquals("الظهر", WidgetLabels.label("ar", Prayer.DHUHR, WidgetLabels.SPELLING_KEMENAG))
    }

    // --- 0.0.10: custom prayer names ---

    @Test
    fun `custom name overrides the preset for one prayer only`() {
        assertEquals("Zhuhur", WidgetLabels.label("id", Prayer.DHUHR, customName = "Zhuhur"))
        // Untouched prayers keep following the preset.
        assertEquals("Asar", WidgetLabels.label("id", Prayer.ASR, customName = null))
        assertEquals("Magrib", WidgetLabels.label("id", Prayer.MAGHRIB))
        assertEquals("Subuh", WidgetLabels.label("id", Prayer.FAJR))
    }

    @Test
    fun `custom name beats the preset in both spellings`() {
        assertEquals("Zhuhur", WidgetLabels.label("id", Prayer.DHUHR, WidgetLabels.SPELLING_EBI, "Zhuhur"))
        assertEquals("Zhuhur", WidgetLabels.label("id", Prayer.DHUHR, WidgetLabels.SPELLING_KEMENAG, "Zhuhur"))
        // And a flip without a custom still lands on the preset.
        assertEquals("Zuhur", WidgetLabels.label("id", Prayer.DHUHR, WidgetLabels.SPELLING_EBI, null))
        assertEquals("Dhuhur", WidgetLabels.label("id", Prayer.DHUHR, WidgetLabels.SPELLING_KEMENAG, null))
    }

    @Test
    fun `clearing a custom name reverts to the preset under both spellings`() {
        // sanitize: empty / whitespace = no custom name (clear).
        assertNull(WidgetLabels.sanitizeCustomName(null))
        assertNull(WidgetLabels.sanitizeCustomName(""))
        assertNull(WidgetLabels.sanitizeCustomName("   "))
        // Blank custom falls back to the preset of the active spelling.
        assertEquals("Zuhur", WidgetLabels.label("id", Prayer.DHUHR, WidgetLabels.SPELLING_EBI, ""))
        assertEquals("Dhuhur", WidgetLabels.label("id", Prayer.DHUHR, WidgetLabels.SPELLING_KEMENAG, "   "))
    }

    @Test
    fun `custom names are per-language, an ID custom never leaks into other languages`() {
        // The per-language keying lives in Prefs
        // (custom_name_<lang>_<prayer>): a caller resolving Arabic
        // passes that language's own custom (null here), so the
        // Arabic preset shows even when an Indonesian custom exists.
        assertEquals("الظهر", WidgetLabels.label("ar", Prayer.DHUHR, customName = null))
        assertEquals("Dhuhr", WidgetLabels.label("en", Prayer.DHUHR, customName = null))
        assertEquals("Zohor", WidgetLabels.label("ms", Prayer.DHUHR, customName = null))
        // An explicit custom for one language is honoured there.
        assertEquals("Zhuhur", WidgetLabels.label("id", Prayer.DHUHR, customName = "Zhuhur"))
    }

    @Test
    fun `custom name length cap 20 accepted 21 truncated`() {
        val twenty = "A".repeat(20)
        val twentyOne = "A".repeat(21)
        assertEquals(20, WidgetLabels.sanitizeCustomName(twenty)!!.length)
        assertEquals(twenty, WidgetLabels.sanitizeCustomName(twenty))
        assertEquals(20, WidgetLabels.sanitizeCustomName(twentyOne)!!.length)
        assertEquals(twenty, WidgetLabels.sanitizeCustomName(twentyOne))
        assertEquals(WidgetLabels.MAX_CUSTOM_NAME_LEN, 20)
        // The truncated value is what the label shows.
        assertEquals(twenty, WidgetLabels.label("id", Prayer.DHUHR, customName = twentyOne))
    }

    @Test
    fun `custom names are trimmed and control characters stripped`() {
        assertEquals("Zhuhur", WidgetLabels.sanitizeCustomName("  Zhuhur  "))
        assertEquals("AB", WidgetLabels.sanitizeCustomName("A\nB"))
        assertEquals("AB", WidgetLabels.sanitizeCustomName("A\r\nB"))
        assertEquals("AB", WidgetLabels.sanitizeCustomName("A\tB"))
        assertNull(WidgetLabels.sanitizeCustomName("\n\t "))
        assertEquals("AB", WidgetLabels.label("id", Prayer.DHUHR, customName = " A\nB "))
    }
}
