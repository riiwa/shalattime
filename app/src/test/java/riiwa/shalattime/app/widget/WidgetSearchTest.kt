package riiwa.shalattime.app.widget

import org.junit.Assert.*
import org.junit.Test

/** Widget-options search matching (0.0.9). */
class WidgetSearchTest {

    @Test
    fun `blank query matches everything`() {
        assertTrue(WidgetSearch.matches("Background", ""))
        assertTrue(WidgetSearch.matches("Background", "   "))
        assertTrue(WidgetSearch.sectionMatches(listOf("Background", "Opacity"), ""))
    }

    @Test
    fun `match is case-insensitive and substring`() {
        assertTrue(WidgetSearch.matches("Widget Font", "font"))
        assertTrue(WidgetSearch.matches("Widget Font", "FONT"))
        assertTrue(WidgetSearch.matches("Text color", "color"))
        assertFalse(WidgetSearch.matches("Text color", "font"))
    }

    @Test
    fun `section matches when any row matches`() {
        val rows = listOf("Background", "Solid Translucent Transparent", "Opacity 80%")
        assertTrue(WidgetSearch.sectionMatches(rows, "translucent"))
        assertTrue(WidgetSearch.sectionMatches(rows, "opacity"))
        assertFalse(WidgetSearch.sectionMatches(rows, "hijri"))
    }

    @Test
    fun `query is trimmed`() {
        assertTrue(WidgetSearch.matches("Highlight", "  high  "))
        assertFalse(WidgetSearch.matches("Highlight", "  xyz  "))
    }
}
