package riiwa.shalattime.app.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import riiwa.shalattime.app.R
import riiwa.shalattime.app.data.Prayer
import riiwa.shalattime.app.data.Prefs

/**
 * Prayer-time alarm: posts a notification when a prayer time arrives,
 * then reschedules all alarms for tomorrow.
 *
 * Sound is per prayer (Settings → Alarm sound): "default" (system
 * notification sound), "adhan" (bundled CC0 recording — "Beautiful adhan"
 * by Adam-synagda, Wikimedia Commons, CC0 1.0), or "silent" (vibration
 * only). Each choice has its own notification channel, because a
 * channel's sound is immutable once created.
 *
 * 0.0.3: the notification carries a full-screen intent to WakeActivity
 * (the original's alarm screen: Azan / Silent / Mosque / Qibla / Share),
 * the azan only plays when the prayer's auto-azan is on, and the receiver
 * also handles the auto-silent start/restore broadcasts.
 */
class PrayerAlarmReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_SILENT_START = "riiwa.shalattime.app.SILENT_START"
        const val ACTION_SILENT_RESTORE = "riiwa.shalattime.app.SILENT_RESTORE"
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_SILENT_START -> {
                val prayer = prayerFrom(intent) ?: return
                SilentManager.setSilent(
                    context, Prefs(context).effectiveSilentDuration(prayer)
                )
                return
            }
            ACTION_SILENT_RESTORE -> {
                SilentManager.restore(context)
                return
            }
        }
        val prayer = prayerFrom(intent) ?: return

        showNotification(context, prayer)

        // Reschedule alarms for tomorrow
        PrayerAlarmManager.scheduleAllAlarms(context)
    }

    private fun prayerFrom(intent: Intent): Prayer? {
        val prayerName = intent.getStringExtra("prayer") ?: return null
        return try {
            Prayer.valueOf(prayerName)
        } catch (e: Exception) {
            null
        }
    }

    private fun showNotification(context: Context, prayer: Prayer) {
        val prefs = Prefs(context)
        // Azan off for this prayer → no sound at all.
        val sound = if (!prefs.effectiveAutoAzan(prayer)) "silent" else prefs.alarmSound(prayer)
        val channelId = when (sound) {
            "adhan" -> "prayer_adhan"
            "silent" -> "prayer_silent"
            else -> "prayer_default"
        }
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelName = when (sound) {
                "adhan" -> "Prayer Times (Adhan)"
                "silent" -> "Prayer Times (Silent)"
                else -> "Prayer Times"
            }
            val channel = NotificationChannel(
                channelId, channelName, NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for prayer times"
                when (sound) {
                    "adhan" -> {
                        val adhanUri = Uri.parse(
                            "android.resource://${context.packageName}/${R.raw.adhan}"
                        )
                        setSound(
                            adhanUri,
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                                .build()
                        )
                    }
                    "silent" -> setSound(null, null)
                    else -> {
                        // System default notification sound.
                    }
                }
            }
            notificationManager.createNotificationChannel(channel)
        }

        val prayerTitle = getPrayerName(context, prayer)
        // Full-screen wake popup (the original's WidgetActivity): the
        // notification also opens it on tap.
        val wakeIntent = Intent(context, riiwa.shalattime.app.WakeActivity::class.java).apply {
            putExtra("prayer", prayer.name)
        }
        val wakePending = PendingIntent.getActivity(
            context,
            5000 + prayer.ordinal,
            wakeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(prayerTitle)
            .setContentText(context.getString(R.string.prayer_time_now))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(wakePending)
            .setFullScreenIntent(wakePending, true)
            .build()

        notificationManager.notify(prayer.ordinal, notification)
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
}
