package riiwa.shalattime.app.data

import android.content.Context
import android.content.SharedPreferences

class Prefs(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("shalat", Context.MODE_PRIVATE)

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

    // --- Hijri date ---
    /** User day-shift for the calculated Hijri date: -1, 0 or +1. */
    var hijriShift: Int
        get() = prefs.getInt("hijri_shift", 0)
        set(value) = prefs.edit().putInt("hijri_shift", value).apply()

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

    var widgetShowHijri: Boolean
        get() = prefs.getBoolean("widget_show_hijri", true)
        set(value) = prefs.edit().putBoolean("widget_show_hijri", value).apply()

    var widgetShowLocation: Boolean
        get() = prefs.getBoolean("widget_show_location", true)
        set(value) = prefs.edit().putBoolean("widget_show_location", value).apply()

    var widgetClock24: Boolean
        get() = prefs.getBoolean("widget_clock24", true)
        set(value) = prefs.edit().putBoolean("widget_clock24", value).apply()

    /** system | id | en — prayer-name language on the strip widget. */
    var widgetLabelLang: String
        get() = prefs.getString("widget_label_lang", "system") ?: "system"
        set(value) = prefs.edit().putString("widget_label_lang", value).apply()

    // --- Strip widget, 0.0.3 (original-apk options) ---
    /** Highlight the NEXT prayer instead of the current one (original hlg_next). */
    var widgetHighlightNext: Boolean
        get() = prefs.getBoolean("widget_hlg_next", false)
        set(value) = prefs.edit().putBoolean("widget_hlg_next", value).apply()

    /** Custom widget color as ARGB int; -1 = follow the theme preset. */
    var widgetColorArgb: Int
        get() = prefs.getInt("widget_color_argb", -1)
        set(value) = prefs.edit().putInt("widget_color_argb", value).apply()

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
        if (prayerUseDefaults(prayer)) true else prayerAlertEnabled(prayer)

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

    var notifWidgetIcon: Boolean
        get() = prefs.getBoolean("notif_widget_icon", false)
        set(value) = prefs.edit().putBoolean("notif_widget_icon", value).apply()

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
