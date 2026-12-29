package riiwa.shalattime.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import riiwa.shalattime.app.R
import riiwa.shalattime.app.ThemeHelper
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.location.LocationResolver
import riiwa.shalattime.app.qibla.Qibla

/**
 * Qibla widget (static bearing + distance + arrow; AppWidget cannot
 * access live sensors). Follows the theme color/mode.
 */
class QiblaWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val prefs = Prefs(context)
            val loc = LocationResolver.resolveSync(context, prefs)
            val colors = ThemeHelper.widgetColors(context, prefs)

            val bearing = Qibla.bearing(loc.lat, loc.lon).toInt()
            val distance = Qibla.distance(loc.lat, loc.lon).toInt()

            val views = RemoteViews(context.packageName, R.layout.widget_qibla)
            views.setInt(R.id.widgetQiblaRoot, "setBackgroundColor", colors.background)
            views.setTextViewText(R.id.tvQiblaBearing, context.getString(R.string.degrees, bearing))
            views.setTextColor(R.id.tvQiblaBearing, colors.accent)
            views.setTextViewText(R.id.tvQiblaDistance, context.getString(R.string.distance_to_kaaba, distance))
            views.setTextColor(R.id.tvQiblaDistance, colors.muted)
            views.setInt(R.id.ivQiblaArrow, "setColorFilter", colors.accent)

            // Static rotation - widgets cannot access live sensor data
            views.setFloat(R.id.ivQiblaArrow, "setRotation", bearing.toFloat())

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val ids = appWidgetManager.getAppWidgetIds(ComponentName(context, QiblaWidget::class.java))
            for (id in ids) {
                updateWidget(context, appWidgetManager, id)
            }
        }
    }
}
