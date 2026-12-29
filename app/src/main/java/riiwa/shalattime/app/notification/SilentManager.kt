package riiwa.shalattime.app.notification

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import riiwa.shalattime.app.data.Prefs

/**
 * Auto-silent during prayer (0.0.3, original SilentUtils behavior,
 * re-implemented).
 *
 * At the prayer time the phone is silenced for the configured duration
 * and then restored to exactly what it was: ringer mode, ring/music
 * volumes and the Do-Not-Disturb filter are all saved first. When the
 * app has Do-Not-Disturb access the DND filter is used (alarms still
 * ring); otherwise the ringer is set silent and the music stream is
 * muted. Nothing is ever left silenced: the restore is scheduled as an
 * exact alarm, and [restore] is idempotent.
 */
object SilentManager {

    private const val PREF_SILENT_ACTIVE = "silent_active"

    fun isSilenced(context: Context): Boolean =
        context.getSharedPreferences("shalat", Context.MODE_PRIVATE)
            .getBoolean(PREF_SILENT_ACTIVE, false)

    fun hasDndAccess(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.isNotificationPolicyAccessGranted
    }

    fun requestDndAccess(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val intent = Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun setSilent(context: Context, minutes: Int) {
        val prefs = context.getSharedPreferences("shalat", Context.MODE_PRIVATE)
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val editor = prefs.edit()
        editor.putInt("last_ring_mode", am.ringerMode)
        editor.putInt("last_ring_volume", am.getStreamVolume(AudioManager.STREAM_RING))
        editor.putInt("last_music_volume", am.getStreamVolume(AudioManager.STREAM_MUSIC))
        editor.putBoolean(PREF_SILENT_ACTIVE, true)
        editor.apply()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.isNotificationPolicyAccessGranted) {
                editor.putInt("last_dnd_filter", nm.currentInterruptionFilter).apply()
                // Alarms still ring; everything else is silenced.
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
                scheduleRestore(context, minutes)
                return
            }
        }
        am.ringerMode = AudioManager.RINGER_MODE_SILENT
        am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
        scheduleRestore(context, minutes)
    }

    fun restore(context: Context) {
        val prefs = context.getSharedPreferences("shalat", Context.MODE_PRIVATE)
        if (!prefs.getBoolean(PREF_SILENT_ACTIVE, false)) return
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.isNotificationPolicyAccessGranted) {
                val last = prefs.getInt("last_dnd_filter", -1)
                if (last != -1) nm.setInterruptionFilter(last)
                prefs.edit().putBoolean(PREF_SILENT_ACTIVE, false).apply()
                cancelRestore(context)
                return
            }
        }
        val mode = prefs.getInt("last_ring_mode", -1)
        if (mode != -1) am.ringerMode = mode
        val ringVol = prefs.getInt("last_ring_volume", -1)
        if (ringVol != -1) am.setStreamVolume(AudioManager.STREAM_RING, ringVol, 0)
        val musicVol = prefs.getInt("last_music_volume", -1)
        if (musicVol != -1) am.setStreamVolume(AudioManager.STREAM_MUSIC, musicVol, 0)
        prefs.edit().putBoolean(PREF_SILENT_ACTIVE, false).apply()
        cancelRestore(context)
    }

    /** Exact restore alarm (the safety net that guarantees sound comes back). */
    fun scheduleRestore(context: Context, minutes: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val at = System.currentTimeMillis() + minutes * 60_000L
        try {
            am.setExact(AlarmManager.RTC_WAKEUP, at, restorePending(context))
        } catch (e: SecurityException) {
            am.set(AlarmManager.RTC_WAKEUP, at, restorePending(context))
        }
    }

    fun cancelRestore(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(restorePending(context))
    }

    private fun restorePending(context: Context): PendingIntent {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = PrayerAlarmReceiver.ACTION_SILENT_RESTORE
        }
        return PendingIntent.getBroadcast(
            context, 4000, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
