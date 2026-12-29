package riiwa.shalattime.app

import org.junit.Assert.*
import org.junit.Test

/**
 * Font choices (0.0.5): stable stored keys, defaults, and licences.
 * The licence assertions are the guardrail: KFGQPC must never be
 * presented as OFL — its licence is the KFGQPC EULA, verified from the
 * font file's own embedded licence record (see THIRD_PARTY_NOTICES.md
 * §1.10). An unknown stored key must fall back to the default instead
 * of crashing or showing nothing (QuranyApp `fromId` pattern).
 */
class AppFontsTest {

    @Test
    fun `default quran font is Amiri, the readable OFL one`() {
        assertEquals("amiri", AppFonts.DEFAULT_QURAN_FONT)
        assertEquals("amiri", AppFonts.quranFontOrDefault(null))
        assertEquals("amiri", AppFonts.quranFontOrDefault("bogus-key"))
        assertEquals("amiri", AppFonts.quranFontOrDefault(""))
    }

    @Test
    fun `default UI font is the system font`() {
        assertEquals("system", AppFonts.DEFAULT_UI_FONT)
        assertEquals("system", AppFonts.uiFontOrDefault(null))
        assertEquals("system", AppFonts.uiFontOrDefault("bogus-key"))
    }

    @Test
    fun `three quran fonts with unique keys`() {
        val keys = AppFonts.QURAN_FONTS.map { it.key }
        assertEquals(3, keys.size)
        assertEquals(keys.size, keys.toSet().size)
        assertTrue(keys.containsAll(listOf("amiri", "kfgqpc", "scheherazade")))
    }

    @Test
    fun `KFGQPC is never presented as OFL`() {
        val kfgqpc = AppFonts.QURAN_FONTS.find { it.key == "kfgqpc" }!!
        assertTrue(kfgqpc.license.contains("KFGQPC"))
        assertFalse(kfgqpc.license.contains("Open Font License"))
        assertFalse(kfgqpc.license.contains("OFL"))
    }

    @Test
    fun `Amiri and Scheherazade New are OFL`() {
        for (key in listOf("amiri", "scheherazade")) {
            val choice = AppFonts.QURAN_FONTS.find { it.key == key }!!
            assertTrue(choice.license.contains("Open Font License"))
        }
    }

    @Test
    fun `UI fonts are system default plus Noto Sans`() {
        val keys = AppFonts.UI_FONTS.map { it.key }
        assertEquals(listOf("system", "noto_sans"), keys)
        assertEquals("system", AppFonts.uiChoice(null).key)
        assertEquals("noto_sans", AppFonts.uiChoice("noto_sans").key)
    }
}
