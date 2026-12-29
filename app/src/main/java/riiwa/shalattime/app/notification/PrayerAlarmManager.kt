package riiwa.shalattime.app.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import riiwa.shalattime.app.data.DayTimes
import riiwa.shalattime.app.data.Prayer
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.location.LocationResolver
import java.util.*

object PrayerAlarmManager {
    
    fun scheduleAllAlarms(context: Context) {
        val prefs = Prefs(context)
        val loc = LocationResolver.resolveSync(context, prefs)
        val calc = DayTimes.createCalculator(prefs)
        val cal = Calendar.getInstance(TimeZone.getTimeZone(loc.tzId))

        try {
            val times = calc.calculate(loc.lat, loc.lon, cal)
            val prayers = listOf(
                Prayer.FAJR to times.fajr,
                Prayer.DHUHR to times.dhuhr,
                Prayer.ASR to times.asr,
                Prayer.MAGHRIB to times.maghrib,
                Prayer.ISHA to times.isha
            )
            
            val now = System.currentTimeMillis()
            prayers.forEachIndexed { index, (prayer, time) ->
                if (time > now) {
                    scheduleAlarm(context, prayer, time, index)
                }
            }
        } catch (e: Exception) {
            // Silently fail
        }
    }
    
    fun cancelAllAlarms(context: Context) {
        Prayer.values().filter { it != Prayer.SUNRISE && it != Prayer.DUHA }.forEachIndexed { index, prayer ->
            cancelAlarm(context, index)
        }
    }
    
    private fun scheduleAlarm(context: Context, prayer: Prayer, time: Long, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra("prayer", prayer.name)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            2000 + requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                time,
                pendingIntent
            )
        } catch (e: SecurityException) {
            // Fallback to inexact alarm if SCHEDULE_EXACT_ALARM denied
            alarmManager.set(AlarmManager.RTC_WAKEUP, time, pendingIntent)
        }
    }
    
    private fun cancelAlarm(context: Context, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, PrayerAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            2000 + requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
