package riiwa.shalattime.app.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import riiwa.shalattime.app.data.DayTimes
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.data.Prayer
import riiwa.shalattime.app.location.LocationResolver
import java.util.*

object PrayerAlarmManager {

    private val ALARM_PRAYERS = listOf(
        Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA
    )

    fun scheduleAllAlarms(context: Context) {
        val prefs = Prefs(context)
        val loc = LocationResolver.resolveSync(context, prefs)
        val calc = DayTimes.createCalculator(prefs)
        val cal = Calendar.getInstance(TimeZone.getTimeZone(loc.tzId))

        try {
            val times = calc.calculate(loc.lat, loc.lon, cal)
            // On Friday the Dhuhr slot IS Jumuah: the alert check uses
            // the Friday prayer, so the default set's Jumat row (off by
            // default) can silence the Friday alert while Zuhur alerts
            // on other days. The alarm fires at the same Dhuhr time.
            // 0.0.9: effectiveIsFriday = isFriday && prefs.showJumuah.
            val isFriday = cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
            val showJumuah = prefs.showJumuah
            val dhuhrPrayer = if (isFriday && showJumuah) Prayer.JUMUAH else Prayer.DHUHR
            val prayers = listOf(
                Prayer.FAJR to times.fajr,
                dhuhrPrayer to times.dhuhr,
                Prayer.ASR to times.asr,
                Prayer.MAGHRIB to times.maghrib,
                Prayer.ISHA to times.isha
            )

            val now = System.currentTimeMillis()
            prayers.forEachIndexed { index, (prayer, time) ->
                // Alert (minutes before the prayer, or at the time).
                if (prefs.effectiveAlertEnabled(prayer)) {
                    val at = time - prefs.effectiveAlertMinutes(prayer) * 60_000L
                    if (at > now) scheduleAlarm(context, prayer, at, index)
                }
                // Auto-silent at the prayer time (restore is scheduled
                // by SilentManager when silencing starts).
                if (prefs.effectiveAutoSilent(prayer) && time > now) {
                    scheduleSilentStart(context, prayer, time, index)
                }
            }
        } catch (e: Exception) {
            // Silently fail
        }
    }

    fun cancelAllAlarms(context: Context) {
        ALARM_PRAYERS.forEachIndexed { index, _ -> cancelAlarm(context, index) }
        ALARM_PRAYERS.forEachIndexed { index, prayer ->
            cancelSilentStart(context, prayer, index)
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

    private fun scheduleSilentStart(context: Context, prayer: Prayer, time: Long, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = PrayerAlarmReceiver.ACTION_SILENT_START
            putExtra("prayer", prayer.name)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            3000 + requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pendingIntent)
        } catch (e: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, time, pendingIntent)
        }
    }

    private fun cancelSilentStart(context: Context, prayer: Prayer, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = PrayerAlarmReceiver.ACTION_SILENT_START
            putExtra("prayer", prayer.name)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            3000 + requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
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
