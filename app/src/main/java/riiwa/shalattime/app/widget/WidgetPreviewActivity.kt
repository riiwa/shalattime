package riiwa.shalattime.app.widget

import android.os.Bundle
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import riiwa.shalattime.app.R
import riiwa.shalattime.app.ThemeHelper

/**
 * Renders the strip widget's exact RemoteViews inside the app, since
 * Tinydroid's launcher has no widget picker and the widget cannot be
 * hosted live there. RemoteViews.apply() inflates the real widget layout
 * with the real update code, so this is a faithful render.
 * Only reachable from Settings when the app is debuggable.
 */
class WidgetPreviewActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        val container = FrameLayout(this).apply {
            setPadding(32, 64, 32, 32)
        }
        setContentView(container)
        val views = StripWidget.buildRemoteViews(this)
        // RemoteViews.apply() inflates but does NOT attach to the parent
        // (it inflates with attachToRoot=false); add the returned view.
        container.addView(views.apply(this, container))
    }
}
