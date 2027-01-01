package riiwa.shalattime.app.data

import android.content.Context
import android.content.SharedPreferences
import riiwa.shalattime.app.widget.WidgetShown

class Prefs(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("shalat", Context.MODE_PRIVATE)

    init {
        // One-time migrations (0.0.7). Raw SharedPreferences API here,
        // not the property setters: the init block runs before the
        // properties below are declared, and Kotlin forbids assigning
        // them from it.
        // (1) The old single widget color becomes the new background
        // color, so a picked strip background survives the split into
        // three pickers. Runs once (flag), then costs one boolean read
        // per construction.
        if (!prefs.getBoolean("widget_colors_migrated", false)) {
            val old = prefs.getInt("widget_color_argb", -1)
            if (prefs.getInt("widget_bg_color_argb", -1) == -1 && old != -1) {
                prefs.edit().putInt("widget_bg_color_argb", old).apply()
            }
            prefs.edit().putBoolean("widget_colors_migrated", true).apply()
        }
        // (2) The old Sunrise/Duha show toggles become the new "Widget
        // to display" set, so an existing user's hidden columns stay
        // hidden under the single source of truth.
        if (!prefs.getBoolean("widget_shown_migrated", false)) {
            val shown = WidgetShown.DEFAULTS.toMutableSet()
            if (!prefs.getBoolean("widget_show_sunrise", true)) shown.remove(Prayer.SUNRISE)
            if (!prefs.getBoolean("widget_show_duha", true)) shown.remove(Prayer.DUHA)
            prefs.edit().putString("widget_shown_prayers", WidgetShown.toCsv(shown)).apply()
            prefs.edit().putBoolean("widget_shown_migrated", true).apply()
        }
    }

    // --- Calculation ---
    var methodPreset: String
        get() = prefs.getString("method", "kemenag") ?: "kemenag"
        set(value) = prefs.edit().putString("method", value).apply()

    /** True once the user has picked a method themselves in Settings. */
    var methodExplicit: Boolean
        get() = prefs.getBoolean("method_explicit", false)
        set(value) = prefs.edit().putBoolean("method_explicit", value).apply()

    var fajrAngle: Float
        get() = prefs.getFloat("fajr_angle", 20f)
        set(value) = prefs.edit().putFloat("fajr_angle", value).apply()

    var ishaAngle: Float
        get() = prefs.getFloat("isha_angle", 18f)
        set(value) = prefs.edit().putFloat("isha_angle", value).apply()

    var fajrOffset: Int
        get() = prefs.getInt("fajr_offset", 0)
        set(value) = prefs.edit().putInt("fajr_offset", value).apply()

    var sunriseOffset: Int
        get() = prefs.getInt("sunrise_offset", 0)
        set(value) = prefs.edit().putInt("sunrise_offset", value).apply()

    var dhuhrOffset: Int
        get() = prefs.getInt("dhuhr_offset", 0)
        set(value) = prefs.edit().putInt("dhuhr_offset", value).apply()

    var asrOffset: Int
        get() = prefs.getInt("asr_offset", 0)
        set(value) = prefs.edit().putInt("asr_offset", value).apply()

    var maghribOffset: Int
        get() = prefs.getInt("maghrib_offset", 0)
        set(value) = prefs.edit().putInt("maghrib_offset", value).apply()

    var ishaOffset: Int
        get() = prefs.getInt("isha_offset", 0)
        set(value) = prefs.edit().putInt("isha_offset", value).apply()

    /** Duha = sunrise + this many minutes (default 20). */
    var duhaOffsetMin: Int
        get() = prefs.getInt("duha_offset", 20)
        set(value) = prefs.edit().putInt("duha_offset", value).apply()

    // --- Location ---
    var selectedCity: String?
        get() = prefs.getString("city", null)
        set(value) = prefs.edit().putString("city", value).apply()

    /** Coordinates/timezone of the picked DB city (0.0.5) — the
     * 10-city list only stores names, so a picked DB city needs its
     * own coords. Null = resolve from Cities.ALL / the DB by name. */
    var selectedCityLat: Double?
        get() = if (prefs.contains("city_lat")) prefs.getFloat("city_lat", 0f).toDouble() else null
        set(value) = if (value == null) prefs.edit().remove("city_lat").apply()
            else prefs.edit().putFloat("city_lat", value.toFloat()).apply()

    var selectedCityLon: Double?
        get() = if (prefs.contains("city_lon")) prefs.getFloat("city_lon", 0f).toDouble() else null
        set(value) = if (value == null) prefs.edit().remove("city_lon").apply()
            else prefs.edit().putFloat("city_lon", value.toFloat()).apply()

    var selectedCityTz: String?
        get() = prefs.getString("city_tz", null)
        set(value) = prefs.edit().putString("city_tz", value).apply()

    var selectedCityCountry: String?
        get() = prefs.getString("city_cc", null)
        set(value) = prefs.edit().putString("city_cc", value).apply()

    /** Store a picked DB city in one call (name + coords + tz + country). */
    fun setSelectedDbCity(city: riiwa.shalattime.app.location.DbCity) {
        selectedCity = city.name
        selectedCityLat = city.lat
        selectedCityLon = city.lon
        selectedCityTz = city.tzId
        selectedCityCountry = city.countryCode
    }

    /** Auto location (GPS) on by default; off = manual city. */
    var autoLocation: Boolean
        get() = prefs.getBoolean("auto_location", true)
        set(value) = prefs.edit().putBoolean("auto_location", value).apply()

    // --- Custom timetable file (0.0.6, original-apk fidelity) ---
    /** Times come from the user-picked CSV instead of calculation. */
    var useCustomTimetable: Boolean
        get() = prefs.getBoolean("use_custom_timetable", false)
        set(value) = prefs.edit().putBoolean("use_custom_timetable", value).apply()

    /** Location name the user typed when picking the file. */
    var customTimetableName: String
        get() = prefs.getString("custom_timetable_name", "") ?: ""
        set(value) = prefs.edit().putString("custom_timetable_name", value).apply()

    /** "Use file time if available" (original's KEY_USE_FILE, default true). */
    var useFileTime: Boolean
        get() = prefs.getBoolean("use_file_time", true)
        set(value) = prefs.edit().putBoolean("use_file_time", value).apply()

    var lastLat: Double
        get() = prefs.getFloat("last_lat", 0f).toDouble()
        set(value) = prefs.edit().putFloat("last_lat", value.toFloat()).apply()

    var lastLon: Double
        get() = prefs.getFloat("last_lon", 0f).toDouble()
        set(value) = prefs.edit().putFloat("last_lon", value.toFloat()).apply()

    var locationPermissionAsked: Boolean
        get() = prefs.getBoolean("location_permission_asked", false)
        set(value) = prefs.edit().putBoolean("location_permission_asked", value).apply()

    // Reverse-geocode cache (Nominatim, keyed by rounded coords).
    var lastGeocodeKey: String?
        get() = prefs.getString("geocode_key", null)
        set(value) = prefs.edit().putString("geocode_key", value).apply()

    var lastPlaceLabel: String?
        get() = prefs.getString("place_label", null)
        set(value) = prefs.edit().putString("place_label", value).apply()

    var lastCountryCode: String?
        get() = prefs.getString("country_code", null)
        set(value) = prefs.edit().putString("country_code", value).apply()

    /** Aladhan method id auto-detected from country (0 = none). */
    var detectedMethodId: Int
        get() = prefs.getInt("detected_method", 0)
        set(value) = prefs.edit().putInt("detected_method", value).apply()

    // --- Appearance ---
    /** green | teal | blue | amber | purple | rose */
    var themePreset: String
        get() = prefs.getString("theme_preset", "green") ?: "green"
        set(value) = prefs.edit().putString("theme_preset", value).apply()

    /** system | light | dark */
    var themeMode: String
        get() = prefs.getString("theme_mode", "system") ?: "system"
        set(value) = prefs.edit().putString("theme_mode", value).apply()

    /** small | medium | large */
    var textSize: String
        get() = prefs.getString("text_size", "medium") ?: "medium"
        set(value) = prefs.edit().putString("text_size", value).apply()

    // --- Fonts (0.0.5; keys validated by AppFonts) ---
    /** Quran Arabic font: amiri (default) | kfgqpc | scheherazade. */
    var quranFont: String
        get() = prefs.getString("quran_font", "amiri") ?: "amiri"
        set(value) = prefs.edit().putString("quran_font", value).apply()

    /** UI font: system (default, the device's own font) | noto_sans. */
    var uiFont: String
        get() = prefs.getString("ui_font", "system") ?: "system"
        set(value) = prefs.edit().putString("ui_font", value).apply()

    // --- App language (0.0.8; 15 languages + "system") ---
    var appLanguage: String
        get() = prefs.getString("app_language", "system") ?: "system"
        set(value) = prefs.edit().putString("app_language", value).apply()

    // --- Indonesian spelling (0.0.10) ---
    /** "ebi" (Baku/KBBI: Zuhur, Asar, Magrib) | "kemenag" (Dhuhur,
     * Ashar, Maghrib). Default "ebi". Only applies when the effective
     * language is Indonesian; all other languages ignore it.
     * Switching spelling never wipes custom names (they are stored
     * separately, per language, below). */
    var idSpelling: String
        get() = riiwa.shalattime.app.widget.WidgetLabels.normalizeSpelling(
            prefs.getString("id_spelling", "ebi")
        )
        set(value) = prefs.edit().putString(
            "id_spelling",
            riiwa.shalattime.app.widget.WidgetLabels.normalizeSpelling(value)
        ).apply()

    // --- Custom prayer names (0.0.10) ---
    //
    // Stored PER effective language ("custom_name_<lang>_<prayer>"):
    // an Indonesian custom name never leaks into Arabic, and
    // switching app language shows that language's own custom names
    // (usually none — the preset). Switching EBI/Kemenag never wipes
    // them either: a custom name overrides the preset for that prayer
    // only, untouched prayers keep following the preset. Clearing a
    // custom name (empty field) removes its key, reverting that
    // prayer to the preset. Length is capped by
    // WidgetLabels.sanitizeCustomName (20 chars) at write time.
    // Deliberately NOT touched by resetWidgetSettings(): these are
    // language prefs, like appLanguage, not widget settings.
    fun customPrayerName(lang: String, prayer: Prayer): String? =
        riiwa.shalattime.app.widget.WidgetLabels.sanitizeCustomName(
            prefs.getString("custom_name_${lang}_${prayer.name.lowercase()}", null)
        )

    fun setCustomPrayerName(lang: String, prayer: Prayer, raw: String?) {
        val key = "custom_name_${lang}_${prayer.name.lowercase()}"
        val clean = riiwa.shalattime.app.widget.WidgetLabels.sanitizeCustomName(raw)
        if (clean == null) prefs.edit().remove(key).apply()
        else prefs.edit().putString(key, clean).apply()
    }

    /** Remove every custom name for one language (the "Reset all to
     * preset" action); other languages' custom names are untouched. */
    fun resetCustomPrayerNames(lang: String) {
        val editor = prefs.edit()
        for (prayer in Prayer.values()) {
            editor.remove("custom_name_${lang}_${prayer.name.lowercase()}")
        }
        editor.apply()
    }

    // --- Online prayer times (Aladhan, opt-in) ---
    var onlineTimes: Boolean
        get() = prefs.getBoolean("online_times", false)
        set(value) = prefs.edit().putBoolean("online_times", value).apply()

    // Last good online response, for offline fallback + widgets (yyyy-MM-dd).
    var cachedOnlineDay: String?
        get() = prefs.getString("online_day", null)
        set(value) = prefs.edit().putString("online_day", value).apply()

    var cachedHijriDay: Int
        get() = prefs.getInt("online_hijri_day", 0)
        set(value) = prefs.edit().putInt("online_hijri_day", value).apply()

    var cachedHijriMonth: Int
        get() = prefs.getInt("online_hijri_month", 0)
        set(value) = prefs.edit().putInt("online_hijri_month", value).apply()

    var cachedHijriYear: Int
        get() = prefs.getInt("online_hijri_year", 0)
        set(value) = prefs.edit().putInt("online_hijri_year", value).apply()

    private fun cachedTime(key: String) = prefs.getLong(key, -1L)
    private fun setCachedTime(key: String, value: Long) =
        prefs.edit().putLong(key, value).apply()

    var cachedFajr: Long get() = cachedTime("online_fajr"); set(v) = setCachedTime("online_fajr", v)
    var cachedSunrise: Long get() = cachedTime("online_sunrise"); set(v) = setCachedTime("online_sunrise", v)
    var cachedDhuhr: Long get() = cachedTime("online_dhuhr"); set(v) = setCachedTime("online_dhuhr", v)
    var cachedAsr: Long get() = cachedTime("online_asr"); set(v) = setCachedTime("online_asr", v)
    var cachedMaghrib: Long get() = cachedTime("online_maghrib"); set(v) = setCachedTime("online_maghrib", v)
    var cachedIsha: Long get() = cachedTime("online_isha"); set(v) = setCachedTime("online_isha", v)

    // --- Battery exemption ---
    var batteryAsked: Boolean
        get() = prefs.getBoolean("battery_asked", false)
        set(value) = prefs.edit().putBoolean("battery_asked", value).apply()

    // --- Jumuah / Dhuhr on Friday (0.0.9) ---
    /**
     * Show Jumuah on Friday (default false, 0.0.9).
     * When OFF, Friday shows DHUHR (Jumuah is obligatory for men, not for women).
     * When ON, Friday shows Jumuah as in 0.0.7/0.0.8.
     */
    var showJumuah: Boolean
        get() = prefs.getBoolean("show_jumuah", false)
        set(value) = prefs.edit().putBoolean("show_jumuah", value).apply()

    // --- Hijri date ---
    /** User day-shift for the calculated Hijri date: -1, 0 or +1. */
    var hijriShift: Int
        get() = prefs.getInt("hijri_shift", 0)
        set(value) = prefs.edit().putInt("hijri_shift", value).apply()

    /**
     * Hijri day rolls over at Maghrib (0.0.7, the original's General
     * setting, default ON): the Islamic day starts at sunset. When OFF
     * it rolls over at midnight instead. The ± shift still applies on
     * top of whichever rule is active.
     */
    var hijriRolloverMaghrib: Boolean
        get() = prefs.getBoolean("hijri_rollover_maghrib", true)
        set(value) = prefs.edit().putBoolean("hijri_rollover_maghrib", value).apply()

    // --- Alarm sound per prayer: default | adhan | silent ---
    fun alarmSound(prayer: Prayer): String =
        prefs.getString("sound_${prayer.name.lowercase()}", "default") ?: "default"

    fun setAlarmSound(prayer: Prayer, sound: String) =
        prefs.edit().putString("sound_${prayer.name.lowercase()}", sound).apply()

    /**
     * Per-prayer minute offset, mapped onto the existing offset prefs
     * (the original's `prayer_offset_N` IS the per-prayer offset).
     * Imsak derives from Fajr so it shares Fajr's offset; Duha has no
     * offset of its own (it is sunrise + duhaOffsetMin).
     */
    fun prayerOffset(prayer: Prayer): Int = when (prayer) {
        Prayer.FAJR, Prayer.IMSAK -> fajrOffset
        Prayer.SUNRISE -> sunriseOffset
        Prayer.DHUHR, Prayer.JUMUAH -> dhuhrOffset
        Prayer.ASR -> asrOffset
        Prayer.MAGHRIB -> maghribOffset
        Prayer.ISHA -> ishaOffset
        else -> 0
    }

    fun setPrayerOffset(prayer: Prayer, value: Int) {
        when (prayer) {
            Prayer.FAJR, Prayer.IMSAK -> fajrOffset = value
            Prayer.SUNRISE -> sunriseOffset = value
            Prayer.DHUHR, Prayer.JUMUAH -> dhuhrOffset = value
            Prayer.ASR -> asrOffset = value
            Prayer.MAGHRIB -> maghribOffset = value
            Prayer.ISHA -> ishaOffset = value
            else -> Unit
        }
    }

    // --- Strip widget ---
    /** dark | light | transparent — 0.0.3 base shade. Kept in 0.0.4 as
     * the background base for the Default widget color and as the
     * migration source for the background mode; no longer a mode
     * of its own (modes are solid / translucent / transparent). */
    var widgetBg: String
        get() = prefs.getString("widget_bg", "dark") ?: "dark"
        set(value) = prefs.edit().putString("widget_bg", value).apply()

    /** Whether the legacy `widget_bg` key was ever written — false on
     * fresh installs and on installs that never chose a background,
     * which is how the 0.0.4 transparent default is told apart from
     * an explicit legacy choice (see WidgetBackground.resolveMode). */
    val hasWidgetBg: Boolean
        get() = prefs.contains("widget_bg")

    /** Raw stored background mode ("solid" | "translucent" |
     * "transparent"), null if the user never picked one. Resolve it
     * with WidgetBackground.resolveMode, never with a bare default. */
    var widgetBgModeStored: String?
        get() = prefs.getString("widget_bg_mode", null)
        set(value) = prefs.edit().putString("widget_bg_mode", value).apply()

    var widgetShowSunrise: Boolean
        get() = prefs.getBoolean("widget_show_sunrise", true)
        set(value) = prefs.edit().putBoolean("widget_show_sunrise", value).apply()

    var widgetShowDuha: Boolean
        get() = prefs.getBoolean("widget_show_duha", true)
        set(value) = prefs.edit().putBoolean("widget_show_duha", value).apply()

    /**
     * "Widget to display" (0.0.7): the prayers with a strip column.
     * Stored as a CSV of Prayer names; the single source of truth for
     * column visibility — the old widgetShowSunrise/widgetShowDuha
     * toggles were migrated into it once and are no longer read by
     * the strip. Default: everything except Imsak.
     */
    var widgetShownPrayers: Set<Prayer>
        get() = WidgetShown.parse(prefs.getString("widget_shown_prayers", null))
        set(value) = prefs.edit().putString("widget_shown_prayers", WidgetShown.toCsv(value)).apply()

    var widgetShowHijri: Boolean
        get() = prefs.getBoolean("widget_show_hijri", true)
        set(value) = prefs.edit().putBoolean("widget_show_hijri", value).apply()

    var widgetShowLocation: Boolean
        get() = prefs.getBoolean("widget_show_location", true)
        set(value) = prefs.edit().putBoolean("widget_show_location", value).apply()

    var widgetClock24: Boolean
        get() = prefs.getBoolean("widget_clock24", true)
        set(value) = prefs.edit().putBoolean("widget_clock24", value).apply()

    /** system | id | en | ar | ms | tr — prayer-name language on the strip widget. */
    var widgetLabelLang: String
        get() = prefs.getString("widget_label_lang", "system") ?: "system"
        set(value) = prefs.edit().putString("widget_label_lang", value).apply()

    /**
     * Strip-widget font (0.0.7): system | noto_sans | amiri | kfgqpc |
     * scheherazade — all from the fonts already bundled for the Quran
     * reader / UI, no new files. "system" is the device font.
     */
    var widgetFont: String
        get() = prefs.getString("widget_font", "system") ?: "system"
        set(value) = prefs.edit().putString("widget_font", value).apply()

    /**
     * Strip-widget text weight (0.0.7): default (times bold, labels
     * regular, header regular) | bold | regular.
     */
    var widgetFontWeight: String
        get() = prefs.getString("widget_font_weight", "default") ?: "default"
        set(value) = prefs.edit().putString("widget_font_weight", value).apply()

    // --- Per-element strip-widget font & weight (0.0.8) ---
    // Null/empty means "inherit the global widgetFont / widgetFontWeight".
    var widgetFontTimes: String?
        get() = prefs.getString("widget_font_times", null)
        set(value) = prefs.edit().putString("widget_font_times", value).apply()

    var widgetWeightTimes: String?
        get() = prefs.getString("widget_weight_times", null)
        set(value) = prefs.edit().putString("widget_weight_times", value).apply()

    var widgetFontLabels: String?
        get() = prefs.getString("widget_font_labels", null)
        set(value) = prefs.edit().putString("widget_font_labels", value).apply()

    var widgetWeightLabels: String?
        get() = prefs.getString("widget_weight_labels", null)
        set(value) = prefs.edit().putString("widget_weight_labels", value).apply()

    var widgetFontHeader: String?
        get() = prefs.getString("widget_font_header", null)
        set(value) = prefs.edit().putString("widget_font_header", value).apply()

    var widgetWeightHeader: String?
        get() = prefs.getString("widget_weight_header", null)
        set(value) = prefs.edit().putString("widget_weight_header", value).apply()

    // --- Strip widget, 0.0.3 (original-apk options) ---
    /** Highlight the NEXT prayer instead of the current one (original hlg_next). */
    var widgetHighlightNext: Boolean
        get() = prefs.getBoolean("widget_hlg_next", false)
        set(value) = prefs.edit().putBoolean("widget_hlg_next", value).apply()

    /** Custom widget color as ARGB int; -1 = follow the theme preset.
     *  0.0.7: RETIRED as a live setting — the single picker is replaced
     *  by the three separate text / background / highlight pickers
     *  below. Kept only as the migration source (see init). */
    var widgetColorArgb: Int
        get() = prefs.getInt("widget_color_argb", -1)
        set(value) = prefs.edit().putInt("widget_color_argb", value).apply()

    /**
     * Strip-widget text color (0.0.7): the times + labels text. -1 =
     * default (derived from the background/scheme, as before). The
     * muted (passed-prayer) text is the same color at reduced alpha.
     */
    var widgetTextColorArgb: Int
        get() = prefs.getInt("widget_text_color_argb", -1)
        set(value) = prefs.edit().putInt("widget_text_color_argb", value).apply()

    /**
     * Strip-widget background color (0.0.7): the strip background base.
     * -1 = default (legacy dark/light shade). The solid / translucent /
     * transparent background mode still applies its alpha on top.
     */
    var widgetBgColorArgb: Int
        get() = prefs.getInt("widget_bg_color_argb", -1)
        set(value) = prefs.edit().putInt("widget_bg_color_argb", value).apply()

    /**
     * Strip-widget highlight color (0.0.7): the current-prayer box. -1
     * = default (the reference's inverted box: box = text color).
     */
    var widgetHighlightColorArgb: Int
        get() = prefs.getInt("widget_highlight_color_argb", -1)
        set(value) = prefs.edit().putInt("widget_highlight_color_argb", value).apply()

    /**
     * Restore ALL widget settings to their defaults in one go (0.0.7,
     * "Reset widget"): background mode + opacity, the three custom
     * colors, text size, font + weight, label language, show toggles,
     * clock format, date format, highlight mode. The app theme accent
     * (customAccentArgb) is NOT a widget setting and is left alone.
     * Text size is shared with the main prayer list, so it resets too.
     */
    fun resetWidgetSettings() {
        prefs.edit()
            .putString("widget_bg", null) // removes the legacy key: fresh-install default (transparent)
            .putString("widget_bg_mode", null)
            .putInt("widget_opacity", 90)
            .putInt("widget_date_format", 0)
            .putBoolean("widget_show_sunrise", true)
            .putBoolean("widget_show_duha", true)
            .putBoolean("widget_show_hijri", true)
            .putBoolean("widget_show_location", true)
            .putBoolean("widget_clock24", true)
            .putString("widget_label_lang", "system")
            .putString("widget_font", "system")
            .putString("widget_font_weight", "default")
            .remove("widget_font_times")
            .remove("widget_weight_times")
            .remove("widget_font_labels")
            .remove("widget_weight_labels")
            .remove("widget_font_header")
            .remove("widget_weight_header")
            .putBoolean("widget_hlg_next", false)
            .putString("widget_shown_prayers", WidgetShown.toCsv(WidgetShown.DEFAULTS))
            .putInt("widget_text_color_argb", -1)
            .putInt("widget_bg_color_argb", -1)
            .putInt("widget_highlight_color_argb", -1)
            .putInt("widget_color_argb", -1)
            .putString("widget_color_name", "Default")
            .putString("text_size", "medium")
            .apply()
    }

    /** App theme accent as ARGB int (0.0.5, from the custom color
     * picker); -1 = follow the theme preset. Applied to the main hero
     * card + next-prayer highlight; the widget uses widgetColorArgb. */
    var customAccentArgb: Int
        get() = prefs.getInt("custom_accent_argb", -1)
        set(value) = prefs.edit().putInt("custom_accent_argb", value).apply()

    /** Custom widget color name, e.g. "Green_600" (original ColorMaterial Seal); "Default" = theme. */
    var widgetColorName: String
        get() = prefs.getString("widget_color_name", "Default") ?: "Default"
        set(value) = prefs.edit().putString("widget_color_name", value).apply()

    /** Widget background opacity 0–100 (original: opaque/translucent/transparent + SeekBar). */
    var widgetBgOpacity: Int
        get() = prefs.getInt("widget_opacity", 90)
        set(value) = prefs.edit().putInt("widget_opacity", value).apply()

    /** Widget header date format 0–5 (original date_format): 0 Hijri only (reference),
     * 1 weekday + Hijri, 2 Gregorian, 3 weekday + Gregorian, 4 short Gregorian + Hijri,
     * 5 short weekday + Gregorian + Hijri. */
    var widgetDateFormat: Int
        get() = prefs.getInt("widget_date_format", 0)
        set(value) = prefs.edit().putInt("widget_date_format", value).apply()

    // --- Advanced calculation (0.0.7, the original's Calc settings) ---
    //
    // "Use default settings" ON (the default) means the chosen method's
    // own values drive the engine; OFF shows the advanced fields and
    // the values below win over the method table. Picking a method
    // prefills these fields with that method's defaults.
    /** Use the method defaults (true) or the advanced values below (false). */
    var calcUseDefaults: Boolean
        get() = prefs.getBoolean("calc_use_defaults", true)
        set(value) = prefs.edit().putBoolean("calc_use_defaults", value).apply()

    /** Maghrib base: "time" (sunset + [maghribMinutes]) | "angle" ([maghribAngle]° below horizon). */
    var maghribMode: String
        get() = prefs.getString("calc_maghrib_mode", "time") ?: "time"
        set(value) = prefs.edit().putString("calc_maghrib_mode", value).apply()

    /** Minutes after sunset when Maghrib is time-based (0 = at sunset). */
    var maghribMinutes: Int
        get() = prefs.getInt("calc_maghrib_minutes", 0)
        set(value) = prefs.edit().putInt("calc_maghrib_minutes", value).apply()

    /** Sun angle for Maghrib when angle-based (0.833 = sunset). */
    var maghribAngle: Float
        get() = prefs.getFloat("calc_maghrib_angle", 0.833f)
        set(value) = prefs.edit().putFloat("calc_maghrib_angle", value).apply()

    /** Isha base: "angle" ([ishaAngle]°) | "time" (Maghrib + [ishaMinutes]). */
    var ishaMode: String
        get() = prefs.getString("calc_isha_mode", "angle") ?: "angle"
        set(value) = prefs.edit().putString("calc_isha_mode", value).apply()

    /** Minutes after Maghrib when Isha is time-based (Makkah uses 90). */
    var ishaMinutes: Int
        get() = prefs.getInt("calc_isha_minutes", 90)
        set(value) = prefs.edit().putInt("calc_isha_minutes", value).apply()

    /** High-latitude adjustment: "none" | "middle" | "seventh" | "angle". */
    var highLat: String
        get() = prefs.getString("calc_high_lat", "none") ?: "none"
        set(value) = prefs.edit().putString("calc_high_lat", value).apply()

    /** Which method's tune was folded into the user offsets when
     * "Use default settings" was turned off (0.0.7); null = nothing
     * folded. See [foldMethodTune]. */
    var calcTuneFoldedFrom: String?
        get() = prefs.getString("calc_tune_folded_from", null)
        set(value) = prefs.edit().putString("calc_tune_folded_from", value).apply()

    /**
     * Fold a method's tune into the user's per-prayer offsets (or back
     * out). When defaults are ON, createCalculator adds the method tune
     * on top of the user offsets; when OFF it uses the offsets alone —
     * so turning defaults off would shift the times by the tune (up to
     * 4 min for Sihat). Folding the tune in on the OFF transition (and
     * back out on the ON transition, when the method is unchanged)
     * keeps the times stable across the toggle, like the original's
     * tune field does.
     */
    fun foldMethodTune(method: CalculationMethods.Method, foldIn: Boolean) {
        val sign = if (foldIn) 1 else -1
        fajrOffset += sign * method.tune[0]
        sunriseOffset += sign * method.tune[1]
        dhuhrOffset += sign * method.tune[2]
        asrOffset += sign * method.tune[3]
        maghribOffset += sign * method.tune[4]
        ishaOffset += sign * method.tune[5]
        calcTuneFoldedFrom = if (foldIn) method.key else null
    }

    // --- Calculation: Asr juristic (original asr_juristic) ---
    /** "shafi" (shadow factor 1) | "hanafi" (factor 2). */
    var asrJuristic: String
        get() = prefs.getString("asr_juristic", "shafi") ?: "shafi"
        set(value) = prefs.edit().putString("asr_juristic", value).apply()

    // --- Per-prayer settings (original PrayerPrefFragment keys, own storage) ---
    // Only the five obligatory prayers have alarms; Jumuah shares Dhuhr's
    // settings (Friday's Dhuhr alarm IS the Jumuah alarm).
    private fun alarmPrayer(prayer: Prayer): Prayer =
        if (prayer == Prayer.JUMUAH) Prayer.DHUHR else prayer

    fun prayerUseDefaults(prayer: Prayer): Boolean =
        prefs.getBoolean("prayer_default_${alarmPrayer(prayer).name.lowercase()}", true)

    fun setPrayerUseDefaults(prayer: Prayer, value: Boolean) =
        prefs.edit().putBoolean("prayer_default_${alarmPrayer(prayer).name.lowercase()}", value).apply()

    fun prayerAlertEnabled(prayer: Prayer): Boolean =
        prefs.getBoolean("prayer_alert_${alarmPrayer(prayer).name.lowercase()}", true)

    fun setPrayerAlertEnabled(prayer: Prayer, value: Boolean) =
        prefs.edit().putBoolean("prayer_alert_${alarmPrayer(prayer).name.lowercase()}", value).apply()

    /** Minutes before the prayer time the alert fires (0 = at the time). */
    fun prayerAlertMinutes(prayer: Prayer): Int =
        prefs.getInt("alert_time_${alarmPrayer(prayer).name.lowercase()}", 0)

    fun setPrayerAlertMinutes(prayer: Prayer, value: Int) =
        prefs.edit().putInt("alert_time_${alarmPrayer(prayer).name.lowercase()}", value).apply()

    fun prayerAutoSilent(prayer: Prayer): Boolean =
        prefs.getBoolean("auto_silent_${alarmPrayer(prayer).name.lowercase()}", false)

    fun setPrayerAutoSilent(prayer: Prayer, value: Boolean) =
        prefs.edit().putBoolean("auto_silent_${alarmPrayer(prayer).name.lowercase()}", value).apply()

    fun prayerSilentDuration(prayer: Prayer): Int =
        prefs.getInt("silent_duration_${alarmPrayer(prayer).name.lowercase()}", 20)

    fun setPrayerSilentDuration(prayer: Prayer, value: Int) =
        prefs.edit().putInt("silent_duration_${alarmPrayer(prayer).name.lowercase()}", value).apply()

    fun prayerAutoAzan(prayer: Prayer): Boolean =
        prefs.getBoolean("auto_azan_${alarmPrayer(prayer).name.lowercase()}", true)

    fun setPrayerAutoAzan(prayer: Prayer, value: Boolean) =
        prefs.edit().putBoolean("auto_azan_${alarmPrayer(prayer).name.lowercase()}", value).apply()

    // --- Global defaults for per-prayer settings (original DefaultPrefFragment) ---
    var defaultAlertMinutes: Int
        get() = prefs.getInt("default_alert_time", 0)
        set(value) = prefs.edit().putInt("default_alert_time", value).apply()

    var defaultSilentDuration: Int
        get() = prefs.getInt("default_silent_duration", 20)
        set(value) = prefs.edit().putInt("default_silent_duration", value).apply()

    var defaultAutoSilent: Boolean
        get() = prefs.getBoolean("default_auto_silent", false)
        set(value) = prefs.edit().putBoolean("default_auto_silent", value).apply()

    var defaultAutoAzan: Boolean
        get() = prefs.getBoolean("default_auto_azan", true)
        set(value) = prefs.edit().putBoolean("default_auto_azan", value).apply()

    /** Effective values: per-prayer setting, or the global default when "use defaults" is on. */
    fun effectiveAlertEnabled(prayer: Prayer): Boolean =
        if (prayerUseDefaults(prayer)) prayer in defaultAlertSet else prayerAlertEnabled(prayer)

    fun effectiveAlertMinutes(prayer: Prayer): Int =
        if (prayerUseDefaults(prayer)) defaultAlertMinutes else prayerAlertMinutes(prayer)

    fun effectiveAutoSilent(prayer: Prayer): Boolean =
        if (prayerUseDefaults(prayer)) defaultAutoSilent else prayerAutoSilent(prayer)

    fun effectiveSilentDuration(prayer: Prayer): Int =
        if (prayerUseDefaults(prayer)) defaultSilentDuration else prayerSilentDuration(prayer)

    fun effectiveAutoAzan(prayer: Prayer): Boolean =
        if (prayerUseDefaults(prayer)) defaultAutoAzan else prayerAutoAzan(prayer)

    // --- Ongoing notification widget (original pref_notify: widget_notification + options) ---
    var notifWidget: Boolean
        get() = prefs.getBoolean("notif_widget", true)
        set(value) = prefs.edit().putBoolean("notif_widget", value).apply()

    var notifWidgetBg: Boolean
        get() = prefs.getBoolean("notif_widget_bgr", false)
        set(value) = prefs.edit().putBoolean("notif_widget_bgr", value).apply()

    var notifWidgetInverse: Boolean
        get() = prefs.getBoolean("notif_widget_inverse", false)
        set(value) = prefs.edit().putBoolean("notif_widget_inverse", value).apply()

    var notifWidgetLocation: Boolean
        get() = prefs.getBoolean("notif_widget_location", false)
        set(value) = prefs.edit().putBoolean("notif_widget_location", value).apply()

    // --- Default alert set (0.0.7, the original's Default Alert dialog) ---
    //
    // The single source of truth for which prayers alert when they use
    // the defaults (see [effectiveAlertEnabled]): the multi-select
    // dialog in Settings writes this set, and the per-prayer screen
    // shows the same value via [effectiveAlertEnabled] — one stored
    // set, two views of it. The per-prayer `prayer_alert_*` keys are
    // only consulted when a prayer does NOT use defaults.
    // Stored as a comma-separated list of Prayer names; the original's
    // defaults are Subuh, Terbit, Zuhur, Asar, Magrib, Isya (its
    // `default_solat` array {1,2,4,6,7,8}).
    var defaultAlertSet: Set<Prayer>
        get() {
            val raw = prefs.getString("default_alert_prayers", null)
                ?: return AlertPrayers.DEFAULTS
            return AlertPrayers.parse(raw)
        }
        set(value) = prefs.edit().putString(
            "default_alert_prayers", AlertPrayers.toCsv(value)
        ).apply()

    // --- Tasbih ---
    var tasbihDhikr: Int
        get() = prefs.getInt("tasbih_dhikr", 0)
        set(value) = prefs.edit().putInt("tasbih_dhikr", value).apply()

    var tasbihVibrate: Boolean
        get() = prefs.getBoolean("tasbih_vibrate", true)
        set(value) = prefs.edit().putBoolean("tasbih_vibrate", value).apply()

    fun tasbihCount(index: Int): Int = prefs.getInt("tasbih_count_$index", 0)
    fun setTasbihCount(index: Int, count: Int) =
        prefs.edit().putInt("tasbih_count_$index", count).apply()
}
