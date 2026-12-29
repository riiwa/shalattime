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
import riiwa.shalattime.app.MainActivity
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
 */
class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra("prayer") ?: return
        val prayer = try {
            Prayer.valueOf(prayerName)
        } catch (e: Exception) {
            return
        }

        showNotification(context, prayer)

        // Reschedule alarms for tomorrow
        PrayerAlarmManager.scheduleAllAlarms(context)
    }

    private fun showNotification(context: Context, prayer: Prayer) {
        val prefs = Prefs(context)
        val sound = prefs.alarmSound(prayer)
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
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(prayerTitle)
            .setContentText(context.getString(R.string.prayer_time_now))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(prayer.ordinal, notification)
    }

    private fun getPrayerName(context: Context, prayer: Prayer): String = when (prayer) {
        Prayer.FAJR -> context.getString(R.string.prayer_fajr)
        Prayer.SUNRISE -> context.getString(R.string.prayer_sunrise)
        Prayer.DUHA -> context.getString(R.string.prayer_duha)
        Prayer.DHUHR -> context.getString(R.string.prayer_dhuhr)
        Prayer.ASR -> context.getString(R.string.prayer_asr)
        Prayer.MAGHRIB -> context.getString(R.string.prayer_maghrib)
        Prayer.ISHA -> context.getString(R.string.prayer_isha)
    }
}
