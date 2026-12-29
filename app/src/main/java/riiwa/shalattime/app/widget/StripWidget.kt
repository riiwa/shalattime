package riiwa.shalattime.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import riiwa.shalattime.app.R
import riiwa.shalattime.app.ThemeHelper
import riiwa.shalattime.app.data.DayTimes
import riiwa.shalattime.app.data.Prayer
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.data.TimetableFile
import riiwa.shalattime.app.engine.HijriDate
import riiwa.shalattime.app.location.LocationResolver
import riiwa.shalattime.app.location.ResolvedLocation
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Main strip widget, restructured in 0.0.2 to match the user's reference
 * screenshot and reworked in 0.0.3 to match it exactly: Hijri date (bold
 * white) + navigation arrow + district/city on ONE left-aligned top line,
 * one row of times, a solid divider, then one row of labels. The current prayer
 * gets the reference's inverted box (white box + black text on the dark
 * strip; black box + white text on light) and its label turns white;
 * passed prayers are muted. 0.0.4: the top-line mark is the original
 * APK's navigation arrow (not a pin); the background has solid /
 * translucent / transparent modes (default transparent); the divider
 * sits flush under the times row so the highlight box touches it.
 * Follows the widget color (custom picker or theme preset), background mode + opacity, highlight current/next,
 * date format, Terbit/Duha toggles, text size, 12h/24h, label language
 * (ID: Subuh/Terbit/Duha/Zuhur/Asar/Magrib/Isya — Jumat on Friday;
 * EN: Fajr/Sunrise/Duha/Dhuhr/Asr/Maghrib/Isha — Jumuah on Friday).
 *
 * Times come from the offline engine, or from the cached Aladhan response
 * when online times are enabled (widgets never do network themselves).
 * Refresh: exact non-wakeup alarm at the next fard transition or
 * midnight + 1 s (WidgetRefresh) — no periodic polling (0.0.7).
 * Taps (0.0.5, see [WidgetTapTargets]): the top line (Hijri date + location icon +
 * location label) opens the widget settings screen; a prayer time or
 * label opens the wake popup for that prayer (the original's
 * WidgetActivity); anywhere else on the widget opens the main screen.
 * Not verifiable live in Tinydroid (no widget picker); the same
 * RemoteViews are rendered in WidgetOptionsActivity for a real
 * screenshot.
 */
class StripWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onEnabled(context: Context) {
        // Nothing periodic to arm (0.0.7): the exact alarm is armed by
        // every buildRemoteViews call, including the first update.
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
        /**
         * @param forceBg overrides prefs.widgetBg for the color scheme
         * (the ongoing notification uses it: with a transparent
         * background the strip sits on the system's notification card,
         * so its text must match the card — light text in night mode,
         * dark text in day mode — or the upcoming times are invisible).
         */
        fun buildRemoteViews(context: Context, forceBg: String? = null): RemoteViews {
            val prefs = Prefs(context)
            val colors = ThemeHelper.stripWidgetColors(context, prefs, forceBg)
            val loc = LocationResolver.resolveSync(context, prefs)
            val today = Calendar.getInstance(TimeZone.getTimeZone(loc.tzId))
            val times = loadTimes(context, prefs, loc, today)
            val hijri = loadHijri(context, prefs, today, times)

            val views = RemoteViews(
                context.packageName,
                // Widget font (0.0.7): the layout is chosen per font —
                // the variant's TextViews carry android:fontFamily.
                // (The first implementation used setTextAppearance via
                // RemoteViews; that is NOT remotable — AOSP TextView has
                // no @RemotableViewMethod on it — and it crashed the
                // preview. See WidgetStripFont.)
                WidgetStripFont.layoutRes(prefs.widgetFont, android.os.Build.VERSION.SDK_INT)
            )
            views.setInt(R.id.stripRoot, "setBackgroundColor", colors.background)

            // --- Top line: Hijri date + navigation arrow + location, left-aligned like
            // the reference. Hidden items are INVISIBLE (not GONE) so the
            // items that stay never shift position; the whole row is GONE
            // only when both are off.
            val showTop = prefs.widgetShowHijri || prefs.widgetShowLocation
            views.setViewVisibility(R.id.stripTopRow, if (showTop) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.tvStripHijri, if (prefs.widgetShowHijri) View.VISIBLE else View.INVISIBLE)
            views.setViewVisibility(R.id.ivStripLocationIcon, if (prefs.widgetShowLocation) View.VISIBLE else View.INVISIBLE)
            views.setViewVisibility(R.id.tvStripLocation, if (prefs.widgetShowLocation) View.VISIBLE else View.INVISIBLE)
            if (prefs.widgetShowHijri) {
                views.setTextViewText(R.id.tvStripHijri, hijri)
                views.setTextColor(R.id.tvStripHijri, colors.text)
            }
            if (prefs.widgetShowLocation) {
                // District-level label when the reverse-geocode found one
                // (Geocoder: village/suburb/town + city + country code).
                views.setTextViewText(R.id.tvStripLocation, loc.label)
                views.setTextColor(R.id.tvStripLocation, colors.muted)
                views.setInt(R.id.ivStripLocationIcon, "setColorFilter", colors.muted)
            }

            // --- Times row + divider + labels row ---
            views.setInt(R.id.stripDivider, "setBackgroundColor", colors.divider)
            // 12h uses "h:mm" with no AM/PM marker (the original's widget
            // format) so the text never clips the fixed-width columns.
            val fmt = if (prefs.widgetClock24) {
                SimpleDateFormat("HH:mm", Locale.getDefault())
            } else {
                SimpleDateFormat("h:mm", Locale.getDefault())
            }.apply { timeZone = TimeZone.getTimeZone(loc.tzId) }
            val (labelSize, timeSize) = when (prefs.textSize) {
                "small" -> 9f to 12f
                "large" -> 12f to 16f
                else -> 11f to 14f
            }
            val list = times.stripList()
            val now = System.currentTimeMillis()
            val state = StripState.compute(list.map { it.time }, now, prefs.widgetHighlightNext)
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
                // "Widget to display" (0.0.7): a hidden column is GONE,
                // not INVISIBLE, so the remaining columns re-lay out and
                // fill the strip — no dead gaps, no clipping. The
                // highlight/next indices still come from the full list,
                // so a hidden next prayer just has no box to land on.
                if (prayer !in prefs.widgetShownPrayers) {
                    views.setViewVisibility(timeId, View.GONE)
                    views.setViewVisibility(labelId, View.GONE)
                    continue
                }
                views.setViewVisibility(timeId, View.VISIBLE)
                views.setViewVisibility(labelId, View.VISIBLE)
                // Widget font weight (0.0.7): bold comes from a StyleSpan
                // in the text (ParcelableSpan — survives the parcel to
                // the host); the layout carries no textStyle on these
                // rows. setCharSequence("setText") is the same call
                // setTextViewText makes.
                views.setCharSequence(timeId, "setText",
                    WidgetStripFont.styled(fmt.format(java.util.Date(time)), prefs.widgetFontWeight, true))
                views.setCharSequence(labelId, "setText",
                    WidgetStripFont.styled(prayerLabel(context, prefs, prayer), prefs.widgetFontWeight, false))
                views.setFloat(timeId, "setTextSize", timeSize)
                views.setFloat(labelId, "setTextSize", labelSize)
                when (state.cells[i]) {
                    StripState.Cell.HIGHLIGHT -> {
                        // Current prayer: the reference's inverted box.
                        views.setInt(timeId, "setBackgroundColor", colors.highlightBox)
                        views.setTextColor(timeId, colors.highlightText)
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

            // Tap targets (0.0.5, WidgetTapTargets — the constants ARE the
            // wiring, built via Class.forName, so unit tests can assert the
            // exact activity each region opens):
            // - top line -> widget settings (WidgetPreviewActivity). The
            //   row is match_parent wide and the same PendingIntent is
            //   also set on each of its three children, so the full
            //   top-line region is covered even if a child is clickable.
            //   Refresh is automatic now (exact alarm + WorkManager), so
            //   the top line no longer refreshes in place.
            // - anywhere else on the widget -> main screen (root tap;
            //   prayer cells below take precedence over it).
            // - a time or label -> the wake popup for that prayer (the
            //   original's WidgetActivity: name, time/countdown, Azan,
            //   Silent, Mosque, Qibla, Share).
            val settingsPending = PendingIntent.getActivity(
                context, WidgetTapTargets.TOP_LINE_REQUEST_CODE,
                WidgetTapTargets.topLineIntent(context),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.stripTopRow, settingsPending)
            views.setOnClickPendingIntent(R.id.tvStripHijri, settingsPending)
            views.setOnClickPendingIntent(R.id.ivStripLocationIcon, settingsPending)
            views.setOnClickPendingIntent(R.id.tvStripLocation, settingsPending)
            val mainPending = PendingIntent.getActivity(
                context, WidgetTapTargets.MAIN_REQUEST_CODE,
                WidgetTapTargets.mainIntent(context),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.stripRoot, mainPending)
            for (i in list.indices) {
                val wakePending = PendingIntent.getActivity(
                    context, 100 + i,
                    WidgetTapTargets.prayerIntent(context, list[i].prayer.name),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val timeId = listOf(
                    R.id.tvTimeFajr, R.id.tvTimeSunrise, R.id.tvTimeDuha, R.id.tvTimeDhuhr,
                    R.id.tvTimeAsr, R.id.tvTimeMaghrib, R.id.tvTimeIsha
                )[i]
                val labelId = listOf(
                    R.id.tvLabelFajr, R.id.tvLabelSunrise, R.id.tvLabelDuha, R.id.tvLabelDhuhr,
                    R.id.tvLabelAsr, R.id.tvLabelMaghrib, R.id.tvLabelIsha
                )[i]
                views.setOnClickPendingIntent(timeId, wakePending)
                views.setOnClickPendingIntent(labelId, wakePending)
            }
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
                    maghrib = prefs.cachedMaghrib, isha = prefs.cachedIsha,
                    isFriday = today.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
                )
            }
            return DayTimes.offline(prefs, loc.lat, loc.lon, loc.tzId, today, TimetableFile.load(context))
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
            val now = System.currentTimeMillis()
            val h = if (online != null) {
                var base = online
                if (now >= times.maghrib) base = HijriDate.nextDay(base)
                HijriDate.shiftDays(base, prefs.hijriShift)
            } else {
                HijriDate.forMoment(now, today.timeZone.id, times.maghrib, prefs.hijriShift, prefs.hijriRolloverMaghrib)
            }
            return WidgetDateFormat.format(h, today, prefs.widgetDateFormat, indonesian)
        }

        /**
         * Prayer label in the widget's chosen language (0.0.7: the set
         * lives in [WidgetLabels] — ID, EN, AR, MS, TR — and "system"
         * follows the device locale). The same builder feeds the home
         * widget and the notification strip, so both show the same set.
         */
        private fun prayerLabel(context: Context, prefs: Prefs, prayer: Prayer): String {
            val lang = WidgetLabels.resolveLang(
                prefs.widgetLabelLang, java.util.Locale.getDefault().language
            )
            return WidgetLabels.label(lang, prayer)
        }
    }
}
