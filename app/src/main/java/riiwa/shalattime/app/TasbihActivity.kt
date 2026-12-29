package riiwa.shalattime.app

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.Button
import android.widget.CheckBox
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import riiwa.shalattime.app.data.Prefs

/**
 * Tasbih (dhikr) counter: big tap area, count, 3 preset dhikrs at 33x,
 * counts persist per dhikr, optional vibration on each tap.
 */
class TasbihActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var tvDhikrArabic: TextView
    private lateinit var tvDhikrLatin: TextView
    private lateinit var tvCount: TextView
    private lateinit var tvProgress: TextView
    private lateinit var btnTap: Button

    private data class Dhikr(val arabic: String, val latin: String, val meaningRes: Int)

    private val dhikrs = listOf(
        Dhikr("سُبْحَانَ اللهِ", "SubhanAllah", R.string.dhikr_subhanallah_meaning),
        Dhikr("الْحَمْدُ لِلَّهِ", "Alhamdulillah", R.string.dhikr_alhamdulillah_meaning),
        Dhikr("اللهُ أَكْبَرُ", "Allahu Akbar", R.string.dhikr_allahuakbar_meaning)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tasbih)
        prefs = Prefs(this)

        tvDhikrArabic = findViewById(R.id.tvDhikrArabic)
        tvDhikrArabic.typeface = FontManager.quranTypeface(this, prefs)
        tvDhikrLatin = findViewById(R.id.tvDhikrLatin)
        tvCount = findViewById(R.id.tvCount)
        tvProgress = findViewById(R.id.tvProgress)
        btnTap = findViewById(R.id.btnTap)

        val presetButtons = listOf<Button>(
            findViewById(R.id.btnDhikr0),
            findViewById(R.id.btnDhikr1),
            findViewById(R.id.btnDhikr2)
        )
        presetButtons.forEachIndexed { i, b ->
            b.text = dhikrs[i].latin
            b.setOnClickListener {
                prefs.tasbihDhikr = i
                refresh()
            }
        }

        btnTap.setOnClickListener {
            val idx = prefs.tasbihDhikr
            prefs.setTasbihCount(idx, prefs.tasbihCount(idx) + 1)
            if (prefs.tasbihVibrate) vibrate()
            refresh()
        }

        findViewById<Button>(R.id.btnReset).setOnClickListener {
            prefs.setTasbihCount(prefs.tasbihDhikr, 0)
            refresh()
        }

        val cbVibrate = findViewById<CheckBox>(R.id.cbVibrate)
        cbVibrate.isChecked = prefs.tasbihVibrate
        cbVibrate.setOnCheckedChangeListener { _, checked ->
            prefs.tasbihVibrate = checked
        }

        refresh()
    }

    private fun refresh() {
        val idx = prefs.tasbihDhikr
        val dhikr = dhikrs[idx]
        tvDhikrArabic.text = dhikr.arabic
        tvDhikrLatin.text = "${dhikr.latin} — ${getString(dhikr.meaningRes)}"
        val count = prefs.tasbihCount(idx)
        tvCount.text = count.toString()
        val cycle = count / 33 + 1
        val inCycle = count % 33
        tvProgress.text = if (count >= 33) {
            getString(R.string.tasbih_progress_cycle, inCycle, 33, cycle)
        } else {
            getString(R.string.tasbih_progress, count, 33)
        }
    }

    private fun vibrate() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (!vibrator.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(20)
        }
    }
}
