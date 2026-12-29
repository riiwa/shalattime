package riiwa.shalattime.app.widget

import org.junit.Assert.*
import org.junit.Test

/**
 * Strip-widget tap targets (0.0.5).
 *
 * [WidgetTapTargets] builds its Intents from the class-name constants
 * below via Class.forName, so these constants ARE the wiring — asserting
 * them asserts the exact activity each widget region opens. (A plain-JVM
 * test cannot build the Intents themselves: android.content.Intent is a
 * stub on this classpath, and the target activities need the Android
 * runtime.) The in-app preview renders the same RemoteViews
 * [StripWidget.buildRemoteViews] produces, so the wiring is also visible
 * there; a real launcher tap stays declared-only (no widget picker in
 * Tinydroid).
 */
class WidgetTapTargetsTest {

    @Test
    fun `top line opens the widget settings screen, not the main screen`() {
        assertEquals(
            "riiwa.shalattime.app.widget.WidgetPreviewActivity",
            WidgetTapTargets.TOP_LINE_TARGET_CLASS_NAME
        )
        assertNotEquals(
            WidgetTapTargets.MAIN_TARGET_CLASS_NAME,
            WidgetTapTargets.TOP_LINE_TARGET_CLASS_NAME
        )
        assertNotEquals(
            WidgetTapTargets.PRAYER_TARGET_CLASS_NAME,
            WidgetTapTargets.TOP_LINE_TARGET_CLASS_NAME
        )
    }

    @Test
    fun `tap elsewhere on the widget opens the main screen`() {
        assertEquals(
            "riiwa.shalattime.app.MainActivity",
            WidgetTapTargets.MAIN_TARGET_CLASS_NAME
        )
        assertNotEquals(
            WidgetTapTargets.TOP_LINE_TARGET_CLASS_NAME,
            WidgetTapTargets.MAIN_TARGET_CLASS_NAME
        )
    }

    @Test
    fun `a prayer cell still opens the per-prayer popup`() {
        assertEquals(
            "riiwa.shalattime.app.WakeActivity",
            WidgetTapTargets.PRAYER_TARGET_CLASS_NAME
        )
    }

    @Test
    fun `each target has its own PendingIntent request code`() {
        // Distinct codes so no region's PendingIntent can overwrite
        // another's (prayer cells use 100 + index in StripWidget).
        val codes = listOf(
            WidgetTapTargets.TOP_LINE_REQUEST_CODE,
            WidgetTapTargets.MAIN_REQUEST_CODE
        )
        assertEquals(codes.size, codes.toSet().size)
        assertTrue(WidgetTapTargets.TOP_LINE_REQUEST_CODE !in 100..106)
        assertTrue(WidgetTapTargets.MAIN_REQUEST_CODE !in 100..106)
    }
}
