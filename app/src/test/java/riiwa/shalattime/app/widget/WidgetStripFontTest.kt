package riiwa.shalattime.app.widget

import org.junit.Assert.*
import org.junit.Test
import riiwa.shalattime.app.R

/**
 * Strip-widget font mapping (0.0.7, reworked): font → layout variant,
 * weight → StyleSpan bold. setTextAppearance is NOT remotable (AOSP
 * TextView has no @RemotableViewMethod on it), so the font lives in
 * the layout and the weight in the text span.
 */
class WidgetStripFontTest {

    @Test
    fun `default weight keeps the reference look - times bold, labels regular`() {
        assertTrue(WidgetStripFont.isBold("default", true))
        assertFalse(WidgetStripFont.isBold("default", false))
        // No stored values at all → same as system/default.
        assertTrue(WidgetStripFont.isBold(null, true))
        assertFalse(WidgetStripFont.isBold(null, false))
    }

    @Test
    fun `bold bolds both rows, regular neither`() {
        assertTrue(WidgetStripFont.isBold("bold", false))
        assertTrue(WidgetStripFont.isBold("bold", true))
        assertFalse(WidgetStripFont.isBold("regular", true))
        assertFalse(WidgetStripFont.isBold("regular", false))
    }

    @Test
    fun `each bundled font maps to its own layout on API 26 plus`() {
        assertEquals(R.layout.widget_strip_noto_sans, WidgetStripFont.layoutRes("noto_sans", 30))
        assertEquals(R.layout.widget_strip_amiri, WidgetStripFont.layoutRes("amiri", 26))
        assertEquals(R.layout.widget_strip_kfgqpc, WidgetStripFont.layoutRes("kfgqpc", 30))
        assertEquals(R.layout.widget_strip_scheherazade, WidgetStripFont.layoutRes("scheherazade", 30))
        assertEquals(R.layout.widget_strip, WidgetStripFont.layoutRes("system", 30))
        assertEquals(R.layout.widget_strip, WidgetStripFont.layoutRes(null, 30))
    }

    @Test
    fun `bundled fonts fall back to the system layout below API 26`() {
        assertEquals(R.layout.widget_strip, WidgetStripFont.layoutRes("amiri", 25))
        assertEquals(R.layout.widget_strip, WidgetStripFont.layoutRes("noto_sans", 21))
        assertEquals(R.layout.widget_strip, WidgetStripFont.layoutRes("scheherazade", 0))
    }

    @Test
    fun `styled text returns the plain string when not bold`() {
        assertEquals("Fajr", WidgetStripFont.styled("Fajr", "default", false).toString())
        assertEquals("04:15", WidgetStripFont.styled("04:15", "regular", true).toString())
        // The bold path builds a SpannableString + StyleSpan, which the
        // local unit-test android.jar cannot construct (its stub throws
        // RuntimeException("Stub!")) — there is no Robolectric here.
        // The bold span itself is verified live instead: the preview
        // and shade screenshots show the bold weight applied.
    }

    @Test
    fun `unknown font or weight falls back to system and default`() {
        assertEquals(R.layout.widget_strip, WidgetStripFont.layoutRes("bogus", 30))
        assertFalse(WidgetStripFont.isBold("bogus", false))
        assertEquals("system", WidgetStripFont.fontOrDefault("bogus"))
        assertEquals("default", WidgetStripFont.weightOrDefault("bogus"))
    }

    @Test
    fun `per-element font and weight fallback chain`() {
        assertEquals("amiri", WidgetStripFont.resolveFont("amiri", "noto_sans"))
        assertEquals("noto_sans", WidgetStripFont.resolveFont(null, "noto_sans"))
        assertEquals("noto_sans", WidgetStripFont.resolveFont("", "noto_sans"))
        assertEquals("system", WidgetStripFont.resolveFont("bogus", "also_bogus"))
        assertEquals("bold", WidgetStripFont.resolveWeight("bold", "regular"))
        assertEquals("regular", WidgetStripFont.resolveWeight(null, "regular"))
        assertEquals("default", WidgetStripFont.resolveWeight(null, null))
    }

    @Test
    fun `per-element default weights keep times bold, labels regular, header regular`() {
        assertTrue(WidgetStripFont.isBold("default", WidgetStripFont.Element.TIMES))
        assertFalse(WidgetStripFont.isBold("default", WidgetStripFont.Element.LABELS))
        assertFalse(WidgetStripFont.isBold("default", WidgetStripFont.Element.HEADER))
        assertTrue(WidgetStripFont.isBold("bold", WidgetStripFont.Element.HEADER))
        assertFalse(WidgetStripFont.isBold("regular", WidgetStripFont.Element.TIMES))
    }

    @Test
    fun `shell layout picks RTL variant when rtl is true`() {
        assertEquals(R.layout.widget_strip_shell, WidgetStripFont.shellLayoutRes(false))
        assertEquals(R.layout.widget_strip_shell_rtl, WidgetStripFont.shellLayoutRes(true))
    }

    @Test
    fun `per-element child layouts map fonts and auto-select CJK subset on API 26 plus`() {
        assertEquals(R.layout.strip_cell_time_amiri, WidgetStripFont.timeCellLayout("amiri", 30))
        assertEquals(R.layout.strip_cell_time_system, WidgetStripFont.timeCellLayout("amiri", 25))
        assertEquals(R.layout.strip_cell_label_noto_sans, WidgetStripFont.labelCellLayout("noto_sans", 30, "Fajr"))
        assertEquals(R.layout.strip_cell_label_cjk, WidgetStripFont.labelCellLayout("amiri", 30, "晨礼"))
        assertEquals(R.layout.strip_header_hijri_scheherazade, WidgetStripFont.headerHijriLayout("scheherazade", 30, "Rajab 21"))
        assertEquals(R.layout.strip_header_hijri_cjk, WidgetStripFont.headerHijriLayout("system", 30, "伊斯兰历"))
        assertEquals(R.layout.strip_header_location_kfgqpc, WidgetStripFont.headerLocationLayout("kfgqpc", 30, "Jakarta"))
    }
}
