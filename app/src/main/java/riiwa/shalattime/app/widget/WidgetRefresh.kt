package riiwa.shalattime.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

/**
 * Shared widget refresh: updates every widget type and keeps one exact
 * alarm armed at the next transition.
 *
 * Follows al-azan-compose: an exact NON-wakeup alarm (RTC, not
 * RTC_WAKEUP) at the earliest of {next prayer, next midnight} + 1 s,
 * with a non-future guard — the widget must not wake the device just to
 * repaint. WorkManager's 15-min periodic update is the safety net.
 * (Prayer notification alarms are separate and DO use wakeup exact
 * alarms — those must fire while the device sleeps.)
 */
object WidgetRefresh {

    const val ACTION_REFRESH = "riiwa.shalattime.app.REFRESH_WIDGETS"

    fun updateAll(context: Context) {
        PrayerWidget.updateAllWidgets(context)
        QiblaWidget.updateAllWidgets(context)
        StripWidget.updateAllWidgets(context)
        riiwa.shalattime.app.notification.OngoingNotification.update(context)
    }

    fun scheduleExactAlarm(context: Context, nextPrayerTime: Long) {
        val now = System.currentTimeMillis()
        val midnight = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        // Earliest transition + 1 s buffer, never in the past.
        val at = minOf(nextPrayerTime, midnight) + 1000L
        if (at <= now) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, WidgetUpdateReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, 1001, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            alarmManager.setExact(AlarmManager.RTC, at, pendingIntent)
        } catch (e: SecurityException) {
            // SCHEDULE_EXACT_ALARM denied: inexact alarm still refreshes
            // the widget within the WorkManager 15-min safety net.
            alarmManager.set(AlarmManager.RTC, at, pendingIntent)
        }
    }
}
