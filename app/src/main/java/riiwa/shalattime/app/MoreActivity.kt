package riiwa.shalattime.app

import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import riiwa.shalattime.app.data.Prefs

/** "More" hub: the v0.0.2 features live here so the main prayer list stays clean. */
class MoreActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_more)
        val prefs = Prefs(this)
        findViewById<TextView>(R.id.tvTitle).setTextSize(
            TypedValue.COMPLEX_UNIT_SP, 24f * ThemeHelper.sizeMultiplier(prefs)
        )
        // Custom app accent (0.0.6): tint the hub buttons with it.
        if (prefs.customAccentArgb != -1) {
            val accent = ThemeHelper.accentColor(this, prefs)
            for (id in listOf(
                R.id.btnZakat, R.id.btnQada, R.id.btnJournal,
                R.id.btnFasting, R.id.btnMosques, R.id.btnQuran
            )) {
                ThemeHelper.tintFilledButton(findViewById<android.widget.Button>(id), accent)
            }
        }
        findViewById<TextView>(R.id.btnZakat).setOnClickListener {
            startActivity(Intent(this, ZakatActivity::class.java))
        }
        findViewById<TextView>(R.id.btnQada).setOnClickListener {
            startActivity(Intent(this, QadaActivity::class.java))
        }
        findViewById<TextView>(R.id.btnJournal).setOnClickListener {
            startActivity(Intent(this, JournalActivity::class.java))
        }
        findViewById<TextView>(R.id.btnFasting).setOnClickListener {
            startActivity(Intent(this, FastingActivity::class.java))
        }
        findViewById<TextView>(R.id.btnMosques).setOnClickListener {
            startActivity(Intent(this, MosquesActivity::class.java))
        }
        findViewById<TextView>(R.id.btnQuran).setOnClickListener {
            startActivity(Intent(this, QuranActivity::class.java))
        }
    }
}
