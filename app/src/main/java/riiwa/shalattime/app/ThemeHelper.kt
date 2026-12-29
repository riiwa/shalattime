package riiwa.shalattime.app

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.widget.MaterialColors
import riiwa.shalattime.app.widget.WidgetBackground

/**
 * Theme presets + night mode + widget colors.
 *
 * The v1.0 purple bug: AndroidManifest applied the stock
 * Theme.Material3.DayNight (primary #6750A4 purple) and never used the
 * app's own Theme.SalatTime, and MainActivity hardcoded
 * design_default_color_primary for the next-prayer highlight. The manifest
 * now points at Theme.ShalatTime and every color resolves through the
 * preset chosen here, so the theme is the source of truth.
 */
object ThemeHelper {

    val PRESETS = listOf("green", "teal", "blue", "amber", "purple", "rose")

    fun apply(activity: Activity) {
        val prefs = Prefs(activity)
        AppCompatDelegate.setDefaultNightMode(
            when (prefs.themeMode) {
                "light" -> AppCompatDelegate.MODE_NIGHT_NO
                "dark" -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )
        activity.setTheme(themeRes(prefs.themePreset))
    }

    fun themeRes(preset: String): Int = when (preset) {
        "teal" -> R.style.Theme_ShalatTime_Teal
        "blue" -> R.style.Theme_ShalatTime_Blue
        "amber" -> R.style.Theme_ShalatTime_Amber
        "purple" -> R.style.Theme_ShalatTime_Purple
        "rose" -> R.style.Theme_ShalatTime_Rose
        else -> R.style.Theme_ShalatTime
    }

    fun isNight(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    /** Multiplier for the user's text-size setting (small 0.85 / medium 1.0 / large 1.2). */
    fun sizeMultiplier(prefs: Prefs): Float = when (prefs.textSize) {
        "small" -> 0.85f
        "large" -> 1.2f
        else -> 1.0f
    }

    /** App accent (0.0.5): the custom color from the picker, else the
     * preset primary. The widget's own colors are the three separate
     * pickers (Prefs.widgetTextColorArgb / Bg / Highlight, 0.0.7). */
    fun accentColor(context: Context, prefs: Prefs): Int =
        if (prefs.customAccentArgb != -1) prefs.customAccentArgb
        else presetPrimary(context, prefs.themePreset)

    /**
     * Tint an outlined nav button with the custom app accent (0.0.6):
     * stroke + text in the accent; the theme preset still owns the
     * default color when no custom accent is set. Safe on a plain
     * Button (text only) when the view is not a MaterialButton.
     */
    fun tintOutlinedButton(button: android.view.View, accent: Int) {
        val material = button as? com.google.android.material.button.MaterialButton
        if (material != null) {
            material.strokeColor = android.content.res.ColorStateList.valueOf(accent)
            material.setTextColor(accent)
        } else {
            (button as? android.widget.Button)?.setTextColor(accent)
        }
    }

    /**
     * Tint a filled hub button with the custom app accent (0.0.6):
     * background in the accent, text in the matching on-accent color
     * ([MaterialColors.onColor]).
     */
    fun tintFilledButton(button: android.widget.Button, accent: Int) {
        button.backgroundTintList = android.content.res.ColorStateList.valueOf(accent)
        button.setTextColor(MaterialColors.onColor(accent))
    }

    /** Mix a color toward white (amount 0 = color, 1 = white). */
    fun lighten(color: Int, amount: Float): Int {
        val a = amount.coerceIn(0f, 1f)
        return Color.argb(
            Color.alpha(color),
            (Color.red(color) + (255 - Color.red(color)) * a).toInt(),
            (Color.green(color) + (255 - Color.green(color)) * a).toInt(),
            (Color.blue(color) + (255 - Color.blue(color)) * a).toInt()
        )
    }

    /** Mix a color toward black (amount 0 = color, 1 = black). */
    fun darken(color: Int, amount: Float): Int {
        val a = amount.coerceIn(0f, 1f)
        return Color.argb(
            Color.alpha(color),
            (Color.red(color) * (1f - a)).toInt(),
            (Color.green(color) * (1f - a)).toInt(),
            (Color.blue(color) * (1f - a)).toInt()
        )
    }

    /** Primary color of a preset (night variant resolves via values-night). */
    fun presetPrimary(context: Context, preset: String): Int {
        val res = when (preset) {
            "teal" -> R.color.preset_teal_primary
            "blue" -> R.color.preset_blue_primary
            "amber" -> R.color.preset_amber_primary
            "purple" -> R.color.preset_purple_primary
            "rose" -> R.color.preset_rose_primary
            else -> R.color.preset_green_primary
        }
        return ContextCompat.getColor(context, res)
    }

    /** Text color for content placed on top of the preset primary. */
    fun presetOnPrimary(context: Context, preset: String): Int {
        val res = when (preset) {
            "teal" -> R.color.preset_teal_on_primary
            "blue" -> R.color.preset_blue_on_primary
            "amber" -> R.color.preset_amber_on_primary
            "purple" -> R.color.preset_purple_on_primary
            "rose" -> R.color.preset_rose_on_primary
            else -> R.color.preset_green_on_primary
        }
        return ContextCompat.getColor(context, res)
    }

    data class WidgetColors(
        val background: Int,
        val text: Int,
        val muted: Int,
        val accent: Int,
        val accentText: Int,
        val divider: Int,
        /** Inverted-box highlight (reference screenshot): box + text on it. */
        val highlightBox: Int,
        val highlightText: Int
    )

    /**
     * Explicit colors for RemoteViews, which cannot resolve theme attributes.
     * bgStyle: dark | light | transparent (from prefs).
     *
     * 0.0.7: the three separate pickers drive this. Text color (when
     * picked) is the text; muted is the same color at reduced alpha.
     * Background color (when picked) is the background base. Highlight
     * color (when picked) is the accent; else the text color, else the
     * preset primary. Anything unpicked falls back to the old scheme.
     */
    fun widgetColors(context: Context, prefs: Prefs, bgOverride: String? = null): WidgetColors {
        val night = isNight(context)
        val customText = prefs.widgetTextColorArgb
        val customBg = prefs.widgetBgColorArgb
        val customHl = prefs.widgetHighlightColorArgb
        val accent = when {
            customHl != -1 -> customHl
            customText != -1 -> customText
            else -> presetPrimary(context, prefs.themePreset)
        }
        val accentText = if (customHl != -1 || customText != -1) {
            MaterialColors.onColor(accent)
        } else {
            presetOnPrimary(context, prefs.themePreset)
        }
        val opacity = prefs.widgetBgOpacity.coerceIn(0, 100)
        fun withAlpha(color: Int, alphaPct: Int): Int {
            val a = (255 * alphaPct / 100).coerceIn(0, 255)
            return android.graphics.Color.argb(
                a,
                android.graphics.Color.red(color),
                android.graphics.Color.green(color),
                android.graphics.Color.blue(color)
            )
        }
        fun mutedOf(text: Int): Int = withAlpha(text, 69)
        return when (bgOverride ?: prefs.widgetBg) {
            "light" -> {
                val bg = withAlpha(if (customBg != -1) customBg else Color.WHITE, opacity)
                val text = if (customText != -1) customText else Color.parseColor("#1A1A1A")
                WidgetColors(
                    background = bg,
                    text = text,
                    muted = if (customText != -1) mutedOf(text) else Color.parseColor("#666666"),
                    accent = accent,
                    accentText = accentText,
                    divider = text,
                    // Inverted box on light: black box, white text — or the picked highlight.
                    highlightBox = if (customHl != -1) customHl else Color.parseColor("#1A1A1A"),
                    highlightText = if (customHl != -1) MaterialColors.onColor(customHl) else Color.WHITE
                )
            }
            "transparent" -> if (night) {
                val bg = withAlpha(if (customBg != -1) customBg else Color.parseColor("#1F1F1F"), opacity)
                val text = if (customText != -1) customText else Color.WHITE
                WidgetColors(
                    background = bg,
                    text = text, muted = if (customText != -1) mutedOf(text) else Color.parseColor("#B0B0B0"),
                    accent = accent, accentText = accentText,
                    divider = text,
                    highlightBox = if (customHl != -1) customHl else Color.WHITE,
                    highlightText = if (customHl != -1) MaterialColors.onColor(customHl) else Color.parseColor("#1F1F1F")
                )
            } else {
                val bg = withAlpha(if (customBg != -1) customBg else Color.WHITE, opacity)
                val text = if (customText != -1) customText else Color.parseColor("#1A1A1A")
                WidgetColors(
                    background = bg,
                    text = text, muted = if (customText != -1) mutedOf(text) else Color.parseColor("#666666"),
                    accent = accent, accentText = accentText,
                    divider = text,
                    highlightBox = if (customHl != -1) customHl else Color.parseColor("#1A1A1A"),
                    highlightText = if (customHl != -1) MaterialColors.onColor(customHl) else Color.WHITE
                )
            }
            else -> { // dark (default, matches the reference strip)
                val bg = withAlpha(if (customBg != -1) customBg else Color.parseColor("#1F1F1F"), opacity)
                val text = if (customText != -1) customText else Color.WHITE
                WidgetColors(
                    background = bg,
                    text = text,
                    muted = if (customText != -1) mutedOf(text) else Color.parseColor("#B0B0B0"),
                    accent = accent,
                    accentText = accentText,
                    divider = text,
                    // Reference inverted box: white box, black text — or the picked highlight.
                    highlightBox = if (customHl != -1) customHl else Color.WHITE,
                    highlightText = if (customHl != -1) MaterialColors.onColor(customHl) else Color.parseColor("#1F1F1F")
                )
            }
        }
    }

    /**
     * Strip-widget colors (0.0.4). The Prayer and Qibla widgets keep
     * [widgetColors] (0.0.3 behavior); only the strip uses the
     * solid / translucent / transparent modes.
     *
     * 0.0.7: three separate pickers replace the single widget color.
     * - Background: the bg picker is the solid color; Default falls
     *   back to the legacy base shade (dark #1F1F1F, or white when the
     *   legacy choice was light). Solid renders it opaque, translucent
     *   at the opacity SeekBar value, transparent renders no background.
     * - Text: the text picker wins when set (muted = same color at
     *   reduced alpha); else the text follows the background's
     *   luminance (MaterialColors.onColor), so any picked background
     *   stays readable; on transparent the text is light (white),
     *   matching the reference screenshot on a dark wallpaper.
     * - Highlight: the highlight picker wins (box = picked color, text
     *   on it = onColor); else the reference's inverted box (box = text
     *   color, text on it = the background color); the divider is solid
     *   text color.
     *
     * @param bgOverride "dark" | "light" forces the base shade AND
     * the text scheme — the ongoing notification uses it so the strip
     * matches the notification card (dark text on a light card in
     * day mode, light text at night). The caller still overrides the
     * background itself afterwards, so a picked bg color does NOT
     * apply under an override; a picked TEXT or HIGHLIGHT color does
     * (the notification shares the same builder, so the strip looks
     * the same there as on the home screen).
     */
    fun stripWidgetColors(context: Context, prefs: Prefs, bgOverride: String? = null): WidgetColors {
        val customText = prefs.widgetTextColorArgb
        val customBg = prefs.widgetBgColorArgb
        val customHl = prefs.widgetHighlightColorArgb
        val accent = when {
            customHl != -1 -> customHl
            customText != -1 -> customText
            else -> presetPrimary(context, prefs.themePreset)
        }
        val accentText = if (customHl != -1 || customText != -1) {
            MaterialColors.onColor(accent)
        } else {
            presetOnPrimary(context, prefs.themePreset)
        }
        val mode = WidgetBackground.resolveMode(
            prefs.widgetBgModeStored, prefs.widgetBg, prefs.widgetBgOpacity, prefs.hasWidgetBg
        )
        // Base shade: the override wins, then the picked bg color, then
        // the legacy dark/light shade (Default color).
        val baseShade = bgOverride ?: prefs.widgetBg
        val base = if (customBg != -1 && bgOverride == null) customBg
        else if (baseShade == "light") Color.WHITE
        else Color.parseColor("#1F1F1F")
        val alpha = if (bgOverride != null) 255
        else WidgetBackground.backgroundAlpha(mode, prefs.widgetBgOpacity)
        fun withAlpha(color: Int, a: Int): Int = Color.argb(
            a.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color)
        )
        // Dark text when the shade is light, or when the background
        // color is light; transparent defaults to light text (the
        // reference look on a dark wallpaper). A picked text color
        // wins over all of this.
        val darkText = when {
            bgOverride == "light" -> true
            bgOverride == "dark" -> false
            mode == WidgetBackground.MODE_TRANSPARENT -> false
            else -> MaterialColors.onColor(base) == Color.BLACK
        }
        val text = if (customText != -1) customText
        else if (darkText) Color.parseColor("#1A1A1A") else Color.WHITE
        val muted = if (customText != -1) withAlpha(customText, 176)
        else if (darkText) Color.parseColor("#666666") else Color.parseColor("#B0B0B0")
        val highlightBox = if (customHl != -1) customHl else text
        val highlightText = if (customHl != -1) MaterialColors.onColor(customHl)
        else if (darkText) Color.WHITE else Color.parseColor("#1F1F1F")
        return WidgetColors(
            background = withAlpha(base, alpha),
            text = text,
            muted = muted,
            accent = accent,
            accentText = accentText,
            divider = text,
            highlightBox = highlightBox,
            highlightText = highlightText
        )
    }

    private fun presetPrimaryLight(context: Context, preset: String): Int {
        val res = when (preset) {
            "teal" -> R.color.preset_teal_primary
            "blue" -> R.color.preset_blue_primary
            "amber" -> R.color.preset_amber_primary
            "purple" -> R.color.preset_purple_primary
            "rose" -> R.color.preset_rose_primary
            else -> R.color.preset_green_primary
        }
        return ContextCompat.getColor(context, res)
    }
}
