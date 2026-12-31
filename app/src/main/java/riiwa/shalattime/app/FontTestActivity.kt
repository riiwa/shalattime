package riiwa.shalattime.app

import android.os.Bundle
import android.widget.TextView
import riiwa.shalattime.app.data.Prefs

/**
 * Font test screen (0.0.5, dev/verification only — no entry point in
 * the UI; launch with adb:
 * `am start -n riiwa.shalattime.app/.FontTestActivity`).
 *
 * Renders one sample row per script/coverage area so a screenshot can
 * confirm no missing-glyph (tofu) boxes: Latin, Indonesian, Quran
 * Arabic in the reader font, dua Arabic, Hijri (Arabic-Indic) numerals,
 * common symbols — plus one row per bundled Quran font for comparison.
 * UI rows use the UI font (system default unless Noto Sans is picked);
 * Arabic rows use the Quran font with the Noto Naskh fallback behind it.
 */
class FontTestActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_font_test)
        val prefs = Prefs(this)
        FontManager.applyUiFont(findViewById(android.R.id.content), prefs)

        val ui = FontManager.uiTypeface(this, prefs)
        val quran = FontManager.quranTypeface(this, prefs)
        fun set(id: Int, tf: android.graphics.Typeface) {
            findViewById<TextView>(id).typeface = tf
        }
        set(R.id.tvTestLatin, ui)
        set(R.id.tvTestIndonesian, ui)
        set(R.id.tvTestQuran, quran)
        set(R.id.tvTestDua, quran)
        set(R.id.tvTestHijri, quran)
        set(R.id.tvTestSymbols, ui)
        val fallback = FontManager.uiFallbackTypeface(this)
        set(R.id.tvTestUrdu, fallback)
        set(R.id.tvTestPersian, fallback)
        set(R.id.tvTestChinese, fallback)
        set(R.id.tvTestBengali, fallback)
        set(R.id.tvTestHindi, fallback)
        // One row per Quran font, for side-by-side comparison (explicit
        // keys — the user's stored choice is never touched).
        val bismillah = getString(R.string.font_preview_bismillah)
        val amiri = findViewById<TextView>(R.id.tvTestAmiri)
        amiri.text = bismillah
        amiri.typeface = FontManager.quranTypeface(this, "amiri")
        val kfgqpc = findViewById<TextView>(R.id.tvTestKfgqpc)
        kfgqpc.text = bismillah
        kfgqpc.typeface = FontManager.quranTypeface(this, "kfgqpc")
        val scheh = findViewById<TextView>(R.id.tvTestScheherazade)
        scheh.text = bismillah
        scheh.typeface = FontManager.quranTypeface(this, "scheherazade")
    }
}
