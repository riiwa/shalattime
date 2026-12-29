package riiwa.shalattime.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import riiwa.shalattime.app.MainActivity
import riiwa.shalattime.app.R
import riiwa.shalattime.app.ThemeHelper
import riiwa.shalattime.app.data.DayTimes
import riiwa.shalattime.app.data.Prayer
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.data.TimetableFile
import riiwa.shalattime.app.location.LocationResolver
import riiwa.shalattime.app.location.ResolvedLocation
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Next-prayer widget (kept as the second widget option beside the strip).
 * Shows the next prayer name, time and countdown; follows the theme.
 * Times come from the offline engine or the cached online response.
 */
class PrayerWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onEnabled(context: Context) {
        ensurePeriodicWork(context)
        scheduleNextPrayerAlarm(context)
    }

    override fun onDisabled(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork("prayer_widget_update")
        // Note: the exact widget alarm is left armed; it fires once and
        // reschedules only if a widget is still present (updateAll no-ops).
    }

    companion object {
        private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

        fun ensurePeriodicWork(context: Context) {
            val workRequest = PeriodicWorkRequestBuilder<WidgetUpdateWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "prayer_widget_update",
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
        }

        fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val prefs = Prefs(context)
            val loc = LocationResolver.resolveSync(context, prefs)
            val colors = ThemeHelper.widgetColors(context, prefs)
            val today = Calendar.getInstance(TimeZone.getTimeZone(loc.tzId))
            val times = loadTimes(context, prefs, loc, today)
            val list = times.list()
            val now = System.currentTimeMillis()
            val next = list[times.nextIndex(now)]

            val views = RemoteViews(context.packageName, R.layout.widget_prayer)
            views.setInt(R.id.widgetRoot, "setBackgroundColor", colors.background)
            views.setTextViewText(R.id.tvWidgetPrayer, getPrayerName(context, next.prayer))
            views.setTextColor(R.id.tvWidgetPrayer, colors.accent)
            timeFormat.timeZone = TimeZone.getTimeZone(loc.tzId)
            views.setTextViewText(R.id.tvWidgetTime, timeFormat.format(Date(next.time)))
            views.setTextColor(R.id.tvWidgetTime, colors.text)
            views.setTextViewText(R.id.tvWidgetCountdown, formatCountdown(context, next.time - now))
            views.setTextColor(R.id.tvWidgetCountdown, colors.muted)

            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetRoot, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
            WidgetRefresh.scheduleExactAlarm(context, next.time)
        }

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val ids = appWidgetManager.getAppWidgetIds(ComponentName(context, PrayerWidget::class.java))
            for (id in ids) {
                updateWidget(context, appWidgetManager, id)
            }
        }

        private fun loadTimes(context: Context, prefs: Prefs, loc: ResolvedLocation, today: Calendar): DayTimes {
            val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone(loc.tzId)
            }.format(today.time)
            if (prefs.onlineTimes && prefs.cachedOnlineDay == dayKey && prefs.cachedFajr > 0) {
                return DayTimes(
                    fajr = prefs.cachedFajr, sunrise = prefs.cachedSunrise,
                    duha = prefs.cachedSunrise + prefs.duhaOffsetMin * 60_000L,
                    dhuhr = prefs.cachedDhuhr, asr = prefs.cachedAsr,
                    maghrib = prefs.cachedMaghrib, isha = prefs.cachedIsha,
                    isFriday = today.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
                )
            }
            return DayTimes.offline(prefs, loc.lat, loc.lon, loc.tzId, today, TimetableFile.load(context))
        }

        private fun getPrayerName(context: Context, prayer: Prayer): String = when (prayer) {
            Prayer.IMSAK -> context.getString(R.string.prayer_imsak)
            Prayer.FAJR -> context.getString(R.string.prayer_fajr)
            Prayer.SUNRISE -> context.getString(R.string.prayer_sunrise)
            Prayer.DUHA -> context.getString(R.string.prayer_duha)
            Prayer.DHUHR -> context.getString(R.string.prayer_dhuhr)
            Prayer.JUMUAH -> context.getString(R.string.prayer_jumuah)
            Prayer.ASR -> context.getString(R.string.prayer_asr)
            Prayer.MAGHRIB -> context.getString(R.string.prayer_maghrib)
            Prayer.ISHA -> context.getString(R.string.prayer_isha)
        }

        private fun formatCountdown(context: Context, ms: Long): String {
            if (ms < 0) return context.getString(R.string.past)
            val hours = ms / 3600000
            val minutes = (ms % 3600000) / 60000
            return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
        }

        private fun scheduleNextPrayerAlarm(context: Context) {
            val prefs = Prefs(context)
            val loc = LocationResolver.resolveSync(context, prefs)
            val today = Calendar.getInstance(TimeZone.getTimeZone(loc.tzId))
            val times = loadTimes(context, prefs, loc, today)
            WidgetRefresh.scheduleExactAlarm(context, times.list()[times.nextIndex()].time)
        }
    }
}
