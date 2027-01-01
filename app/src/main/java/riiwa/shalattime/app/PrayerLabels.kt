package riiwa.shalattime.app

import android.content.Context
import riiwa.shalattime.app.data.Prayer
import riiwa.shalattime.app.widget.WidgetLabels
import java.util.Locale

/**
 * Single source of truth for prayer display names (0.0.9).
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
 */
object PrayerLabels {

    /** Prayer name in the app language (via the AppLocale-wrapped context). */
    fun name(context: Context, prayer: Prayer): String {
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

    /** Strip-widget label for one prayer, in the synced language. */
    fun widgetLabel(context: Context, prayer: Prayer): String =
        WidgetLabels.label(widgetLang(context), prayer)
}
