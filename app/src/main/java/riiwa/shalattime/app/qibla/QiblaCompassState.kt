package riiwa.shalattime.app.qibla

import kotlin.math.abs

/**
 * Pure compass math for the Qibla dial (0.0.5).
 *
 * Adapted from hassaanjamil/hj-qibla-compass (`qibla/.../QiblaMath.kt`,
 * Apache License 2.0 — see THIRD_PARTY_NOTICES.md §3.5): the dial
 * rotates by −azimuth, the Kaaba marker by the signed difference
 * (bearing − azimuth), and the rotation is unwrapped through 0°/360°
 * ([sanitizeRotation]) so the dial never spins backwards across north.
 * The aligned / turn-left / turn-right guidance and the 8-point
 * cardinal labels follow the same file's `bearingDifference` and
 * `toCardinalDirection`. No Android dependency — unit-testable.
 */
object QiblaCompassState {

    /** Aligned when the device heading is within this many degrees of the bearing. */
    const val ALIGNED_THRESHOLD_DEG = 2f

    fun normalizeDegrees(value: Float): Float {
        var v = value % 360f
        if (v < 0f) v += 360f
        return v
    }

    fun normalizeDegrees(value: Double): Float =
        ((value + 360.0) % 360.0).toFloat()

    /** −180..+180: how far, and which way, the target is from the heading. */
    fun normalizeSignedDegrees(value: Float): Float {
        val n = normalizeDegrees(value)
        return if (n > 180f) n - 360f else n
    }

    /**
     * Unwrap [target] relative to [previous] so a rotation animates the
     * short way across 0°/360° (359° → 1° steps +2°, not −358°).
     */
    fun sanitizeRotation(target: Float, previous: Float): Float {
        val delta = target - previous
        if (delta > 180f) return target - 360f
        if (delta < -180f) return target + 360f
        return target
    }

    /** Dial rotation for a heading: the dial turns against the device. */
    fun dialRotation(azimuth: Float): Float = -normalizeDegrees(azimuth)

    /** Kaaba-marker rotation for a heading and bearing. */
    fun indicatorRotation(azimuth: Float, qiblaBearing: Float): Float =
        normalizeSignedDegrees(qiblaBearing - azimuth)

    /**
     * Signed angular distance from the current heading to the target
     * bearing. Positive = the Qibla is to the right, negative = left.
     */
    fun bearingDifference(currentAzimuth: Float, targetAzimuth: Float): Float =
        (targetAzimuth - currentAzimuth + 540f) % 360f - 180f

    fun isAligned(difference: Float, threshold: Float = ALIGNED_THRESHOLD_DEG): Boolean =
        abs(difference) < threshold

    /** 8-point cardinal label for a bearing (N, NE, E, SE, S, SW, W, NW). */
    fun toCardinalDirection(bearing: Float): String {
        if (bearing.isNaN()) return ""
        val directions = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = ((normalizeDegrees(bearing) + 22.5f) / 45f).toInt() % directions.size
        return directions[index]
    }
}
