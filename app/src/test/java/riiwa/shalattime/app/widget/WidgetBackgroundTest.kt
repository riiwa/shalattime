package riiwa.shalattime.app.widget

import org.junit.Assert.*
import org.junit.Test

/**
 * Strip-widget background modes (0.0.4). The migration matrix is
 * derived from what the 0.0.3 choices actually rendered:
 * - fresh install / never chose a background -> transparent
 *   (the `widget_bg` key was never written);
 * - old "transparent" or opacity 0 -> transparent;
 * - old opacity >= 100 (Opaque / Light) -> solid;
 * - old Dark at 90 (the 0.0.3 default when chosen) -> translucent.
 * A stored 0.0.4 mode always wins over the legacy values.
 */
class WidgetBackgroundTest {

    @Test
    fun `fresh install defaults to transparent`() {
        assertEquals(
            WidgetBackground.MODE_TRANSPARENT,
            WidgetBackground.resolveMode(null, "dark", 90, hasLegacyBg = false)
        )
    }

    @Test
    fun `install that never chose a background defaults to transparent`() {
        // Legacy getters still return their defaults ("dark", 90) on
        // such an install — only the missing key tells it apart.
        assertEquals(
            WidgetBackground.MODE_TRANSPARENT,
            WidgetBackground.resolveMode(null, "dark", 90, hasLegacyBg = false)
        )
    }

    @Test
    fun `legacy transparent stays transparent`() {
        assertEquals(
            WidgetBackground.MODE_TRANSPARENT,
            WidgetBackground.resolveMode(null, "transparent", 0, hasLegacyBg = true)
        )
        assertEquals(
            WidgetBackground.MODE_TRANSPARENT,
            WidgetBackground.resolveMode(null, "transparent", 90, hasLegacyBg = true)
        )
    }

    @Test
    fun `legacy opacity zero stays transparent whatever the shade`() {
        assertEquals(
            WidgetBackground.MODE_TRANSPARENT,
            WidgetBackground.resolveMode(null, "dark", 0, hasLegacyBg = true)
        )
    }

    @Test
    fun `legacy opaque and light map to solid`() {
        assertEquals(
            WidgetBackground.MODE_SOLID,
            WidgetBackground.resolveMode(null, "dark", 100, hasLegacyBg = true)
        )
        assertEquals(
            WidgetBackground.MODE_SOLID,
            WidgetBackground.resolveMode(null, "light", 100, hasLegacyBg = true)
        )
    }

    @Test
    fun `legacy dark at 90 maps to translucent`() {
        assertEquals(
            WidgetBackground.MODE_TRANSLUCENT,
            WidgetBackground.resolveMode(null, "dark", 90, hasLegacyBg = true)
        )
    }

    @Test
    fun `stored mode wins over legacy values`() {
        assertEquals(
            WidgetBackground.MODE_SOLID,
            WidgetBackground.resolveMode("solid", "transparent", 0, hasLegacyBg = true)
        )
        assertEquals(
            WidgetBackground.MODE_TRANSPARENT,
            WidgetBackground.resolveMode("transparent", "dark", 100, hasLegacyBg = true)
        )
        assertEquals(
            WidgetBackground.MODE_TRANSLUCENT,
            WidgetBackground.resolveMode("translucent", "light", 100, hasLegacyBg = true)
        )
    }

    @Test
    fun `unknown stored values fall back to migration instead of crashing`() {
        assertEquals(
            WidgetBackground.MODE_TRANSLUCENT,
            WidgetBackground.resolveMode("bogus", "dark", 90, hasLegacyBg = true)
        )
        assertEquals(
            WidgetBackground.MODE_TRANSPARENT,
            WidgetBackground.resolveMode("bogus", "dark", 90, hasLegacyBg = false)
        )
    }

    @Test
    fun `background alpha follows the mode and the SeekBar opacity`() {
        assertEquals(255, WidgetBackground.backgroundAlpha("solid", 90))
        assertEquals(255, WidgetBackground.backgroundAlpha("solid", 0))
        assertEquals(229, WidgetBackground.backgroundAlpha("translucent", 90))
        assertEquals(127, WidgetBackground.backgroundAlpha("translucent", 50))
        assertEquals(0, WidgetBackground.backgroundAlpha("translucent", 0))
        assertEquals(0, WidgetBackground.backgroundAlpha("transparent", 100))
        assertEquals(0, WidgetBackground.backgroundAlpha("bogus", 100))
    }
}
