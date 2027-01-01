package riiwa.shalattime.app

import android.content.Context
import riiwa.shalattime.app.data.Prayer
import riiwa.shalattime.app.widget.WidgetLabels
import java.util.Locale

/**
 * Single source of truth for prayer display names (0.0.9; spelling
 * + custom names in 0.0.10).
 *
 * Before 0.0.9 the same 8-branch `when` over `R.string.prayer_*`
 * was duplicated in 8 places (MainActivity, SettingsActivity,
 * CalendarActivity, PrayerSettingsActivity, WakeActivity,
 * PrayerAlarmReceiver, PrayerWidget, WidgetPreviewActivity) — and
 * the widget/receiver copies read the RAW context, so on a device
 * whose locale differs from the app language they showed the device
 * language while the app showed the app language.
 *
 * [name] resolves through the [AppLocale]-wrapped context, so app,
 * notification and widget text all follow the user's app language.
 * The strip widget instead uses [WidgetLabels] (15-language table,
 * usable from RemoteViews); its resolution is app-language-first —
 * see [WidgetLabels.resolveLang].
 *
 * Resolution order in 0.0.10 (same for app and widget):
 * 1. A custom name for this prayer in the effective language wins
 *    (per-language storage, so an Indonesian custom name never
 *    leaks into Arabic).
 * 2. Indonesian: the spelling preset — EBI (Baku/KBBI: Zuhur, Asar,
 *    Magrib, the default) or Kemenag (Dhuhur, Ashar, Maghrib).
 * 3. Other languages: the string resource for the app, the
 *    [WidgetLabels] table for the strip.
 * The values-in resources stay Kemenag as the string-resource
 * fallback; EBI is applied as an override in code (step 2), so the
 * Kemenag mode is the resources as-is.
 */
object PrayerLabels {

    /** Effective language code driving prayer names (app language wins, then device locale). */
    fun effectiveLang(context: Context): String {
        val prefs = riiwa.shalattime.app.data.Prefs(context)
        return AppLocale.effectiveCode(prefs.appLanguage, Locale.getDefault().language)
    }

    /** Prayer name in the app language (via the AppLocale-wrapped context). */
    fun name(context: Context, prayer: Prayer): String {
        val prefs = riiwa.shalattime.app.data.Prefs(context)
        val lang = AppLocale.effectiveCode(prefs.appLanguage, Locale.getDefault().language)
        // 1. Custom name for this prayer in this language wins.
        prefs.customPrayerName(lang, prayer)?.let { return it }
        // 2. Indonesian: the shared spelling table (EBI default).
        if (lang == "id") return WidgetLabels.label("id", prayer, prefs.idSpelling)
        // 3. Other languages: the string resource.
        val ctx = AppLocale.wrapContext(context)
        return when (prayer) {
            Prayer.IMSAK -> ctx.getString(R.string.prayer_imsak)
            Prayer.FAJR -> ctx.getString(R.string.prayer_fajr)
            Prayer.SUNRISE -> ctx.getString(R.string.prayer_sunrise)
            Prayer.DUHA -> ctx.getString(R.string.prayer_duha)
            Prayer.DHUHR -> ctx.getString(R.string.prayer_dhuhr)
            Prayer.JUMUAH -> ctx.getString(R.string.prayer_jumuah)
            Prayer.ASR -> ctx.getString(R.string.prayer_asr)
            Prayer.MAGHRIB -> ctx.getString(R.string.prayer_maghrib)
            Prayer.ISHA -> ctx.getString(R.string.prayer_isha)
        }
    }

    /** Language code driving widget/strip labels: app language wins when set. */
    fun widgetLang(context: Context): String {
        val prefs = riiwa.shalattime.app.data.Prefs(context)
        return WidgetLabels.resolveLang(
            prefs.widgetLabelLang, prefs.appLanguage, Locale.getDefault().language
        )
    }

    /** Strip-widget label for one prayer, in the synced language — same
     * spelling + custom-name decision as [name], so the strip, the
     * notification strip, the app and the widget preview all agree. */
    fun widgetLabel(context: Context, prayer: Prayer): String {
        val prefs = riiwa.shalattime.app.data.Prefs(context)
        val lang = widgetLang(context)
        return WidgetLabels.label(
            lang, prayer, prefs.idSpelling, prefs.customPrayerName(lang, prayer)
        )
    }
}
