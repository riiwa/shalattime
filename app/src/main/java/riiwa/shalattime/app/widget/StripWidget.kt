package riiwa.shalattime.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import riiwa.shalattime.app.MainActivity
import riiwa.shalattime.app.R
import riiwa.shalattime.app.ThemeHelper
import riiwa.shalattime.app.data.DayTimes
import riiwa.shalattime.app.data.Prayer
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.engine.HijriDate
import riiwa.shalattime.app.location.LocationResolver
import riiwa.shalattime.app.location.ResolvedLocation
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Main strip widget, restructured in 0.0.2 to match the user's reference
 * screenshot: Hijri date (bold white) + pin + district/city on top, one
 * row of times, a divider, then one row of labels. The current prayer
 * gets the theme-colored inverted box on its time cell (verified to read
 * clearly on the dark strip in the 0.0.1 preview — the reference's white
 * box is the fallback if a theme ever hurts readability) and its label
 * turns white; passed prayers are muted. Follows the chosen theme
 * color/mode and the widget settings (background, toggles, text size,
 * 12h/24h, label language ID/EN/system).
 *
 * Times come from the offline engine, or from the cached Aladhan response
 * when online times are enabled (widgets never do network themselves).
 * Refresh: exact non-wakeup alarm at the next prayer/midnight + 1 s
 * (WidgetRefresh), 15-min WorkManager safety net, tap top row to refresh
 * now. Not verifiable live in Tinydroid (no widget picker); the same
 * RemoteViews are rendered in WidgetPreviewActivity for a real screenshot.
 */
class StripWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onEnabled(context: Context) {
        // Periodic 15-min refresh (same unique work as the other widgets).
        PrayerWidget.ensurePeriodicWork(context)
    }

    companion object {
        fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = buildRemoteViews(context)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val ids = appWidgetManager.getAppWidgetIds(ComponentName(context, StripWidget::class.java))
            for (id in ids) updateWidget(context, appWidgetManager, id)
        }

        /** Builds the exact RemoteViews the widget shows (also used by the preview). */
        fun buildRemoteViews(context: Context): RemoteViews {
            val prefs = Prefs(context)
            val colors = ThemeHelper.widgetColors(context, prefs)
            val loc = LocationResolver.resolveSync(context, prefs)
            val today = Calendar.getInstance(TimeZone.getTimeZone(loc.tzId))
            val times = loadTimes(context, prefs, loc, today)
            val hijri = loadHijri(context, prefs, today, times)

            val views = RemoteViews(context.packageName, R.layout.widget_strip)
            views.setInt(R.id.stripRoot, "setBackgroundColor", colors.background)

            // --- Top line: Hijri date + pin + location ---
            val showTop = prefs.widgetShowHijri || prefs.widgetShowLocation
            views.setViewVisibility(R.id.stripTopRow, if (showTop) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.tvStripHijri, if (prefs.widgetShowHijri) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.ivStripPin, if (prefs.widgetShowLocation) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.tvStripLocation, if (prefs.widgetShowLocation) View.VISIBLE else View.GONE)
            if (prefs.widgetShowHijri) {
                views.setTextViewText(R.id.tvStripHijri, hijri)
                views.setTextColor(R.id.tvStripHijri, colors.text)
            }
            if (prefs.widgetShowLocation) {
                // District-level label when the reverse-geocode found one
                // (Geocoder: village/suburb/town + city + country code).
                views.setTextViewText(R.id.tvStripLocation, loc.label)
                views.setTextColor(R.id.tvStripLocation, colors.muted)
                views.setInt(R.id.ivStripPin, "setColorFilter", colors.muted)
            }

            // --- Times row + divider + labels row ---
            views.setInt(R.id.stripDivider, "setBackgroundColor", colors.divider)
            val fmt = if (prefs.widgetClock24) {
                SimpleDateFormat("HH:mm", Locale.getDefault())
            } else {
                SimpleDateFormat("h:mm a", Locale.getDefault())
            }.apply { timeZone = TimeZone.getTimeZone(loc.tzId) }
            val (labelSize, timeSize) = when (prefs.textSize) {
                "small" -> 9f to 12f
                "large" -> 12f to 14f
                else -> 10f to 13f
            }
            val list = times.list()
            val now = System.currentTimeMillis()
            val state = StripState.compute(list.map { it.time }, now)
            val timeIds = listOf(
                R.id.tvTimeFajr, R.id.tvTimeSunrise, R.id.tvTimeDuha, R.id.tvTimeDhuhr,
                R.id.tvTimeAsr, R.id.tvTimeMaghrib, R.id.tvTimeIsha
            )
            val labelIds = listOf(
                R.id.tvLabelFajr, R.id.tvLabelSunrise, R.id.tvLabelDuha, R.id.tvLabelDhuhr,
                R.id.tvLabelAsr, R.id.tvLabelMaghrib, R.id.tvLabelIsha
            )
            for (i in list.indices) {
                val (prayer, time) = list[i]
                val timeId = timeIds[i]
                val labelId = labelIds[i]
                if (!StripState.isVisible(i, prefs.widgetShowSunrise, prefs.widgetShowDuha)) {
                    views.setViewVisibility(timeId, View.INVISIBLE)
                    views.setViewVisibility(labelId, View.INVISIBLE)
                    continue
                }
                views.setViewVisibility(timeId, View.VISIBLE)
                views.setViewVisibility(labelId, View.VISIBLE)
                views.setTextViewText(timeId, fmt.format(java.util.Date(time)))
                views.setTextViewText(labelId, prayerLabel(context, prefs, prayer))
                views.setFloat(timeId, "setTextSize", timeSize)
                views.setFloat(labelId, "setTextSize", labelSize)
                when (state.cells[i]) {
                    StripState.Cell.HIGHLIGHT -> {
                        // Current prayer: inverted box on the time cell.
                        views.setInt(timeId, "setBackgroundColor", colors.accent)
                        views.setTextColor(timeId, colors.accentText)
                        views.setTextColor(labelId, colors.text)
                    }
                    StripState.Cell.PASSED -> {
                        views.setInt(timeId, "setBackgroundColor", 0)
                        views.setTextColor(timeId, colors.muted)
                        views.setTextColor(labelId, colors.muted)
                    }
                    StripState.Cell.UPCOMING -> {
                        views.setInt(timeId, "setBackgroundColor", 0)
                        views.setTextColor(timeId, colors.text)
                        views.setTextColor(labelId, colors.muted)
                    }
                }
            }

            // Tap the top row = refresh in place (jadwal-shalat-widget);
            // tap any time or label = open the app (that day's times).
            val refreshIntent = Intent(context, WidgetUpdateReceiver::class.java).apply {
                action = WidgetRefresh.ACTION_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context, 0, refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.stripTopRow, refreshPending)
            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.stripTimes, pendingIntent)
            views.setOnClickPendingIntent(R.id.stripLabels, pendingIntent)
            WidgetRefresh.scheduleExactAlarm(context, list[state.nextIndex].time)
            return views
        }

        private fun loadTimes(
            context: Context, prefs: Prefs, loc: ResolvedLocation, today: Calendar
        ): DayTimes {
            val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone(loc.tzId)
            }.format(today.time)
            if (prefs.onlineTimes && prefs.cachedOnlineDay == dayKey && prefs.cachedFajr > 0) {
                return DayTimes(
                    fajr = prefs.cachedFajr, sunrise = prefs.cachedSunrise,
                    duha = prefs.cachedSunrise + prefs.duhaOffsetMin * 60_000L,
                    dhuhr = prefs.cachedDhuhr, asr = prefs.cachedAsr,
                    maghrib = prefs.cachedMaghrib, isha = prefs.cachedIsha
                )
            }
            return DayTimes.offline(prefs, loc.lat, loc.lon, loc.tzId, today)
        }

        private fun loadHijri(
            context: Context, prefs: Prefs, today: Calendar, times: DayTimes
        ): String {
            val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone(today.timeZone.id)
            }.format(today.time)
            val online = if (prefs.onlineTimes && prefs.cachedOnlineDay == dayKey &&
                prefs.cachedHijriDay > 0
            ) {
                HijriDate.Hijri(prefs.cachedHijriYear, prefs.cachedHijriMonth, prefs.cachedHijriDay)
            } else null
            val indonesian = Locale.getDefault().language.let { it == "in" || it == "id" }
            return HijriDate.displayHijri(
                System.currentTimeMillis(), today.timeZone.id, times.maghrib,
                prefs.hijriShift, online, indonesian
            )
        }

        /**
         * Prayer label in the widget's chosen language. "system" follows
         * the device locale via the string resources; "id"/"en" use the
         * reference screenshot's spellings (Subuh, Zuhur, Asar, Magrib…)
         * and the English ones (Fajr, Dhuhr, Asr, Maghrib…).
         */
        private fun prayerLabel(context: Context, prefs: Prefs, prayer: Prayer): String {
            val lang = when (prefs.widgetLabelLang) {
                "id" -> "id"
                "en" -> "en"
                else -> if (Locale.getDefault().language.let { it == "in" || it == "id" }) "id" else "en"
            }
            return if (lang == "id") {
                when (prayer) {
                    Prayer.FAJR -> "Subuh"
                    Prayer.SUNRISE -> "Terbit"
                    Prayer.DUHA -> "Duha"
                    Prayer.DHUHR -> "Zuhur"
                    Prayer.ASR -> "Asar"
                    Prayer.MAGHRIB -> "Magrib"
                    Prayer.ISHA -> "Isya"
                }
            } else {
                // Hardcoded: the point of the explicit setting is to
                // override the device locale, so resources won't do.
                when (prayer) {
                    Prayer.FAJR -> "Fajr"
                    Prayer.SUNRISE -> "Sunrise"
                    Prayer.DUHA -> "Duha"
                    Prayer.DHUHR -> "Dhuhr"
                    Prayer.ASR -> "Asr"
                    Prayer.MAGHRIB -> "Maghrib"
                    Prayer.ISHA -> "Isha"
                }
            }
        }
    }
}
