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
    /**
     * Channel id, bumped in 0.0.6: the 0.0.5 channel ("shalat_widget")
     * was IMPORTANCE_LOW and a channel's importance is immutable once
     * created, so the original's DEFAULT priority (NotifyManager
     * priority 0, foreground service) needs a fresh channel. The old
     * channel stays orphaned on existing installs (harmless — the
     * user can delete it in system Settings); fresh installs only
     * ever see this one.
     */
    const val CHANNEL_ID = "shalat_widget_v2"

    fun update(context: Context) {
        val prefs = Prefs(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!prefs.notifWidget) {
            nm.cancel(NOTIF_ID)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Prayer Times Widget", NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Persistent prayer-times strip in the notification shade" }
            nm.createNotificationChannel(channel)
        }
        // The strip sits on the system's notification card: force the
        // color scheme to match the card (dark text on a light card
        // in day mode, light text at night), otherwise the upcoming
        // times are invisible on the card.
        val forceBg = if (ThemeHelper.isNight(context)) "dark" else "light"
        val colors = ThemeHelper.stripWidgetColors(context, prefs, forceBg)
        val views = StripWidget.buildRemoteViews(context, forceBg = forceBg)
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
            // One toggle for the whole top row, like the original's
            // "Show date and location" (default OFF): with it off the
            // notification is just the times row, divider and labels.
            views.setViewVisibility(R.id.stripTopRow, View.GONE)
        } else {
            views.setViewVisibility(R.id.stripTopRow, View.VISIBLE)
            views.setViewVisibility(R.id.tvStripHijri, View.VISIBLE)
            views.setViewVisibility(R.id.ivStripLocationIcon, View.VISIBLE)
            views.setViewVisibility(R.id.tvStripLocation, View.VISIBLE)
        }
        val intent = Intent(context, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // Strip only, no app chrome (0.0.6): the original's
        // widget_notification posts the strip RemoteViews as the
        // whole notification content — no title, no DecoratedCustom-
        // ViewStyle header (the 0.0.5 build added a "ShalatTime" title
        // row above the strip, which is the awkward placement the user
        // reported: "no details from the app and so on"). The same
        // strip is the big view too, so collapsed and expanded states
        // stay consistent (Android 12+ caps the collapsed custom view
        // at 48dp — the full strip only fits expanded there; see
        // README's notification note for what the system still forces
        // on 12+).
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            // 0.0.7: always the fully transparent small icon. A
            // notification must have a small icon to post, so "no icon"
            // means an invisible one — the shade shows only the strip.
            // (The old toggle picked the launcher icon or an alarm
            // clock here; both are gone. The system may still draw its
            // own app-name/time header on some OEM shades — that is
            // system chrome, not our icon; see README.)
            .setSmallIcon(R.drawable.ic_blank)
            .setCustomContentView(views)
            .setCustomBigContentView(views)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pending)
            .build()
        nm.notify(NOTIF_ID, notification)
    }

    fun cancel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIF_ID)
    }
}
