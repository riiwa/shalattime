package riiwa.shalattime.app

import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.data.TrackerStore
import riiwa.shalattime.app.location.LocationResolver
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Prayer journal: per-day checklist of the 5 prayers, a short note, streaks. */
class JournalActivity : AppCompatActivity() {

    private lateinit var store: TrackerStore
    private lateinit var prefs: Prefs
    private lateinit var tzId: String
    private lateinit var todayKey: String
    private lateinit var tvStreak: TextView
    private lateinit var tvHistory: TextView
    private lateinit var etNote: EditText
    private val boxes = mutableMapOf<String, CheckBox>()

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_journal)
        store = TrackerStore(this)
        prefs = Prefs(this)
        tzId = LocationResolver.resolveSync(this, prefs).tzId
        todayKey = TrackerStore.todayKey(tzId)

        tvStreak = findViewById(R.id.tvStreak)
        tvHistory = findViewById(R.id.tvHistory)
        etNote = findViewById(R.id.etNote)
        findViewById<TextView>(R.id.tvDate).text = SimpleDateFormat(
            "EEEE, d MMMM yyyy", Locale.getDefault()
        ).format(Date())

        val ids = mapOf(
            "fajr" to R.id.cbFajr, "dhuhr" to R.id.cbDhuhr, "asr" to R.id.cbAsr,
            "maghrib" to R.id.cbMaghrib, "isha" to R.id.cbIsha
        )
        val day = store.journalDay(todayKey)
        for ((key, id) in ids) {
            val cb = findViewById<CheckBox>(id)
            boxes[key] = cb
            cb.isChecked = day.done.contains(key)
            cb.setOnCheckedChangeListener { _, checked ->
                store.journalSetDone(todayKey, key, checked)
                refresh()
            }
        }
        etNote.setText(day.note)
        findViewById<Button>(R.id.btnSaveNote).setOnClickListener {
            store.journalSetNote(todayKey, etNote.text.toString().trim())
            Toast.makeText(this, R.string.journal_note_saved, Toast.LENGTH_SHORT).show()
            refresh()
        }
        refresh()
    }

    private fun refresh() {
        val streak = store.journalStreak(tzId)
        tvStreak.text = resources.getQuantityString(R.plurals.journal_streak, streak, streak)
        val recent = store.journalRecent(tzId)
        if (recent.isEmpty()) {
            tvHistory.text = getString(R.string.journal_empty)
            return
        }
        val sb = StringBuilder()
        for ((key, d) in recent) {
            sb.append(TrackerStore.displayDate(key)).append(": ")
                .append(getString(R.string.journal_done_count, d.done.size))
            if (d.note.isNotBlank()) sb.append(" — ").append(d.note)
            sb.append("\n")
        }
        tvHistory.text = sb.toString().trimEnd()
    }
}
