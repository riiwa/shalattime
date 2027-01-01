package riiwa.shalattime.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import riiwa.shalattime.app.AppLocale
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
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Main strip widget (0.0.8): nested per-element RemoteViews shell.
 *
 * Why nested RemoteViews (0.0.8):
 * - SDK 34 verification (`javap` on android.jar) confirmed that neither
 *   `RemoteViews.setTextViewTypeface` nor `RemoteViews.setTextViewTextAppearance`
 *   exists, and `TextView.setTextAppearance(int)` is not @RemotableViewMethod.
 * - Building each element (header Hijri, header location, time cells,
 *   label cells) as its own child RemoteViews added via `removeAllViews` +
 *   `addView` gives independent per-element font families (5×3 without a
 *   125-layout explosion), binds real `<font-family>` XML normal+bold TTFs
 *   on API 26+, forces fresh child inflation even when an OEM host calls
 *   `reapply()` on the outer shell, and lets CJK text automatically pick
 *   the bundled Noto Sans CJK SC subset layout when needed.
 * - Header weight is now controlled by StyleSpan just like times and labels
 *   (default: times bold, labels regular, header regular).
 * - RTL languages (Arabic, Urdu, Persian) use `widget_strip_shell_rtl.xml`.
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

        /**
         * Builds the exact RemoteViews the strip widget and ongoing
         * notification show (also used by WidgetPreviewActivity).
         *
         * @param forceBg overrides prefs.widgetBg for the color scheme
         * (the ongoing notification uses it to match the notification card).
         * @param inverseText swaps text/muted colors (used by ongoing
         * notification's "Inverse text color" toggle).
         * @param forceHideTopRow hides the header row regardless of widget prefs
         * (used by ongoing notification when "Show date and location" is off).
         * @param forceShowTopRow forces the header row visible when true.
         */
        fun buildRemoteViews(
            context: Context,
            forceBg: String? = null,
            inverseText: Boolean = false,
            forceHideTopRow: Boolean = false,
            forceShowTopRow: Boolean = false
        ): RemoteViews {
            val locCtx = AppLocale.wrapContext(context)
            val prefs = Prefs(context)
            val colors = ThemeHelper.stripWidgetColors(locCtx, prefs, forceBg)
            val loc = LocationResolver.resolveSync(locCtx, prefs)
            val today = Calendar.getInstance(TimeZone.getTimeZone(loc.tzId))
            val times = loadTimes(locCtx, prefs, loc, today)
            val systemLang = Locale.getDefault().language
            val labelLang = WidgetLabels.resolveLang(prefs.widgetLabelLang, prefs.appLanguage, systemLang)
            val hijri = loadHijri(locCtx, prefs, today, times, labelLang)
            val rtl = AppLocale.isRtl(labelLang, systemLang)
            val sdk = Build.VERSION.SDK_INT

            val headerFont = WidgetStripFont.resolveFont(prefs.widgetFontHeader, prefs.widgetFont)
            val headerWeight = WidgetStripFont.resolveWeight(prefs.widgetWeightHeader, prefs.widgetFontWeight)
            val timesFont = WidgetStripFont.resolveFont(prefs.widgetFontTimes, prefs.widgetFont)
            val timesWeight = WidgetStripFont.resolveWeight(prefs.widgetWeightTimes, prefs.widgetFontWeight)
            val labelsFont = WidgetStripFont.resolveFont(prefs.widgetFontLabels, prefs.widgetFont)
            val labelsWeight = WidgetStripFont.resolveWeight(prefs.widgetWeightLabels, prefs.widgetFontWeight)

            val views = RemoteViews(
                context.packageName,
                WidgetStripFont.shellLayoutRes(rtl)
            )
            views.setInt(R.id.stripRoot, "setBackgroundColor", colors.background)

            val settingsPending = PendingIntent.getActivity(
                context, WidgetTapTargets.TOP_LINE_REQUEST_CODE,
                WidgetTapTargets.topLineIntent(context),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val mainPending = PendingIntent.getActivity(
                context, WidgetTapTargets.MAIN_REQUEST_CODE,
                WidgetTapTargets.mainIntent(context),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.stripRoot, mainPending)
            views.setOnClickPendingIntent(R.id.stripTopRow, settingsPending)

            // --- Top line: Hijri date + navigation arrow + location ---
            val showHijri = if (forceShowTopRow) true else (!forceHideTopRow && prefs.widgetShowHijri)
            val showLoc = if (forceShowTopRow) true else (!forceHideTopRow && prefs.widgetShowLocation)
            val showTop = showHijri || showLoc
            views.removeAllViews(R.id.stripTopRow)
            views.setViewVisibility(R.id.stripTopRow, if (showTop) View.VISIBLE else View.GONE)
            if (showTop) {
                val hijriColor = if (inverseText) colors.muted else colors.text
                val locColor = if (inverseText) colors.text else colors.muted
                if (showHijri) {
                    val hijriRv = RemoteViews(
                        context.packageName,
                        WidgetStripFont.headerHijriLayout(headerFont, sdk, hijri)
                    )
                    hijriRv.setCharSequence(
                        R.id.tvStripHijri, "setText",
                        WidgetStripFont.styled(hijri, headerWeight, WidgetStripFont.Element.HEADER)
                    )
                    hijriRv.setTextColor(R.id.tvStripHijri, hijriColor)
                    hijriRv.setOnClickPendingIntent(R.id.tvStripHijri, settingsPending)
                    views.addView(R.id.stripTopRow, hijriRv)
                }
                if (showLoc) {
                    val iconRv = RemoteViews(context.packageName, R.layout.strip_header_icon)
                    iconRv.setInt(R.id.ivStripLocationIcon, "setColorFilter", locColor)
                    iconRv.setOnClickPendingIntent(R.id.ivStripLocationIcon, settingsPending)
                    views.addView(R.id.stripTopRow, iconRv)

                    val locRv = RemoteViews(
                        context.packageName,
                        WidgetStripFont.headerLocationLayout(headerFont, sdk, loc.label)
                    )
                    locRv.setCharSequence(
                        R.id.tvStripLocation, "setText",
                        WidgetStripFont.styled(loc.label, headerWeight, WidgetStripFont.Element.HEADER)
                    )
                    locRv.setTextColor(R.id.tvStripLocation, locColor)
                    locRv.setOnClickPendingIntent(R.id.tvStripLocation, settingsPending)
                    views.addView(R.id.stripTopRow, locRv)
                }
            }

            // --- Times row + divider + labels row ---
            views.setInt(R.id.stripDivider, "setBackgroundColor", colors.divider)
            val fmt = if (prefs.widgetClock24) {
                SimpleDateFormat("HH:mm", Locale.US)
            } else {
                SimpleDateFormat("h:mm", Locale.US)
            }.apply { timeZone = TimeZone.getTimeZone(loc.tzId) }
            val (labelSize, timeSize) = when (prefs.textSize) {
                "small" -> 9f to 12f
                "large" -> 12f to 16f
                else -> 11f to 14f
            }

            val list = times.stripList()
            val now = System.currentTimeMillis()
            val state = StripState.compute(list.map { it.time }, now, prefs.widgetHighlightNext)

            views.removeAllViews(R.id.stripTimes)
            views.removeAllViews(R.id.stripLabels)

            for (i in list.indices) {
                val (prayer, time) = list[i]
                if (prayer !in prefs.widgetShownPrayers) continue

                val wakePending = PendingIntent.getActivity(
                    context, 100 + i,
                    WidgetTapTargets.prayerIntent(context, prayer.name),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val timeText = fmt.format(Date(time))
                // 0.0.10: same spelling + custom-name decision as the
                // app (PrayerLabels) — no hardcoded ID spelling here.
                val labelText = WidgetLabels.label(
                    labelLang, prayer, prefs.idSpelling,
                    prefs.customPrayerName(labelLang, prayer)
                )

                val timeRv = RemoteViews(
                    context.packageName,
                    WidgetStripFont.timeCellLayout(timesFont, sdk)
                )
                timeRv.setCharSequence(
                    R.id.tvStripCellTime, "setText",
                    WidgetStripFont.styled(timeText, timesWeight, WidgetStripFont.Element.TIMES)
                )
                timeRv.setTextViewTextSize(R.id.tvStripCellTime, TypedValue.COMPLEX_UNIT_SP, timeSize)
                timeRv.setOnClickPendingIntent(R.id.tvStripCellTime, wakePending)

                val labelRv = RemoteViews(
                    context.packageName,
                    WidgetStripFont.labelCellLayout(labelsFont, sdk, labelText)
                )
                labelRv.setCharSequence(
                    R.id.tvStripCellLabel, "setText",
                    WidgetStripFont.styled(labelText, labelsWeight, WidgetStripFont.Element.LABELS)
                )
                labelRv.setTextViewTextSize(R.id.tvStripCellLabel, TypedValue.COMPLEX_UNIT_SP, labelSize)
                labelRv.setOnClickPendingIntent(R.id.tvStripCellLabel, wakePending)

                when (state.cells[i]) {
                    StripState.Cell.HIGHLIGHT -> {
                        timeRv.setInt(R.id.tvStripCellTime, "setBackgroundColor", colors.highlightBox)
                        timeRv.setTextColor(R.id.tvStripCellTime, colors.highlightText)
                        labelRv.setTextColor(
                            R.id.tvStripCellLabel,
                            if (inverseText) colors.muted else colors.text
                        )
                    }
                    StripState.Cell.PASSED -> {
                        timeRv.setInt(R.id.tvStripCellTime, "setBackgroundColor", 0)
                        timeRv.setTextColor(
                            R.id.tvStripCellTime,
                            if (inverseText) colors.text else colors.muted
                        )
                        labelRv.setTextColor(
                            R.id.tvStripCellLabel,
                            if (inverseText) colors.text else colors.muted
                        )
                    }
                    StripState.Cell.UPCOMING -> {
                        timeRv.setInt(R.id.tvStripCellTime, "setBackgroundColor", 0)
                        timeRv.setTextColor(
                            R.id.tvStripCellTime,
                            if (inverseText) colors.muted else colors.text
                        )
                        labelRv.setTextColor(
                            R.id.tvStripCellLabel,
                            if (inverseText) colors.text else colors.muted
                        )
                    }
                }
                views.addView(R.id.stripTimes, timeRv)
                views.addView(R.id.stripLabels, labelRv)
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
                    isFriday = today.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY,
                    showJumuah = prefs.showJumuah
                )
            }
            return DayTimes.offline(prefs, loc.lat, loc.lon, loc.tzId, today, TimetableFile.load(context))
        }

        private fun loadHijri(
            context: Context, prefs: Prefs, today: Calendar, times: DayTimes, labelLang: String
        ): String {
            val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone(today.timeZone.id)
            }.format(today.time)
            val online = if (prefs.onlineTimes && prefs.cachedOnlineDay == dayKey &&
                prefs.cachedHijriDay > 0
            ) {
                HijriDate.Hijri(prefs.cachedHijriYear, prefs.cachedHijriMonth, prefs.cachedHijriDay)
            } else null
            val indonesian = labelLang == "id"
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
    }
}
