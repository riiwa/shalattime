package riiwa.shalattime.app

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import riiwa.shalattime.app.data.DayTimes
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.data.TimetableFile
import riiwa.shalattime.app.data.TrackerStore
import riiwa.shalattime.app.engine.HijriDate
import riiwa.shalattime.app.location.LocationResolver
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Fasting tracker: Ramadan + sunnah fasts (Monday/Thursday, Ayyamul
 * Bidh 13/14/15 Hijri). Suhoor end = Fajr, iftar = Maghrib from the
 * user's location prayer times. Streaks + history, all local.
 */
class FastingActivity : AppCompatActivity() {

    private lateinit var store: TrackerStore
    private lateinit var prefs: Prefs
    private lateinit var tzId: String
    private lateinit var todayKey: String
    private lateinit var spType: Spinner
    private lateinit var tvStreak: TextView
    private lateinit var tvLogged: TextView
    private lateinit var tvHistory: TextView

    private val types = listOf("ramadan", "monday", "thursday", "ayyamul_bidh")

    private fun typeName(type: String): String = when (type) {
        "ramadan" -> getString(R.string.fast_ramadan)
        "monday" -> getString(R.string.fast_monday)
        "thursday" -> getString(R.string.fast_thursday)
        "ayyamul_bidh" -> getString(R.string.fast_ayyamul_bidh)
        else -> type
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fasting)
        store = TrackerStore(this)
        prefs = Prefs(this)
        val loc = LocationResolver.resolveSync(this, prefs)
        tzId = loc.tzId
        todayKey = TrackerStore.todayKey(tzId)

        spType = findViewById(R.id.spType)
        tvStreak = findViewById(R.id.tvStreak)
        tvLogged = findViewById(R.id.tvLogged)
        tvHistory = findViewById(R.id.tvHistory)

        val todayCal = Calendar.getInstance(TimeZone.getTimeZone(tzId))
        val dayTimes = DayTimes.offline(prefs, loc.lat, loc.lon, tzId, todayCal, TimetableFile.load(this))
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone(tzId)
        }
        val hijri = HijriDate.forMoment(
            System.currentTimeMillis(), tzId, dayTimes.maghrib, prefs.hijriShift,
            prefs.hijriRolloverMaghrib
        )
        val indonesian = Locale.getDefault().language.let { it == "in" || it == "id" }
        val dayOfWeek = todayCal.get(Calendar.DAY_OF_WEEK)
        val hints = mutableListOf<String>()
        if (hijri.month == 9) hints.add(getString(R.string.fast_is_ramadan))
        if (dayOfWeek == Calendar.MONDAY) hints.add(getString(R.string.fast_is_monday))
        if (dayOfWeek == Calendar.THURSDAY) hints.add(getString(R.string.fast_is_thursday))
        if (hijri.day in 13..15) hints.add(getString(R.string.fast_is_ayyamul_bidh))
        findViewById<TextView>(R.id.tvToday).text =
            SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date()) +
                " • " + HijriDate.format(hijri, indonesian) +
                if (hints.isNotEmpty()) "\n" + hints.joinToString(" • ") else ""
        findViewById<TextView>(R.id.tvTimes).text = getString(
            R.string.fasting_times, fmt.format(Date(dayTimes.fajr)), fmt.format(Date(dayTimes.maghrib))
        )

        spType.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            types.map { typeName(it) }
        )
        // Pre-select today's most likely fast.
        val defaultType = when {
            hijri.month == 9 -> "ramadan"
            dayOfWeek == Calendar.MONDAY -> "monday"
            dayOfWeek == Calendar.THURSDAY -> "thursday"
            hijri.day in 13..15 -> "ayyamul_bidh"
            else -> "monday"
        }
        spType.setSelection(types.indexOf(defaultType))

        findViewById<Button>(R.id.btnLogFast).setOnClickListener {
            val type = types[spType.selectedItemPosition]
            if (store.logFast(todayKey, type)) {
                Toast.makeText(this, R.string.fasting_logged, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, R.string.fasting_already_logged, Toast.LENGTH_SHORT).show()
            }
            refresh()
        }
        refresh()
    }

    private fun refresh() {
        val streak = store.fastStreak(tzId)
        tvStreak.text = resources.getQuantityString(R.plurals.fasting_streak, streak, streak)
        val total = store.fastCount()
        tvLogged.text = getString(
            R.string.fasting_totals, total,
            store.fastCount("ramadan"), store.fastCount("monday") + store.fastCount("thursday"),
            store.fastCount("ayyamul_bidh")
        ) + if (store.hasFast(todayKey)) "\n" + getString(R.string.fasting_today_logged) else ""
        val history = store.fasts().take(30)
        tvHistory.text = if (history.isEmpty()) {
            getString(R.string.fasting_empty)
        } else {
            history.joinToString("\n") {
                "${TrackerStore.displayDate(it.dateKey)} — ${typeName(it.type)}"
            }
        }
    }
}
