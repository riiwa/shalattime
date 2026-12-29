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
 * Main strip widget: Hijri date + location on top, then one row of prayer
 * times (Fajr, Sunrise, Duha, Dhuhr, Asr, Maghrib, Isha) with the current
 * prayer highlighted in an inverted box — matching the user's reference
 * screenshot. Follows the chosen theme color/mode and the widget settings
 * (background, toggles, text size, 12h/24h).
 *
 * Times come from the offline engine, or from the cached Aladhan response
 * when online times are enabled (widgets never do network themselves).
 * Not verifiable live in Tinydroid (no widget picker); the same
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
            views.setViewVisibility(R.id.stripDivider, if (showTop) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.tvStripHijri, if (prefs.widgetShowHijri) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.ivStripPin, if (prefs.widgetShowLocation) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.tvStripLocation, if (prefs.widgetShowLocation) View.VISIBLE else View.GONE)
            if (prefs.widgetShowHijri) {
                views.setTextViewText(R.id.tvStripHijri, hijri)
                views.setTextColor(R.id.tvStripHijri, colors.muted)
            }
            if (prefs.widgetShowLocation) {
                views.setTextViewText(R.id.tvStripLocation, loc.label)
                views.setTextColor(R.id.tvStripLocation, colors.muted)
                views.setInt(R.id.ivStripPin, "setColorFilter", colors.muted)
            }
            views.setInt(R.id.stripDivider, "setBackgroundColor", colors.divider)

            // --- Times row ---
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
            val next = times.nextIndex()
            val now = System.currentTimeMillis()
            val visible = list.map { (prayer, _) ->
                when (prayer) {
                    Prayer.SUNRISE -> prefs.widgetShowSunrise
                    Prayer.DUHA -> prefs.widgetShowDuha
                    else -> true
                }
            }
            val cells = listOf(
                Triple(R.id.colFajr, R.id.tvTimeFajr, R.id.tvLabelFajr),
                Triple(R.id.colSunrise, R.id.tvTimeSunrise, R.id.tvLabelSunrise),
                Triple(R.id.colDuha, R.id.tvTimeDuha, R.id.tvLabelDuha),
                Triple(R.id.colDhuhr, R.id.tvTimeDhuhr, R.id.tvLabelDhuhr),
                Triple(R.id.colAsr, R.id.tvTimeAsr, R.id.tvLabelAsr),
                Triple(R.id.colMaghrib, R.id.tvTimeMaghrib, R.id.tvLabelMaghrib),
                Triple(R.id.colIsha, R.id.tvTimeIsha, R.id.tvLabelIsha)
            )
            val dividers = listOf(
                R.id.divStrip1, R.id.divStrip2, R.id.divStrip3,
                R.id.divStrip4, R.id.divStrip5, R.id.divStrip6
            )
            for (i in list.indices) {
                val (col, timeId, labelId) = cells[i]
                val (prayer, time) = list[i]
                if (!visible[i]) {
                    views.setViewVisibility(col, View.GONE)
                    continue
                }
                views.setViewVisibility(col, View.VISIBLE)
                views.setTextViewText(timeId, fmt.format(java.util.Date(time)))
                views.setTextViewText(labelId, prayerLabel(context, prayer))
                views.setFloat(timeId, "setTextSize", timeSize)
                views.setFloat(labelId, "setTextSize", labelSize)
                if (i == next) {
                    // Current prayer: inverted box (accent bg, on-accent text).
                    views.setInt(col, "setBackgroundColor", colors.accent)
                    views.setTextColor(timeId, colors.accentText)
                    views.setTextColor(labelId, colors.accentText)
                } else if (time < now) {
                    // Passed prayers are muted (salah-app's rule).
                    views.setInt(col, "setBackgroundColor", 0)
                    views.setTextColor(timeId, colors.muted)
                    views.setTextColor(labelId, colors.muted)
                } else {
                    views.setInt(col, "setBackgroundColor", 0)
                    views.setTextColor(timeId, colors.text)
                    views.setTextColor(labelId, colors.muted)
                }
            }
            // Dividers only between two visible cells.
            for (i in dividers.indices) {
                val show = visible[i] && visible[i + 1]
                views.setViewVisibility(dividers[i], if (show) View.VISIBLE else View.GONE)
                if (show) views.setInt(dividers[i], "setBackgroundColor", colors.divider)
            }

            // Tap the top row = refresh in place (jadwal-shalat-widget);
            // tap the times row = open the app.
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
            WidgetRefresh.scheduleExactAlarm(context, list[next].time)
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

        private fun prayerLabel(context: Context, prayer: Prayer): String = when (prayer) {
            Prayer.FAJR -> context.getString(R.string.prayer_fajr)
            Prayer.SUNRISE -> context.getString(R.string.prayer_sunrise)
            Prayer.DUHA -> context.getString(R.string.prayer_duha)
            Prayer.DHUHR -> context.getString(R.string.prayer_dhuhr)
            Prayer.ASR -> context.getString(R.string.prayer_asr)
            Prayer.MAGHRIB -> context.getString(R.string.prayer_maghrib)
            Prayer.ISHA -> context.getString(R.string.prayer_isha)
        }
    }
}
