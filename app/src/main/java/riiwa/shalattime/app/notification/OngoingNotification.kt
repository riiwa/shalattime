package riiwa.shalattime.app.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.view.View
import androidx.core.app.NotificationCompat
import riiwa.shalattime.app.MainActivity
import riiwa.shalattime.app.R
import riiwa.shalattime.app.ThemeHelper
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.widget.StripWidget

/**
 * Ongoing "notification widget" (0.0.3, original NotifyBuilder MODE_NOTIFY).
 *
 * A persistent low-priority notification that shows the same strip
 * RemoteViews as the home-screen widget. Options mirror the original's
 * pref_notify screen: show the notification at all (default ON, like
 * the original), background card vs transparent, inverse text color,
 * location line, small icon. Updated on every widget refresh and on boot.
 */
object OngoingNotification {
    private const val NOTIF_ID = 7001
    private const val CHANNEL_ID = "shalat_widget"

    fun update(context: Context) {
        val prefs = Prefs(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!prefs.notifWidget) {
            nm.cancel(NOTIF_ID)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Prayer Times Widget", NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Persistent prayer-times strip in the notification shade" }
            nm.createNotificationChannel(channel)
        }
        val colors = ThemeHelper.widgetColors(context, prefs)
        // With a transparent background the strip sits on the system's
        // notification card: force the color scheme to match the card
        // (dark text on a light card in day mode), otherwise the white
        // upcoming times are invisible on the white card.
        val views = if (prefs.notifWidgetBg) {
            StripWidget.buildRemoteViews(context)
        } else {
            StripWidget.buildRemoteViews(
                context, forceBg = if (ThemeHelper.isNight(context)) "dark" else "light"
            )
        }
        if (prefs.notifWidgetBg) {
            // Opaque card background (the original's notification_bgr).
            views.setInt(R.id.stripRoot, "setBackgroundColor", if (ThemeHelper.isNight(context)) {
                Color.parseColor("#FF1F1F1F")
            } else {
                Color.WHITE
            })
        } else {
            views.setInt(R.id.stripRoot, "setBackgroundColor", Color.TRANSPARENT)
        }
        if (prefs.notifWidgetInverse) {
            // Swap text/muted (the original's notification_inverse).
            val timeIds = listOf(
                R.id.tvTimeFajr, R.id.tvTimeSunrise, R.id.tvTimeDuha, R.id.tvTimeDhuhr,
                R.id.tvTimeAsr, R.id.tvTimeMaghrib, R.id.tvTimeIsha
            )
            val labelIds = listOf(
                R.id.tvLabelFajr, R.id.tvLabelSunrise, R.id.tvLabelDuha, R.id.tvLabelDhuhr,
                R.id.tvLabelAsr, R.id.tvLabelMaghrib, R.id.tvLabelIsha
            )
            views.setTextColor(R.id.tvStripHijri, colors.muted)
            views.setTextColor(R.id.tvStripLocation, colors.text)
            for (id in timeIds) views.setTextColor(id, colors.muted)
            for (id in labelIds) views.setTextColor(id, colors.text)
        }
        if (!prefs.notifWidgetLocation) {
            views.setViewVisibility(R.id.ivStripPin, View.INVISIBLE)
            views.setViewVisibility(R.id.tvStripLocation, View.INVISIBLE)
        }
        val intent = Intent(context, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(
                if (prefs.notifWidgetIcon) R.mipmap.ic_launcher
                else android.R.drawable.ic_lock_idle_alarm
            )
            .setContentTitle(context.getString(R.string.app_name))
            .setCustomContentView(views)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pending)
            .build()
        nm.notify(NOTIF_ID, notification)
    }

    fun cancel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIF_ID)
    }
}
