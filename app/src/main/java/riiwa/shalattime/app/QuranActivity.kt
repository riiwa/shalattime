package riiwa.shalattime.app

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.data.QuranData
import riiwa.shalattime.app.data.TrackerStore

/**
 * Quran reader — surah list. Offline text (Tanzil Uthmani, CC BY 3.0)
 * + Indonesian translation (Kementerian Agama RI, via AlQuranCloud).
 * Tap a surah to read; bookmarks listed at the top. No audio in 0.0.2.
 */
class QuranActivity : AppCompatActivity() {

    private lateinit var store: TrackerStore
    private lateinit var prefs: Prefs
    private lateinit var tvBookmarks: TextView
    private var surahs = listOf<QuranData.Surah>()

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quran)
        store = TrackerStore(this)
        prefs = Prefs(this)
        FontManager.applyUiFont(findViewById(android.R.id.content), prefs)
        tvBookmarks = findViewById(R.id.tvBookmarks)
        surahs = QuranData.surahs(this)

        val rv = findViewById<RecyclerView>(R.id.rvSurahs)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = SurahAdapter()
    }

    override fun onResume() {
        super.onResume()
        refreshBookmarks()
    }

    private fun refreshBookmarks() {
        val marks = store.bookmarks().toList()
            .mapNotNull {
                val p = it.split(":")
                if (p.size == 2) {
                    val s = p[0].toIntOrNull()
                    val a = p[1].toIntOrNull()
                    if (s != null && a != null) s to a else null
                } else null
            }.sortedWith(compareBy({ it.first }, { it.second }))
        if (marks.isEmpty()) {
            tvBookmarks.text = getString(R.string.quran_no_bookmarks)
            return
        }
        val names = surahs.associateBy { it.number }
        tvBookmarks.text = marks.joinToString("\n") { (s, a) ->
            val name = names[s]?.englishName ?: s.toString()
            getString(R.string.quran_bookmark_item, name, a)
        }
        tvBookmarks.setOnClickListener {
            // Tap the bookmark list jumps to the first bookmark.
            val (s, _) = marks.first()
            openSurah(s)
        }
    }

    private fun openSurah(number: Int) {
        startActivity(Intent(this, QuranReaderActivity::class.java).apply {
            putExtra(QuranReaderActivity.EXTRA_SURAH, number)
        })
    }

    inner class SurahAdapter : RecyclerView.Adapter<SurahAdapter.VH>() {
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val number: TextView = v.findViewById(R.id.tvNumber)
            val arabicName: TextView = v.findViewById(R.id.tvArabicName)
            val meta: TextView = v.findViewById(R.id.tvMeta)
        }

        override fun onCreateViewHolder(p: ViewGroup, t: Int): VH = VH(
            LayoutInflater.from(p.context).inflate(R.layout.item_surah, p, false)
        )

        override fun onBindViewHolder(h: VH, pos: Int) {
            val s = surahs[pos]
            h.number.text = s.number.toString()
            h.arabicName.text = s.arabicName
            h.arabicName.typeface = FontManager.quranTypeface(h.itemView.context, prefs)
            h.meta.text = getString(
                R.string.quran_surah_meta, s.englishName, s.ayahs, s.type
            )
            h.itemView.setOnClickListener { openSurah(s.number) }
        }

        override fun getItemCount() = surahs.size
    }
}
