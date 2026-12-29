package riiwa.shalattime.app

import android.app.AlertDialog
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import riiwa.shalattime.app.data.TrackerStore

/**
 * Qada counter: log missed prayers (and fasts) owed, repay one by one.
 * Model follows al-azan-compose's generic Counter list (six defaults:
 * the five prayers + fast), one JSON value, decrement clamped at 0,
 * last-change audit per row, long-press to set the count directly.
 * Persisted locally.
 */
class QadaActivity : AppCompatActivity() {

    private lateinit var store: TrackerStore
    private lateinit var tvTotal: TextView
    private lateinit var rowsContainer: LinearLayout
    private val countViews = mutableMapOf<String, TextView>()
    private val historyViews = mutableMapOf<String, TextView>()

    private fun prayerName(key: String): String = when (key) {
        "fajr" -> getString(R.string.prayer_fajr)
        "dhuhr" -> getString(R.string.prayer_dhuhr)
        "asr" -> getString(R.string.prayer_asr)
        "maghrib" -> getString(R.string.prayer_maghrib)
        "isha" -> getString(R.string.prayer_isha)
        "fast" -> getString(R.string.qada_fast)
        else -> key
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qada)
        store = TrackerStore(this)
        tvTotal = findViewById(R.id.tvTotal)
        rowsContainer = findViewById(R.id.rowsContainer)

        val inflater = LayoutInflater.from(this)
        for (counter in store.qadaCounters()) {
            val key = counter.id
            val row = inflater.inflate(R.layout.item_qada, rowsContainer, false)
            row.findViewById<TextView>(R.id.tvName).text = prayerName(key)
            val tvCount = row.findViewById<TextView>(R.id.tvCount)
            val tvHistory = row.findViewById<TextView>(R.id.tvHistory)
            countViews[key] = tvCount
            historyViews[key] = tvHistory
            row.findViewById<Button>(R.id.btnMissed).setOnClickListener {
                store.qadaAddMissed(key)
                refresh()
            }
            row.findViewById<Button>(R.id.btnRepaid).setOnClickListener {
                store.qadaRepay(key)
                refresh()
            }
            // Long-press a row to set the owed count directly.
            row.setOnLongClickListener {
                showEditDialog(key)
                true
            }
            rowsContainer.addView(row)
        }
        refresh()
    }

    private fun showEditDialog(key: String) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(store.qadaCount(key).toString())
            setSelection(text.length)
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.qada_edit_title, prayerName(key)))
            .setView(input)
            .setPositiveButton(R.string.qada_set) { _, _ ->
                val n = input.text.toString().toIntOrNull() ?: return@setPositiveButton
                store.qadaSet(key, n)
                refresh()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun refresh() {
        for (counter in store.qadaCounters()) {
            val n = counter.count
            countViews[counter.id]?.text = resources.getQuantityString(
                R.plurals.qada_owed, n, n
            )
            val hist = historyViews[counter.id]
            if (hist != null) {
                if (counter.lastModified != null && counter.lastCount != null) {
                    hist.visibility = View.VISIBLE
                    hist.text = getString(
                        R.string.qada_last_change,
                        counter.lastCount, n, timeAgo(counter.lastModified)
                    )
                } else {
                    hist.visibility = View.GONE
                }
            }
        }
        tvTotal.text = getString(R.string.qada_total, store.qadaTotal())
    }

    private fun timeAgo(millis: Long): String {
        val mins = (System.currentTimeMillis() - millis) / 60000
        return when {
            mins < 1 -> getString(R.string.time_just_now)
            mins < 60 -> getString(R.string.time_minutes_ago, mins)
            mins < 1440 -> getString(R.string.time_hours_ago, mins / 60)
            else -> getString(R.string.time_days_ago, mins / 1440)
        }
    }
}
