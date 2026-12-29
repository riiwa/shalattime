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
        assertEquals("en", WidgetLabels.resolveLang("system", "fr"))
        assertEquals("en", WidgetLabels.resolveLang("system", null))
        assertEquals("en", WidgetLabels.resolveLang(null, "de"))
        // An explicit choice beats the locale.
        assertEquals("ar", WidgetLabels.resolveLang("ar", "in"))
        assertEquals("tr", WidgetLabels.resolveLang("tr", "en"))
        // Unknown stored values fall back to the locale.
        assertEquals("id", WidgetLabels.resolveLang("xx", "in"))
    }
}
