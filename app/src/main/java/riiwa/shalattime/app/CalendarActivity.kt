package riiwa.shalattime.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import riiwa.shalattime.app.data.DayTimes
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.data.TimetableFile
import riiwa.shalattime.app.engine.HijriDate
import riiwa.shalattime.app.location.LocationResolver
import riiwa.shalattime.app.widget.WidgetRefresh
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Monthly prayer timetable + Hijri month view in one screen.
 * Gregorian mode: month grid with Hijri day numbers in each cell.
 * Hijri mode: Hijri month grid mapped to Gregorian dates.
 * Today is highlighted; tap a day to see its prayer times.
 * Hijri dates are calculated civil dates (±1 day vs Kemenag rukyat).
 */
class CalendarActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var tvTitle: TextView
    private lateinit var tvSelected: TextView
    private lateinit var dayTimesContainer: LinearLayout
    private lateinit var rvGrid: RecyclerView

    private var hijriMode = false
    private var gregYear = 0
    private var gregMonth = 0 // 0-based
    private var hijriYear = 0
    private var hijriMonth = 0 // 1-based
    private var selectedDay: Calendar? = null

    data class Cell(
        val date: Calendar?, val hijri: HijriDate.Hijri?, val isToday: Boolean, val inMonth: Boolean
    )

    private var cells = listOf<Cell>()

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendar)
        prefs = Prefs(this)

        tvTitle = findViewById(R.id.tvMonthTitle)
        tvSelected = findViewById(R.id.tvSelectedDate)
        dayTimesContainer = findViewById(R.id.dayTimesContainer)
        rvGrid = findViewById(R.id.rvCalendarGrid)
        rvGrid.layoutManager = GridLayoutManager(this, 7)

        val now = Calendar.getInstance()
        gregYear = now.get(Calendar.YEAR)
        gregMonth = now.get(Calendar.MONTH)
        val h = HijriDate.fromGregorian(now)
        hijriYear = h.year
        hijriMonth = h.month
        selectedDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }

        findViewById<Button>(R.id.btnPrevMonth).setOnClickListener { moveMonth(-1) }
        findViewById<Button>(R.id.btnNextMonth).setOnClickListener { moveMonth(1) }
        findViewById<Button>(R.id.btnToday).setOnClickListener {
            val today = Calendar.getInstance()
            gregYear = today.get(Calendar.YEAR)
            gregMonth = today.get(Calendar.MONTH)
            val hh = HijriDate.fromGregorian(today)
            hijriYear = hh.year
            hijriMonth = hh.month
            selectedDay = today
            rebuild()
        }
        findViewById<RadioButton>(R.id.rbGregorian).setOnCheckedChangeListener { _, checked ->
            if (checked) {
                hijriMode = false
                rebuild()
            }
        }
        findViewById<RadioButton>(R.id.rbHijri).setOnCheckedChangeListener { _, checked ->
            if (checked) {
                hijriMode = true
                rebuild()
            }
        }
        // Hijri date adjustment (0.0.6 — moved here from Settings, next
        // to the Hijri dates it changes): same ±2 range, same effect
        // on the displayed Hijri date and the widget. The buttons
        // highlight the current shift; a tap rebuilds the grid.
        setupHijriShift()
        // "Update Hijri date at Maghrib" (0.0.7, the original's General
        // setting, next to the shift it composes with): a tap rebuilds
        // the grid and the widget, so the evening date visibly flips.
        val cbRollover = findViewById<android.widget.CheckBox>(R.id.cbHijriRollover)
        cbRollover.isChecked = prefs.hijriRolloverMaghrib
        cbRollover.setOnCheckedChangeListener { _, v ->
            prefs.hijriRolloverMaghrib = v
            rebuild()
            WidgetRefresh.updateAll(this)
        }

        rebuild()
    }

    private fun setupHijriShift() {
        val buttons = mapOf(
            -2 to R.id.btnShiftMinus2,
            -1 to R.id.btnShiftMinus,
            0 to R.id.btnShift0,
            1 to R.id.btnShiftPlus,
            2 to R.id.btnShiftPlus2
        )
        fun markSelected() {
            val accent = ThemeHelper.accentColor(this, prefs)
            val onSurface = resolveColor(com.google.android.material.R.attr.colorOnSurface)
            for ((shift, id) in buttons) {
                val btn = findViewById<Button>(id)
                if (shift == prefs.hijriShift) {
                    btn.setTextColor(accent)
                    ThemeHelper.tintOutlinedButton(btn, accent)
                } else {
                    btn.setTextColor(onSurface)
                    ThemeHelper.tintOutlinedButton(btn, onSurface)
                }
            }
        }
        markSelected()
        for ((shift, id) in buttons) {
            findViewById<Button>(id).setOnClickListener {
                prefs.hijriShift = shift
                markSelected()
                rebuild()
            }
        }
    }

    private fun resolveColor(attr: Int): Int {
        val tv = android.util.TypedValue()
        theme.resolveAttribute(attr, tv, true)
        return tv.data
    }

    private fun moveMonth(delta: Int) {
        if (hijriMode) {
            hijriMonth += delta
            if (hijriMonth < 1) {
                hijriMonth = 12; hijriYear--
            } else if (hijriMonth > 12) {
                hijriMonth = 1; hijriYear++
            }
        } else {
            gregMonth += delta
            if (gregMonth < 0) {
                gregMonth = 11; gregYear--
            } else if (gregMonth > 11) {
                gregMonth = 0; gregYear++
            }
        }
        rebuild()
    }

    private fun rebuild() {
        val loc = LocationResolver.resolveSync(this, prefs)
        val tz = TimeZone.getTimeZone(loc.tzId)
        val todayCal = Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val indonesian = Locale.getDefault().language.let { it == "in" || it == "id" }
        val monthFmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).apply { timeZone = tz }

        val firstDay = Calendar.getInstance(tz)
        val daysInMonth: Int
        if (hijriMode) {
            val (y, m, d) = HijriDate.toGregorian(HijriDate.Hijri(hijriYear, hijriMonth, 1))
            firstDay.set(y, m - 1, d, 0, 0, 0)
            firstDay.set(Calendar.MILLISECOND, 0)
            daysInMonth = HijriDate.monthLength(hijriYear, hijriMonth)
            tvTitle.text = "${HijriDate.monthName(hijriMonth, indonesian)} $hijriYear H"
        } else {
            firstDay.set(gregYear, gregMonth, 1, 0, 0, 0)
            firstDay.set(Calendar.MILLISECOND, 0)
            daysInMonth = firstDay.getActualMaximum(Calendar.DAY_OF_MONTH)
            tvTitle.text = monthFmt.format(firstDay.time)
        }

        val firstDow = (firstDay.get(Calendar.DAY_OF_WEEK) - firstDay.firstDayOfWeek + 7) % 7
        val list = mutableListOf<Cell>()
        repeat(firstDow) { list.add(Cell(null, null, false, false)) }
        for (d in 0 until daysInMonth) {
            val cal = (firstDay.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, d) }
            val isToday = cal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                cal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)
            list.add(Cell(cal, HijriDate.fromGregorian(cal), isToday, true))
        }
        cells = list
        rvGrid.adapter = CalendarAdapter(cells) { cell ->
            selectedDay = cell.date
            rvGrid.adapter?.notifyDataSetChanged()
            showSelectedDay()
        }
        showSelectedDay()
    }

    private fun showSelectedDay() {
        val sel = selectedDay ?: return
        val loc = LocationResolver.resolveSync(this, prefs)
        val tz = TimeZone.getTimeZone(loc.tzId)
        val indonesian = Locale.getDefault().language.let { it == "in" || it == "id" }
        val dateFmt = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).apply {
            timeZone = tz
        }
        val times = DayTimes.offline(prefs, loc.lat, loc.lon, loc.tzId, sel, TimetableFile.load(this))
        val isToday = sel.get(Calendar.YEAR) == Calendar.getInstance(tz).get(Calendar.YEAR) &&
            sel.get(Calendar.DAY_OF_YEAR) == Calendar.getInstance(tz).get(Calendar.DAY_OF_YEAR)
        val hijriText = if (isToday) {
            HijriDate.displayHijri(
                System.currentTimeMillis(), loc.tzId, times.maghrib,
                prefs.hijriShift, null, indonesian, prefs.hijriRolloverMaghrib
            )
        } else {
            HijriDate.format(
                HijriDate.shiftDays(HijriDate.fromGregorian(sel), prefs.hijriShift), indonesian
            )
        }
        tvSelected.text = "${dateFmt.format(sel.time)} • $hijriText"

        dayTimesContainer.removeAllViews()
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault()).apply { timeZone = tz }
        for (pt in times.list()) {
            val row = LayoutInflater.from(this)
                .inflate(R.layout.item_prayer, dayTimesContainer, false)
            row.findViewById<TextView>(R.id.tvPrayerName).text = prayerName(pt.prayer)
            row.findViewById<TextView>(R.id.tvPrayerTime).text = timeFmt.format(Date(pt.time))
            row.findViewById<TextView>(R.id.tvCountdown).visibility = View.GONE
            dayTimesContainer.addView(row)
        }
    }

    private fun prayerName(prayer: riiwa.shalattime.app.data.Prayer): String = when (prayer) {
        riiwa.shalattime.app.data.Prayer.IMSAK -> getString(R.string.prayer_imsak)
        riiwa.shalattime.app.data.Prayer.FAJR -> getString(R.string.prayer_fajr)
        riiwa.shalattime.app.data.Prayer.SUNRISE -> getString(R.string.prayer_sunrise)
        riiwa.shalattime.app.data.Prayer.DUHA -> getString(R.string.prayer_duha)
        riiwa.shalattime.app.data.Prayer.DHUHR -> getString(R.string.prayer_dhuhr)
        riiwa.shalattime.app.data.Prayer.JUMUAH -> getString(R.string.prayer_jumuah)
        riiwa.shalattime.app.data.Prayer.ASR -> getString(R.string.prayer_asr)
        riiwa.shalattime.app.data.Prayer.MAGHRIB -> getString(R.string.prayer_maghrib)
        riiwa.shalattime.app.data.Prayer.ISHA -> getString(R.string.prayer_isha)
    }

    inner class CalendarAdapter(
        private val cells: List<Cell>,
        private val onTap: (Cell) -> Unit
    ) : RecyclerView.Adapter<CalendarAdapter.Holder>() {

        inner class Holder(view: View) : RecyclerView.ViewHolder(view) {
            val tvDay: TextView = view.findViewById(R.id.tvCalDay)
            val tvHijri: TextView = view.findViewById(R.id.tvCalHijri)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            return Holder(
                LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_calendar_day, parent, false)
            )
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val cell = cells[position]
            if (cell.date == null) {
                holder.tvDay.text = ""
                holder.tvHijri.text = ""
                holder.itemView.setBackgroundColor(0)
                holder.itemView.setOnClickListener(null)
                return
            }
            holder.tvDay.text = cell.date.get(Calendar.DAY_OF_MONTH).toString()
            holder.tvHijri.text = cell.hijri?.day?.toString() ?: ""
            val isSelected = selectedDay?.let {
                it.get(Calendar.YEAR) == cell.date.get(Calendar.YEAR) &&
                    it.get(Calendar.DAY_OF_YEAR) == cell.date.get(Calendar.DAY_OF_YEAR)
            } == true
            val primary = resolveColor(com.google.android.material.R.attr.colorPrimary)
            val primaryContainer =
                resolveColor(com.google.android.material.R.attr.colorPrimaryContainer)
            val onPrimary = resolveColor(com.google.android.material.R.attr.colorOnPrimary)
            when {
                isSelected -> {
                    holder.itemView.setBackgroundColor(primary)
                    holder.tvDay.setTextColor(onPrimary)
                    holder.tvHijri.setTextColor(onPrimary)
                }
                cell.isToday -> {
                    holder.itemView.setBackgroundColor(primaryContainer)
                    holder.tvDay.setTextColor(primary)
                    holder.tvHijri.setTextColor(primary)
                }
                else -> {
                    holder.itemView.setBackgroundColor(0)
                    holder.tvDay.setTextColor(
                        resolveColor(com.google.android.material.R.attr.colorOnSurface)
                    )
                    holder.tvHijri.setTextColor(
                        resolveColor(com.google.android.material.R.attr.colorOnSurfaceVariant)
                    )
                }
            }
            holder.itemView.setOnClickListener { onTap(cell) }
        }

        override fun getItemCount() = cells.size

        private fun resolveColor(attr: Int): Int {
            val tv = android.util.TypedValue()
            theme.resolveAttribute(attr, tv, true)
            return tv.data
        }
    }
}
