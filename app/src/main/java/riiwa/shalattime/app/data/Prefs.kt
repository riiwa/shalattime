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

    /** Auto location (GPS) on by default; off = manual city. */
    var autoLocation: Boolean
        get() = prefs.getBoolean("auto_location", true)
        set(value) = prefs.edit().putBoolean("auto_location", value).apply()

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

    // --- Strip widget ---
    /** dark | light | transparent */
    var widgetBg: String
        get() = prefs.getString("widget_bg", "dark") ?: "dark"
        set(value) = prefs.edit().putString("widget_bg", value).apply()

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
