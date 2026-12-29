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
        val divider: Int
    )

    /**
     * Explicit colors for RemoteViews, which cannot resolve theme attributes.
     * bgStyle: dark | light | transparent (from prefs).
     */
    fun widgetColors(context: Context, prefs: Prefs): WidgetColors {
        val night = isNight(context)
        val accent = presetPrimary(context, prefs.themePreset)
        val accentText = presetOnPrimary(context, prefs.themePreset)
        return when (prefs.widgetBg) {
            "light" -> WidgetColors(
                background = Color.WHITE,
                text = Color.parseColor("#1A1A1A"),
                muted = Color.parseColor("#666666"),
                accent = presetPrimaryLight(context, prefs.themePreset),
                accentText = Color.WHITE,
                divider = Color.parseColor("#33000000")
            )
            "transparent" -> if (night) {
                WidgetColors(Color.TRANSPARENT, Color.WHITE, Color.parseColor("#B0B0B0"),
                    accent, accentText, Color.parseColor("#33FFFFFF"))
            } else {
                WidgetColors(Color.TRANSPARENT, Color.parseColor("#1A1A1A"), Color.parseColor("#666666"),
                    presetPrimaryLight(context, prefs.themePreset), Color.WHITE, Color.parseColor("#33000000"))
            }
            else -> WidgetColors( // dark (default, matches the reference strip)
                background = Color.parseColor("#E61F1F1F"),
                text = Color.WHITE,
                muted = Color.parseColor("#B0B0B0"),
                accent = accent,
                accentText = accentText,
                divider = Color.parseColor("#33FFFFFF")
            )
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
