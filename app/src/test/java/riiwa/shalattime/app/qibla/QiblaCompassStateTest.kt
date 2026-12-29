package riiwa.shalattime.app.qibla

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

/**
 * Pure compass math for the redesigned Qibla dial (0.0.5).
 * Adapted cases from hj-qibla-compass (Apache-2.0): dial = −azimuth,
 * marker = signed (bearing − azimuth), unwrap across 0°/360°, aligned
 * within 2°, 8-point cardinal labels. Bearing math itself stays in
 * QiblaTest/QiblaBearingTest (295° for Jakarta).
 */
class QiblaCompassStateTest {

    @Test
    fun `dial rotation is minus azimuth, normalized`() {
        assertEquals(-295f, QiblaCompassState.dialRotation(295f), 0.001f)
        assertEquals(-0f, QiblaCompassState.dialRotation(0f), 0.001f)
        assertEquals(-10f, QiblaCompassState.dialRotation(370f), 0.001f)
    }

    @Test
    fun `indicator rotation is the signed bearing minus azimuth`() {
        // Facing 295° (the Qibla): marker dead ahead.
        assertEquals(0f, QiblaCompassState.indicatorRotation(295f, 295f), 0.001f)
        // Facing north, Qibla 295°: marker 65° to the left.
        assertEquals(-65f, QiblaCompassState.indicatorRotation(0f, 295f), 0.001f)
        // Facing 200°, Qibla 295°: marker 95° to the right.
        assertEquals(95f, QiblaCompassState.indicatorRotation(200f, 295f), 0.001f)
    }

    @Test
    fun `sanitizeRotation takes the short way across north`() {
        // 359° -> 1° is +2°, not -358°.
        assertEquals(361f, QiblaCompassState.sanitizeRotation(1f, 359f), 0.001f)
        // 1° -> 359° is -2°, not +358°.
        assertEquals(-1f, QiblaCompassState.sanitizeRotation(359f, 1f), 0.001f)
        // Small steps pass through unchanged.
        assertEquals(45f, QiblaCompassState.sanitizeRotation(45f, 40f), 0.001f)
    }

    @Test
    fun `bearing difference sign tells which way to turn`() {
        // Heading 250°, Qibla 295°: turn right 45°.
        assertEquals(45f, QiblaCompassState.bearingDifference(250f, 295f), 0.001f)
        // Heading 340°, Qibla 295°: turn left 45°.
        assertEquals(-45f, QiblaCompassState.bearingDifference(340f, 295f), 0.001f)
        // Across north: heading 350°, Qibla 10°: right 20°, not left 340°.
        assertEquals(20f, QiblaCompassState.bearingDifference(350f, 10f), 0.001f)
    }

    @Test
    fun `aligned within two degrees`() {
        assertTrue(QiblaCompassState.isAligned(0f))
        assertTrue(QiblaCompassState.isAligned(1.9f))
        assertTrue(QiblaCompassState.isAligned(-1.9f))
        assertFalse(QiblaCompassState.isAligned(2f))
        assertFalse(QiblaCompassState.isAligned(45f))
    }

    @Test
    fun `cardinal labels for the eight winds`() {
        assertEquals("N", QiblaCompassState.toCardinalDirection(0f))
        assertEquals("NE", QiblaCompassState.toCardinalDirection(45f))
        assertEquals("E", QiblaCompassState.toCardinalDirection(90f))
        assertEquals("SE", QiblaCompassState.toCardinalDirection(135f))
        assertEquals("S", QiblaCompassState.toCardinalDirection(180f))
        assertEquals("SW", QiblaCompassState.toCardinalDirection(225f))
        assertEquals("W", QiblaCompassState.toCardinalDirection(270f))
        // Jakarta's 295° is northwest.
        assertEquals("NW", QiblaCompassState.toCardinalDirection(295f))
        // Boundaries round to the nearest wind (22.5° either side).
        assertEquals("N", QiblaCompassState.toCardinalDirection(359f))
        assertEquals("NE", QiblaCompassState.toCardinalDirection(23f))
    }

    @Test
    fun `normalizeDegrees wraps into 0 to 360`() {
        assertEquals(0f, QiblaCompassState.normalizeDegrees(360f), 0.001f)
        assertEquals(350f, QiblaCompassState.normalizeDegrees(-10f), 0.001f)
        assertEquals(10f, QiblaCompassState.normalizeDegrees(370f), 0.001f)
        assertEquals(295f, QiblaCompassState.normalizeDegrees(295f), 0.001f)
    }

    @Test
    fun `normalizeSignedDegrees wraps into minus 180 to plus 180`() {
        assertEquals(-65f, QiblaCompassState.normalizeSignedDegrees(295f), 0.001f)
        assertEquals(95f, QiblaCompassState.normalizeSignedDegrees(95f), 0.001f)
        assertEquals(180f, QiblaCompassState.normalizeSignedDegrees(180f), 0.001f)
        assertEquals(-179f, QiblaCompassState.normalizeSignedDegrees(181f), 0.001f)
    }
}
