package riiwa.shalattime.app.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Local persistence for the v0.0.2 trackers (qada, journal, fasting,
 * Quran bookmarks, zakat prices, mosque cache).
 *
 * NOTE on Room: app/build.gradle.kts does not declare Room, and the
 * manual (no-Gradle) build has no annotation processor, so Room's
 * generated code cannot be produced there. These stores therefore use
 * SharedPreferences + org.json (built into Android) — one small store,
 * same data, no new dependency. If the Gradle build ever gains kapt,
 * this can move to Room without changing the activities' API surface.
 */
class TrackerStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("shalat_tracker", Context.MODE_PRIVATE)

    companion object {
        /** The five prayers that can be owed / journaled (no Sunrise/Duha). */
        val PRAYERS = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")

        fun todayKey(tzId: String = TimeZone.getDefault().id): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone(tzId)
            }.format(Date())

        fun dateKey(millis: Long, tzId: String): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone(tzId)
            }.format(Date(millis))

        fun displayDate(key: String): String = try {
            val p = key.split("-")
            "${p[2]}-${p[1]}-${p[0]}"
        } catch (e: Exception) {
            key
        }

        /** Previous calendar day of a yyyy-MM-dd key (UTC math, date-only). */
        fun prevDay(key: String): String {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                val p = key.split("-")
                set(p[0].toInt(), p[1].toInt() - 1, p[2].toInt(), 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_MONTH, -1)
            }
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(cal.time)
        }
    }

    // ---- Qada (missed prayers / fasts owed) ----
    // al-azan-compose's Counter model, reimplemented: one JSON list holding
    // the whole set (id, count, lastModified, lastCount audit stamps).
    // Six defaults: the five prayers + fast (missed fasts owed).
    // Decrement clamps at 0. No Room table — a 6-row list does not need one.

    data class Counter(
        val id: String,
        val count: Int,
        val lastModified: Long? = null,
        val lastCount: Int? = null
    )

    val QADA_DEFAULTS = listOf("fajr", "dhuhr", "asr", "maghrib", "isha", "fast")

    private fun qadaList(): MutableList<Counter> {
        val out = mutableListOf<Counter>()
        try {
            val arr = JSONArray(prefs.getString("qada_json", "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    Counter(
                        o.optString("id"),
                        o.optInt("count", 0),
                        if (o.has("lastModified")) o.optLong("lastModified") else null,
                        if (o.has("lastCount")) o.optInt("lastCount") else null
                    )
                )
            }
        } catch (e: Exception) {
        }
        if (out.isEmpty()) {
            // Migrate the pre-0.0.2 per-prayer keys, if any.
            var migrated = false
            for (id in QADA_DEFAULTS) {
                val n = prefs.getInt("qada_$id", 0)
                if (n > 0) migrated = true
                out.add(Counter(id, n))
            }
            if (migrated) saveQada(out)
            return out
        }
        // Prepend any missing default at count 0 (al-azan ensureDefaults).
        for (id in QADA_DEFAULTS) {
            if (out.none { it.id == id }) out.add(Counter(id, 0))
        }
        return out
    }

    private fun saveQada(list: List<Counter>) {
        val arr = JSONArray()
        list.forEach {
            val o = JSONObject().put("id", it.id).put("count", it.count)
            it.lastModified?.let { lm -> o.put("lastModified", lm) }
            it.lastCount?.let { lc -> o.put("lastCount", lc) }
            arr.put(o)
        }
        prefs.edit().putString("qada_json", arr.toString()).apply()
    }

    fun qadaCounters(): List<Counter> = qadaList()

    fun qadaCount(prayer: String): Int =
        qadaList().find { it.id == prayer }?.count ?: 0

    fun qadaTotal(): Int = qadaList().sumOf { it.count }

    fun qadaAddMissed(prayer: String) {
        val list = qadaList()
        val i = list.indexOfFirst { it.id == prayer }
        if (i < 0) return
        val old = list[i]
        list[i] = old.copy(count = old.count + 1, lastCount = old.count, lastModified = System.currentTimeMillis())
        saveQada(list)
    }

    /** Repay one: never goes below zero. Returns the new count. */
    fun qadaRepay(prayer: String): Int {
        val list = qadaList()
        val i = list.indexOfFirst { it.id == prayer }
        if (i < 0) return 0
        val old = list[i]
        val n = maxOf(0, old.count - 1)
        list[i] = old.copy(count = n, lastCount = old.count, lastModified = System.currentTimeMillis())
        saveQada(list)
        return n
    }

    /** Set the owed count directly (edit dialog). Clamped at 0. */
    fun qadaSet(prayer: String, count: Int) {
        val list = qadaList()
        val i = list.indexOfFirst { it.id == prayer }
        if (i < 0) return
        val old = list[i]
        list[i] = old.copy(
            count = maxOf(0, count), lastCount = old.count,
            lastModified = System.currentTimeMillis()
        )
        saveQada(list)
    }

    // ---- Prayer journal: one entry per day ----

    private fun journalObj(): JSONObject = try {
        JSONObject(prefs.getString("journal_json", "{}") ?: "{}")
    } catch (e: Exception) {
        JSONObject()
    }

    private fun saveJournal(obj: JSONObject) {
        prefs.edit().putString("journal_json", obj.toString()).apply()
    }

    data class JournalDay(val done: Set<String>, val note: String)

    fun journalDay(dateKey: String): JournalDay {
        val o = journalObj().optJSONObject(dateKey) ?: return JournalDay(emptySet(), "")
        val done = mutableSetOf<String>()
        val arr = o.optJSONArray("done")
        if (arr != null) for (i in 0 until arr.length()) done.add(arr.optString(i))
        return JournalDay(done, o.optString("note", ""))
    }

    fun journalSetDone(dateKey: String, prayer: String, done: Boolean) {
        val obj = journalObj()
        val day = obj.optJSONObject(dateKey) ?: JSONObject()
        val arr = day.optJSONArray("done") ?: JSONArray()
        val set = mutableSetOf<String>()
        for (i in 0 until arr.length()) set.add(arr.optString(i))
        if (done) set.add(prayer) else set.remove(prayer)
        val out = JSONArray()
        PRAYERS.filter { set.contains(it) }.forEach { out.put(it) }
        day.put("done", out)
        obj.put(dateKey, day)
        saveJournal(obj)
    }

    fun journalSetNote(dateKey: String, note: String) {
        val obj = journalObj()
        val day = obj.optJSONObject(dateKey) ?: JSONObject()
        day.put("note", note)
        obj.put(dateKey, day)
        saveJournal(obj)
    }

    /** Last 14 days (newest first) that have any journal entry. */
    fun journalRecent(tzId: String, limit: Int = 14): List<Pair<String, JournalDay>> {
        val obj = journalObj()
        val keys = mutableListOf<String>()
        val it = obj.keys()
        while (it.hasNext()) keys.add(it.next())
        return keys.sortedDescending().take(limit).map { it to journalDay(it) }
    }

    /** Consecutive days ending today (or yesterday, if today is not yet
     *  complete) on which all 5 prayers were done. */
    fun journalStreak(tzId: String): Int {
        var streak = 0
        var key = todayKey(tzId)
        if (journalDay(key).done.size < 5) key = prevDay(key)
        while (journalDay(key).done.size >= 5) {
            streak++
            key = prevDay(key)
        }
        return streak
    }

    // ---- Fasting tracker ----

    data class Fast(val dateKey: String, val type: String)

    private fun fastList(): MutableList<Fast> {
        val out = mutableListOf<Fast>()
        try {
            val arr = JSONArray(prefs.getString("fasting_json", "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(Fast(o.optString("date"), o.optString("type")))
            }
        } catch (e: Exception) {
        }
        return out
    }

    private fun saveFasts(list: List<Fast>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("date", it.dateKey).put("type", it.type)) }
        prefs.edit().putString("fasting_json", arr.toString()).apply()
    }

    fun fasts(): List<Fast> = fastList().sortedByDescending { it.dateKey }

    fun hasFast(dateKey: String): Boolean = fastList().any { it.dateKey == dateKey }

    /** Returns false if a fast is already logged for that day. */
    fun logFast(dateKey: String, type: String): Boolean {
        val list = fastList()
        if (list.any { it.dateKey == dateKey }) return false
        list.add(Fast(dateKey, type))
        saveFasts(list)
        return true
    }

    fun removeFast(dateKey: String) {
        saveFasts(fastList().filter { it.dateKey != dateKey })
    }

    fun fastCount(type: String? = null): Int =
        fastList().count { type == null || it.type == type }

    /** Consecutive days with a logged fast, ending today or yesterday. */
    fun fastStreak(tzId: String): Int {
        val logged = fastList().map { it.dateKey }.toSet()
        var streak = 0
        var key = todayKey(tzId)
        if (!logged.contains(key)) key = prevDay(key)
        while (logged.contains(key)) {
            streak++
            key = prevDay(key)
        }
        return streak
    }

    // ---- Quran bookmarks: "surah:ayah" ----

    fun bookmarks(): Set<String> =
        prefs.getStringSet("quran_bookmarks", emptySet()) ?: emptySet()

    fun isBookmarked(surah: Int, ayah: Int): Boolean =
        bookmarks().contains("$surah:$ayah")

    fun toggleBookmark(surah: Int, ayah: Int): Boolean {
        val set = bookmarks().toMutableSet()
        val key = "$surah:$ayah"
        val nowOn = if (set.contains(key)) {
            set.remove(key); false
        } else {
            set.add(key); true
        }
        prefs.edit().putStringSet("quran_bookmarks", set).apply()
        return nowOn
    }

    // ---- Zakat prices (IDR; 0 = never set) ----

    var goldPricePerGram: Long
        get() = prefs.getLong("zakat_gold_per_gram", 0L)
        set(v) = prefs.edit().putLong("zakat_gold_per_gram", v).apply()

    var silverPricePerGram: Long
        get() = prefs.getLong("zakat_silver_per_gram", 0L)
        set(v) = prefs.edit().putLong("zakat_silver_per_gram", v).apply()

    var ricePricePerKg: Long
        get() = prefs.getLong("zakat_rice_per_kg", 0L)
        set(v) = prefs.edit().putLong("zakat_rice_per_kg", v).apply()

    var goldPriceSource: String?
        get() = prefs.getString("zakat_gold_source", null)
        set(v) = prefs.edit().putString("zakat_gold_source", v).apply()

    /** When the online gold price was last fetched (0 = never). Prices
     *  are treated as stale after 3 h (mihrab-phone's refresh window). */
    var goldPriceFetchedAt: Long
        get() = prefs.getLong("zakat_gold_fetched_at", 0L)
        set(v) = prefs.edit().putLong("zakat_gold_fetched_at", v).apply()

    // ---- Mosque cache (last good Overpass response) ----

    var mosqueCacheJson: String?
        get() = prefs.getString("mosques_json", null)
        set(v) = prefs.edit().putString("mosques_json", v).apply()

    var mosqueCacheAt: Long
        get() = prefs.getLong("mosques_cached_at", 0L)
        set(v) = prefs.edit().putLong("mosques_cached_at", v).apply()

    var mosqueCacheLat: Float
        get() = prefs.getFloat("mosques_lat", 0f)
        set(v) = prefs.edit().putFloat("mosques_lat", v).apply()

    var mosqueCacheLon: Float
        get() = prefs.getFloat("mosques_lon", 0f)
        set(v) = prefs.edit().putFloat("mosques_lon", v).apply()
}
