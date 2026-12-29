package riiwa.shalattime.app

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import riiwa.shalattime.app.data.Prefs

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
     * 0.0.3: the accent is the custom widget color when one is picked
     * (Prefs.widgetColorArgb, -1 = follow the theme preset); the background
     * alpha comes from prefs.widgetBgOpacity (0–100); the highlight is the
     * reference's inverted box (box = text color, text = background color)
     * instead of the theme-colored box; the divider is solid text color.
     */
    fun widgetColors(context: Context, prefs: Prefs, bgOverride: String? = null): WidgetColors {
        val night = isNight(context)
        val custom = prefs.widgetColorArgb
        val accent = if (custom != -1) custom else presetPrimary(context, prefs.themePreset)
        val accentText = if (custom != -1) {
            riiwa.shalattime.app.widget.MaterialColors.onColor(custom)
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
        return when (bgOverride ?: prefs.widgetBg) {
            "light" -> {
                val bg = withAlpha(Color.WHITE, opacity)
                WidgetColors(
                    background = bg,
                    text = Color.parseColor("#1A1A1A"),
                    muted = Color.parseColor("#666666"),
                    accent = accent,
                    accentText = accentText,
                    divider = Color.parseColor("#1A1A1A"),
                    // Inverted box on light: black box, white text.
                    highlightBox = Color.parseColor("#1A1A1A"),
                    highlightText = Color.WHITE
                )
            }
            "transparent" -> if (night) {
                val bg = withAlpha(Color.parseColor("#1F1F1F"), opacity)
                WidgetColors(
                    background = bg,
                    text = Color.WHITE, muted = Color.parseColor("#B0B0B0"),
                    accent = accent, accentText = accentText,
                    divider = Color.WHITE,
                    highlightBox = Color.WHITE, highlightText = Color.parseColor("#1F1F1F")
                )
            } else {
                val bg = withAlpha(Color.WHITE, opacity)
                WidgetColors(
                    background = bg,
                    text = Color.parseColor("#1A1A1A"), muted = Color.parseColor("#666666"),
                    accent = accent, accentText = accentText,
                    divider = Color.parseColor("#1A1A1A"),
                    highlightBox = Color.parseColor("#1A1A1A"), highlightText = Color.WHITE
                )
            }
            else -> { // dark (default, matches the reference strip)
                val bg = withAlpha(Color.parseColor("#1F1F1F"), opacity)
                WidgetColors(
                    background = bg,
                    text = Color.WHITE,
                    muted = Color.parseColor("#B0B0B0"),
                    accent = accent,
                    accentText = accentText,
                    divider = Color.WHITE,
                    // Reference inverted box: white box, black text.
                    highlightBox = Color.WHITE,
                    highlightText = Color.parseColor("#1F1F1F")
                )
            }
        }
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
