package riiwa.shalattime.app

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * Daily duas: morning, evening, before/after eating, before sleep.
 * Offline, bundled; see Duas.kt for sourcing.
 */
class DuasActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_duas)

        val container = findViewById<LinearLayout>(R.id.duasContainer)
        val inflater = LayoutInflater.from(this)
        for (dua in Duas.ALL) {
            val card = inflater.inflate(R.layout.item_dua, container, false)
            card.findViewById<TextView>(R.id.tvDuaTitle).text = getString(dua.titleRes)
            card.findViewById<TextView>(R.id.tvDuaArabic).text = dua.arabic
            card.findViewById<TextView>(R.id.tvDuaLatin).text = dua.transliteration
            card.findViewById<TextView>(R.id.tvDuaTranslation).text = getString(dua.translationRes)
            container.addView(card)
        }
    }
}
