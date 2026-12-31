package riiwa.shalattime.app

import android.content.Context
import androidx.appcompat.app.AppCompatActivity

/**
 * Shared base Activity (0.0.8) so every screen picks up the user's
 * persisted app language (including RTL direction) down to API 21.
 */
open class BaseActivity : AppCompatActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrapContext(newBase))
    }
}
