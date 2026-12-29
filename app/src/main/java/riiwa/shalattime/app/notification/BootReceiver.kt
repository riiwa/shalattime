package riiwa.shalattime.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            PrayerAlarmManager.scheduleAllAlarms(context)
            riiwa.shalattime.app.widget.WidgetRefresh.updateAll(context)
        }
    }
}
