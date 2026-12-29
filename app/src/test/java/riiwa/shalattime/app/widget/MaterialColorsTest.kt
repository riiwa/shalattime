package riiwa.shalattime.app.widget

import org.junit.Assert.*
import org.junit.Test

/**
 * Only the pure parts are tested here: [MaterialColors.colorFor] and
 * [MaterialColors.onColor] use android.graphics.Color, which is a stub
 * on the plain JVM test classpath.
 */
class MaterialColorsTest {

    @Test
    fun `nineteen groups and fourteen variants like the original picker`() {
        assertEquals(19, MaterialColors.GROUPS.size)
        assertEquals(14, MaterialColors.VARIANTS.size)
        assertEquals("Green", MaterialColors.GROUPS[9])
        assertEquals("600", MaterialColors.VARIANTS[6])
    }

    @Test
    fun `nameFor and parseName round trip`() {
        assertEquals("Green_600", MaterialColors.nameFor(9, 6))
        assertEquals("Red_500", MaterialColors.nameFor(0, 5))
        assertEquals(9 to 6, MaterialColors.parseName("Green_600"))
        assertEquals(0 to 5, MaterialColors.parseName("Red_500"))
    }

    @Test
    fun `parseName rejects Default and garbage`() {
        assertNull(MaterialColors.parseName("Default"))
        assertNull(MaterialColors.parseName("NotAColor"))
        assertNull(MaterialColors.parseName("Green_999"))
        assertNull(MaterialColors.parseName("Green"))
    }
}
