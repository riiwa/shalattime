package riiwa.shalattime.app

import org.junit.Assert.*
import org.junit.Test

/** Unit tests for AppLocale (0.0.8): 15 languages, order, RTL, script detection. */
class AppLocaleTest {

    @Test
    fun `15 languages listed Muslim-majority first`() {
        assertEquals(15, AppLocale.LANGUAGES.size)
        val codes = AppLocale.LANGUAGES.map { it.code }
        assertEquals(
            listOf("id", "ar", "ms", "tr", "ur", "fa", "bn", "fr", "en", "es", "pt", "ru", "zh", "hi", "de"),
            codes
        )
    }

    @Test
    fun `RTL flags true only for Arabic Urdu Persian`() {
        assertTrue(AppLocale.isRtl("ar", "en"))
        assertTrue(AppLocale.isRtl("ur", "en"))
        assertTrue(AppLocale.isRtl("fa", "en"))
        assertFalse(AppLocale.isRtl("id", "en"))
        assertFalse(AppLocale.isRtl("en", "en"))
        assertFalse(AppLocale.isRtl("zh", "en"))
        assertTrue(AppLocale.isRtl("system", "ar"))
        assertFalse(AppLocale.isRtl("system", "fr"))
    }

    @Test
    fun `normalization handles Android legacy in and zh-CN tags`() {
        assertEquals("id", AppLocale.normalizeCode("in"))
        assertEquals("id", AppLocale.normalizeCode("id-ID"))
        assertEquals("zh", AppLocale.normalizeCode("zh-CN"))
        assertEquals("zh", AppLocale.normalizeCode("zh_Hans"))
        assertEquals("system", AppLocale.normalizeCode("xx"))
        assertEquals("system", AppLocale.normalizeCode(null))
    }

    @Test
    fun `displayName wraps RTL native names in bidi isolates`() {
        val ar = AppLocale.LANGUAGES.first { it.code == "ar" }
        assertEquals("\u2066العربية\u2069 (Arabic)", AppLocale.displayName(ar))
        val en = AppLocale.LANGUAGES.first { it.code == "en" }
        assertEquals("\u2066English\u2069 (English)", AppLocale.displayName(en))
    }

    @Test
    fun `script detectors identify CJK Arabic Urdu Persian Bengali Devanagari`() {
        assertTrue(AppLocale.hasCjk("晨礼"))
        assertFalse(AppLocale.hasCjk("Fajr"))
        assertTrue(AppLocale.hasArabic("نماز کے اوقات"))
        assertTrue(AppLocale.hasArabic("اوقات شرعی"))
        assertFalse(AppLocale.hasArabic("ShalatTime"))
        assertTrue(AppLocale.hasBengali("ফজর"))
        assertTrue(AppLocale.hasDevanagari("फ़ज्र"))
    }
}
