package riiwa.shalattime.app.widget

import kotlin.math.abs
import kotlin.math.floor

/**
 * Custom color math (0.0.5) — pure Kotlin, no android.graphics.Color
 * (that class is a stub on the unit-test classpath, so the picker
 * logic lives here and the View layer only converts). HSV hue 0–360,
 * saturation/value 0–100; hex "#RRGGBB" (alpha is always opaque —
 * the widget's opacity is a separate SeekBar).
 */
object CustomColor {

    /** HSV (h 0–360, s/v 0–100) -> ARGB int (alpha 255). */
    fun hsvToArgb(h: Float, s: Float, v: Float): Int {
        val hh = ((h % 360f) + 360f) % 360f
        val ss = (s / 100f).coerceIn(0f, 1f)
        val vv = (v / 100f).coerceIn(0f, 1f)
        val c = vv * ss
        val x = c * (1f - abs((hh / 60f) % 2f - 1f))
        val m = vv - c
        val (r, g, b) = when {
            hh < 60f -> Triple(c, x, 0f)
            hh < 120f -> Triple(x, c, 0f)
            hh < 180f -> Triple(0f, c, x)
            hh < 240f -> Triple(0f, x, c)
            hh < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return argb(
            ((r + m) * 255f).toInt(),
            ((g + m) * 255f).toInt(),
            ((b + m) * 255f).toInt()
        )
    }

    /** ARGB int -> (hue 0–360, saturation 0–100, value 0–100). */
    fun argbToHsv(argb: Int): Triple<Float, Float, Float> {
        val r = red(argb) / 255f
        val g = green(argb) / 255f
        val b = blue(argb) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        val h = when {
            delta == 0f -> 0f
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * ((b - r) / delta + 2f)
            else -> 60f * ((r - g) / delta + 4f)
        }
        val s = if (max == 0f) 0f else delta / max * 100f
        return Triple(((h % 360f) + 360f) % 360f, s, max * 100f)
    }

    /** "#RRGGBB" (with or without '#') -> ARGB int, or null when invalid. */
    fun parseHex(text: String?): Int? {
        val t = text?.trim()?.removePrefix("#") ?: return null
        if (t.length != 6 || !t.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }) return null
        return try {
            argb(
                t.substring(0, 2).toInt(16),
                t.substring(2, 4).toInt(16),
                t.substring(4, 6).toInt(16)
            )
        } catch (e: NumberFormatException) {
            null
        }
    }

    fun formatHex(argb: Int): String =
        "#%02X%02X%02X".format(red(argb), green(argb), blue(argb))

    fun argb(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or ((r.coerceIn(0, 255)) shl 16) or ((g.coerceIn(0, 255)) shl 8) or b.coerceIn(0, 255)

    fun red(argb: Int): Int = (argb shr 16) and 0xFF
    fun green(argb: Int): Int = (argb shr 8) and 0xFF
    fun blue(argb: Int): Int = argb and 0xFF
}
