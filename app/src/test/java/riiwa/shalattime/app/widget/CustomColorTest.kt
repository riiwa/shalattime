package riiwa.shalattime.app.widget

import org.junit.Assert.*
import org.junit.Test

/**
 * Custom color math (0.0.5): HSV <-> ARGB and hex, pure Kotlin so it
 * runs on the JVM without android.graphics.Color (a stub there).
 */
class CustomColorTest {

    @Test
    fun `primary colors round-trip through HSV`() {
        assertEquals(0xFFFF0000.toInt(), CustomColor.hsvToArgb(0f, 100f, 100f))
        assertEquals(0xFF00FF00.toInt(), CustomColor.hsvToArgb(120f, 100f, 100f))
        assertEquals(0xFF0000FF.toInt(), CustomColor.hsvToArgb(240f, 100f, 100f))
        assertEquals(0xFFFFFFFF.toInt(), CustomColor.hsvToArgb(0f, 0f, 100f))
        assertEquals(0xFF000000.toInt(), CustomColor.hsvToArgb(0f, 0f, 0f))
    }

    @Test
    fun `HSV to ARGB and back is stable`() {
        for ((h, s, v) in listOf(
            Triple(140f, 60f, 55f),
            Triple(210f, 80f, 90f),
            Triple(45f, 100f, 75f),
            Triple(300f, 25f, 40f)
        )) {
            val argb = CustomColor.hsvToArgb(h, s, v)
            val (h2, s2, v2) = CustomColor.argbToHsv(argb)
            assertEquals(h, h2, 2.0f)
            assertEquals(s, s2, 2.0f)
            assertEquals(v, v2, 2.0f)
        }
    }

    @Test
    fun `hex parse and format`() {
        assertEquals(0xFF1A2B3C.toInt(), CustomColor.parseHex("#1A2B3C"))
        assertEquals(0xFF1A2B3C.toInt(), CustomColor.parseHex("1a2b3c"))
        assertEquals("#1A2B3C", CustomColor.formatHex(0xFF1A2B3C.toInt()))
        assertNull(CustomColor.parseHex("#12345"))
        assertNull(CustomColor.parseHex("#GGGGGG"))
        assertNull(CustomColor.parseHex(""))
        assertNull(CustomColor.parseHex(null))
    }

    @Test
    fun `hue wraps and saturation clamps`() {
        assertEquals(CustomColor.hsvToArgb(0f, 100f, 100f), CustomColor.hsvToArgb(360f, 100f, 100f))
        assertEquals(CustomColor.hsvToArgb(0f, 100f, 100f), CustomColor.hsvToArgb(-360f, 100f, 100f))
        assertEquals(0xFFFF0000.toInt(), CustomColor.hsvToArgb(0f, 150f, 100f))
    }
}
