package riiwa.shalattime.app.widget

import android.graphics.Color
import kotlin.math.roundToInt

/**
 * Widget color picker model (0.0.3).
 *
 * Behavior ported from the original APK's color picker (ColorMaterial /
 * ColorPickerView): 19 Material color groups × 14 variants (50–900 plus
 * A100/A200/A400/A700), picked in a grid with a variant SeekBar, stored
 * as a `Group_Variant` seal string such as `Green_600`. The implementation
 * is our own: the original's per-shade resource tables are not copied —
 * each variant is derived from the group's 500 shade by blending toward
 * white (light variants) or black (dark variants). Only the group base
 * hexes are the standard Material palette constants.
 */
object MaterialColors {

    val GROUPS = listOf(
        "Red", "Pink", "Purple", "DeepPurple", "Indigo", "Blue", "LightBlue",
        "Cyan", "Teal", "Green", "LightGreen", "Lime", "Yellow", "Amber",
        "Orange", "DeepOrange", "Brown", "Grey", "BlueGrey"
    )

    val VARIANTS = listOf(
        "50", "100", "200", "300", "400", "500", "600", "700", "800", "900",
        "A100", "A200", "A400", "A700"
    )

    /** Standard Material 500 shade per group. */
    private val BASE_500 = listOf(
        0xF44336, 0xE91E63, 0x9C27B0, 0x673AB7, 0x3F51B5, 0x2196F3, 0x03A9F4,
        0x00BCD4, 0x009688, 0x4CAF50, 0x8BC34A, 0xCDDC39, 0xFFEB3B, 0xFFC107,
        0xFF9800, 0xFF5722, 0x795548, 0x9E9E9E, 0x607D8B
    )

    /** Blend toward white (+) or black (−) for each variant index. */
    private val VARIANT_BLEND = listOf(
        0.90, 0.80, 0.65, 0.50, 0.30, 0.0, -0.15, -0.30, -0.45, -0.60,
        0.70, 0.55, 0.35, -0.15
    )

    fun colorFor(groupIndex: Int, variantIndex: Int): Int {
        val g = groupIndex.coerceIn(0, GROUPS.size - 1)
        val v = variantIndex.coerceIn(0, VARIANTS.size - 1)
        val base = BASE_500[g]
        val blend = VARIANT_BLEND[v]
        val r = Color.red(base)
        val gg = Color.green(base)
        val b = Color.blue(base)
        fun adj(c: Int): Int = if (blend >= 0) {
            (c + (255 - c) * blend).roundToInt()
        } else {
            (c * (1 + blend)).roundToInt()
        }
        return Color.rgb(adj(r).coerceIn(0, 255), adj(gg).coerceIn(0, 255), adj(b).coerceIn(0, 255))
    }

    fun nameFor(groupIndex: Int, variantIndex: Int): String =
        "${GROUPS[groupIndex.coerceIn(0, GROUPS.size - 1)]}_${VARIANTS[variantIndex.coerceIn(0, VARIANTS.size - 1)]}"

    /** Parses a seal like "Green_600" → (groupIndex, variantIndex); "Default" or garbage → null. */
    fun parseName(name: String): Pair<Int, Int>? {
        val parts = name.split("_", limit = 2)
        if (parts.size != 2) return null
        val g = GROUPS.indexOfFirst { it.equals(parts[0], ignoreCase = true) }
        val v = VARIANTS.indexOf(parts[1])
        if (g < 0 || v < 0) return null
        return g to v
    }

    /** Text color that reads on top of [color]: black on light colors, white on dark ones. */
    fun onColor(color: Int): Int {
        // Relative luminance (sRGB), WCAG formula.
        fun lin(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        val lum = 0.2126 * lin(Color.red(color)) + 0.7152 * lin(Color.green(color)) +
            0.0722 * lin(Color.blue(color))
        return if (lum > 0.4) Color.BLACK else Color.WHITE
    }
}
