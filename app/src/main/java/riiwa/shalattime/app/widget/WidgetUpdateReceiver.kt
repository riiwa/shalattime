package riiwa.shalattime.app.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class WidgetUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Any broadcast (exact alarm, tap-to-refresh) refreshes all widgets.
        WidgetRefresh.updateAll(context)
    }
}
