package riiwa.shalattime.app.data

import android.content.Context
import riiwa.shalattime.app.R
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Offline Quran reader data.
 *
 * Arabic: Tanzil Quran Text (Uthmani, v1.1), CC BY 3.0, copied verbatim —
 * see res/raw/quran_ar.txt (one ayah per line: surah|ayah|text) and the
 * attribution in the reader screen and README. Tanzil terms: verbatim
 * copies only, source clearly indicated, link to tanzil.net.
 *
 * Indonesian translation: AlQuranCloud edition id.indonesian, by the
 * Indonesian Ministry of Religious Affairs (Kementerian Agama RI).
 * AlQuranCloud distributes translations for free, non-commercial use;
 * copyright stays with the translator/publisher. Shown here unchanged,
 * in a free app with no ads. Same pipe format in res/raw/quran_id.txt.
 *
 * Both files are bundled: Arabic 1.38 MB + Indonesian 1.16 MB raw
 * (~2.5 MB; deflate-compressed inside the APK), so the reader works
 * fully offline. No audio in 0.0.2.
 */
object QuranData {

    data class Surah(val number: Int, val arabicName: String, val englishName: String, val ayahs: Int, val type: String)
    data class Ayah(val number: Int, val arabic: String, val translation: String)

    private var surahsCache: List<Surah>? = null
    private var arabicCache: Map<Int, List<Pair<Int, String>>>? = null
    private var transCache: Map<Int, List<Pair<Int, String>>>? = null

    fun surahs(context: Context): List<Surah> {
        surahsCache?.let { return it }
        val out = mutableListOf<Surah>()
        context.resources.openRawResource(R.raw.surah_meta).use { stream ->
            BufferedReader(InputStreamReader(stream, "UTF-8")).forEachLine { line ->
                val p = line.split("|")
                if (p.size >= 5) {
                    out.add(Surah(p[0].toInt(), p[1], p[2], p[3].toInt(), p[4]))
                }
            }
        }
        surahsCache = out
        return out
    }

    private fun loadMap(context: Context, resId: Int): Map<Int, List<Pair<Int, String>>> {
        val map = HashMap<Int, MutableList<Pair<Int, String>>>()
        context.resources.openRawResource(resId).use { stream ->
            BufferedReader(InputStreamReader(stream, "UTF-8")).forEachLine { line ->
                if (line.isBlank()) return@forEachLine
                val first = line.indexOf('|')
                if (first < 0) return@forEachLine
                val second = line.indexOf('|', first + 1)
                if (second < 0) return@forEachLine
                val surah = line.substring(0, first).toIntOrNull() ?: return@forEachLine
                val ayah = line.substring(first + 1, second).toIntOrNull() ?: return@forEachLine
                val text = line.substring(second + 1)
                map.getOrPut(surah) { mutableListOf() }.add(ayah to text)
            }
        }
        return map
    }

    /** Ayahs of one surah, Arabic + Indonesian translation. */
    fun ayahs(context: Context, surah: Int): List<Ayah> {
        if (arabicCache == null) arabicCache = loadMap(context, R.raw.quran_ar)
        if (transCache == null) transCache = loadMap(context, R.raw.quran_id)
        val ar = arabicCache!![surah] ?: emptyList()
        val id = transCache!![surah]?.associate { it.first to it.second } ?: emptyMap()
        return ar.map { (n, text) -> Ayah(n, text, id[n] ?: "") }
    }
}
