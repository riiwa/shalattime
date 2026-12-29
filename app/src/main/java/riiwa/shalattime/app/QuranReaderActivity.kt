package riiwa.shalattime.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import riiwa.shalattime.app.data.QuranData
import riiwa.shalattime.app.data.TrackerStore

/** Ayah view for one surah: Arabic + Indonesian translation, bookmarks. */
class QuranReaderActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SURAH = "surah"
    }

    private lateinit var store: TrackerStore
    private var surahNumber = 1
    private var ayahs = listOf<QuranData.Ayah>()
    private var adapter: AyahAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quran_reader)
        store = TrackerStore(this)
        surahNumber = intent.getIntExtra(EXTRA_SURAH, 1)
        val surah = QuranData.surahs(this).find { it.number == surahNumber }
        findViewById<TextView>(R.id.tvSurahTitle).text = if (surah != null) {
            getString(R.string.quran_reader_title, surah.number, surah.englishName, surah.ayahs)
        } else {
            getString(R.string.quran_title)
        }
        ayahs = QuranData.ayahs(this, surahNumber)
        val rv = findViewById<RecyclerView>(R.id.rvAyahs)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = AyahAdapter()
        rv.adapter = adapter
    }

    inner class AyahAdapter : RecyclerView.Adapter<AyahAdapter.VH>() {
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val number: TextView = v.findViewById(R.id.tvAyahNumber)
            val arabic: TextView = v.findViewById(R.id.tvArabic)
            val translation: TextView = v.findViewById(R.id.tvTranslation)
            val bookmark: Button = v.findViewById(R.id.btnBookmark)
        }

        override fun onCreateViewHolder(p: ViewGroup, t: Int): VH = VH(
            LayoutInflater.from(p.context).inflate(R.layout.item_ayah, p, false)
        )

        override fun onBindViewHolder(h: VH, pos: Int) {
            val ayah = ayahs[pos]
            h.number.text = getString(R.string.quran_ayah_number, ayah.number)
            h.arabic.text = ayah.arabic
            h.translation.text = ayah.translation
            h.bookmark.text = if (store.isBookmarked(surahNumber, ayah.number)) "★" else "☆"
            h.bookmark.setOnClickListener {
                store.toggleBookmark(surahNumber, ayah.number)
                notifyItemChanged(pos)
            }
        }

        override fun getItemCount() = ayahs.size
    }
}
