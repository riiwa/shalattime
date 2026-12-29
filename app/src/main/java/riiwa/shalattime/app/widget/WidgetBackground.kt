package riiwa.shalattime.app.widget

/**
 * Strip-widget background modes (0.0.4).
 *
 * Three modes, replacing the 0.0.3 dark/light/transparent/opaque set:
 * - "solid": the widget color, fully opaque.
 * - "translucent": the same solid color at reduced opacity — the
 *   opacity comes from the existing opacity SeekBar
 *   (Prefs.widgetBgOpacity, 0–100), never a hardcoded value.
 * - "transparent": no background at all (alpha 0).
 *
 * The "solid color" is the widget background color picker
 * (Prefs.widgetBgColorArgb, -1 = Default): picking a color sets the
 * background; Default keeps the legacy dark/light base shade. Dark/light
 * is no longer a mode of its own — any shade is pickable, and the text
 * color follows the background's luminance (MaterialColors.onColor)
 * unless the text picker overrides it.
 *
 * Default is transparent, like the user's reference screenshot.
 * Migration from 0.0.3 is by derivation, not by rewriting prefs:
 * - fresh installs, and installs that never chose a background (the
 *   legacy `widget_bg` key was never written), get transparent;
 * - installs that DID choose map from what the old choice rendered:
 *   old "transparent" or opacity 0 -> transparent, opacity >= 100
 *   (old Opaque / Light) -> solid, anything else (old Dark at 90)
 *   -> translucent. The legacy base shade is kept for the Default
 *   color, so a legacy Light background stays light in solid mode.
 *
 * Pure logic (no Android dependencies) so it is unit-testable.
 */
object WidgetBackground {

    const val MODE_SOLID = "solid"
    const val MODE_TRANSLUCENT = "translucent"
    const val MODE_TRANSPARENT = "transparent"

    /**
     * @param stored the raw `widget_bg_mode` pref value, null if never set.
     * @param legacyBg the 0.0.3 `widget_bg` value ("dark" | "light" |
     *   "transparent").
     * @param legacyOpacity the 0.0.3 `widget_opacity` value (0–100).
     * @param hasLegacyBg whether the `widget_bg` key was ever written
     *   (false = the user never chose a background).
     */
    fun resolveMode(
        stored: String?,
        legacyBg: String?,
        legacyOpacity: Int,
        hasLegacyBg: Boolean
    ): String {
        if (stored == MODE_SOLID || stored == MODE_TRANSLUCENT || stored == MODE_TRANSPARENT) {
            return stored
        }
        if (!hasLegacyBg) return MODE_TRANSPARENT
        if (legacyBg == "transparent" || legacyOpacity <= 0) return MODE_TRANSPARENT
        if (legacyOpacity >= 100) return MODE_SOLID
        return MODE_TRANSLUCENT
    }

    /** Background alpha 0–255 for a mode at the given SeekBar opacity. */
    fun backgroundAlpha(mode: String, opacity: Int): Int = when (mode) {
        MODE_SOLID -> 255
        MODE_TRANSLUCENT -> (255 * opacity.coerceIn(0, 100) / 100).coerceIn(0, 255)
        else -> 0 // transparent (and any unknown value fails safe)
    }
}
