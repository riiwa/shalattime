package riiwa.shalattime.app

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.snackbar.Snackbar
import riiwa.shalattime.app.data.DayTimes
import riiwa.shalattime.app.data.Prayer
import riiwa.shalattime.app.data.PrayerTime
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.engine.HijriDate
import riiwa.shalattime.app.location.Geocoder
import riiwa.shalattime.app.location.LocationResolver
import riiwa.shalattime.app.location.ResolvedLocation
import riiwa.shalattime.app.notification.BatteryHelper
import riiwa.shalattime.app.online.AladhanClient
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class MainActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs
    private lateinit var tvLocation: TextView
    private lateinit var tvLocationNote: TextView
    private lateinit var tvHijri: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvNextName: TextView
    private lateinit var tvNextTime: TextView
    private lateinit var tvNextCountdown: TextView
    private lateinit var rvPrayers: RecyclerView
    private val handler = Handler(Looper.getMainLooper())
    private var prayerTimes = listOf<PrayerTime>()
    private var dayTimes: DayTimes? = null
    private var onlineHijri: HijriDate.Hijri? = null
    private var location: ResolvedLocation? = null
    private var onlineFetchRunning = false
    private var appliedPreset = ""
    private var appliedMode = ""
    private var appliedTextSize = ""

    companion object {
        private const val REQ_LOCATION = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView)
            .isAppearanceLightStatusBars = !ThemeHelper.isNight(this)

        prefs = Prefs(this)
        appliedPreset = prefs.themePreset
        appliedMode = prefs.themeMode
        appliedTextSize = prefs.textSize

        tvLocation = findViewById(R.id.tvLocation)
        tvLocationNote = findViewById(R.id.tvLocationNote)
        tvHijri = findViewById(R.id.tvHijri)
        tvDate = findViewById(R.id.tvDate)
        tvNextName = findViewById(R.id.tvNextName)
        tvNextTime = findViewById(R.id.tvNextTime)
        tvNextCountdown = findViewById(R.id.tvNextCountdown)
        rvPrayers = findViewById(R.id.rvPrayers)
        rvPrayers.layoutManager = LinearLayoutManager(this)

        findViewById<View>(R.id.btnQibla).setOnClickListener {
            startActivity(Intent(this, QiblaActivity::class.java))
        }
        findViewById<View>(R.id.btnCalendar).setOnClickListener {
            startActivity(Intent(this, CalendarActivity::class.java))
        }
        findViewById<View>(R.id.btnTasbih).setOnClickListener {
            startActivity(Intent(this, TasbihActivity::class.java))
        }
        findViewById<View>(R.id.btnDuas).setOnClickListener {
            startActivity(Intent(this, DuasActivity::class.java))
        }
        findViewById<View>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.btnMore).setOnClickListener {
            startActivity(Intent(this, MoreActivity::class.java))
        }
        findViewById<View>(R.id.btnShare).setOnClickListener { shareDay() }
        // Tap the location → Settings (city picker); tap the countdown →
        // a Snackbar with the next prayer + countdown (original ClockFragment).
        tvLocation.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        tvNextCountdown.setOnClickListener {
            if (prayerTimes.isEmpty()) return@setOnClickListener
            val next = prayerTimes[dayTimes?.nextIndex() ?: 0]
            Snackbar.make(
                findViewById(android.R.id.content),
                "${getPrayerName(next.prayer)} ${formatCountdownHMS(next.time - System.currentTimeMillis())}",
                Snackbar.LENGTH_SHORT
            ).show()
        }

        updatePrayerTimes()
        maybeAskLocationPermission()
        maybeAskBatteryExemption()
        scheduleUpdates()
    }

    override fun onResume() {
        super.onResume()
        // Theme/text-size changes in Settings need a recreate to take effect.
        if (prefs.themePreset != appliedPreset || prefs.themeMode != appliedMode ||
            prefs.textSize != appliedTextSize
        ) {
            recreate()
            return
        }
        updatePrayerTimes()
        maybeAskLocationPermission()
    }

    private fun updatePrayerTimes() {
        val loc = LocationResolver.resolveSync(this, prefs)
        location = loc

        tvLocation.text = loc.label
        when (loc.fallbackReason) {
            "gps_unavailable" -> {
                tvLocationNote.visibility = View.VISIBLE
                tvLocationNote.text = getString(R.string.gps_unavailable, loc.label)
            }
            "permission_denied" -> {
                tvLocationNote.visibility = View.VISIBLE
                tvLocationNote.text = getString(R.string.location_permission_off, loc.label)
            }
            else -> tvLocationNote.visibility = View.GONE
        }

        val today = Calendar.getInstance(TimeZone.getTimeZone(loc.tzId))
        val dateFmt = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone(loc.tzId)
        }
        tvDate.text = dateFmt.format(Date())

        // Offline engine first: the list is never empty, even with no network.
        val offline = DayTimes.offline(prefs, loc.lat, loc.lon, loc.tzId, today)
        onlineHijri = null
        showTimes(offline)
        updateHijri(offline)

        if (prefs.onlineTimes) fetchOnline(loc, today)
        Geocoder.reverseAndCache(this, prefs, loc.lat, loc.lon) { place ->
            runOnUiThread {
                if (place != null && location?.lat == loc.lat && location?.lon == loc.lon) {
                    tvLocation.text = place.label
                }
            }
        }
    }

    private fun showTimes(times: DayTimes) {
        dayTimes = times
        prayerTimes = times.list()
        rvPrayers.adapter = PrayerAdapter(prayerTimes, times.nextIndex(), location?.tzId ?: "Asia/Jakarta")
        updateHero()
    }

    private fun updateHero() {
        if (prayerTimes.isEmpty()) return
        val next = prayerTimes[dayTimes?.nextIndex() ?: 0]
        tvNextName.text = getPrayerName(next.prayer)
        val tzId = location?.tzId ?: "Asia/Jakarta"
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone(tzId)
        }
        tvNextTime.text = fmt.format(Date(next.time))
        tvNextCountdown.text = formatCountdownHMS(next.time - System.currentTimeMillis())
    }

    private fun updateHijri(times: DayTimes) {
        val loc = location ?: return
        val indonesian = Locale.getDefault().language.let { it == "in" || it == "id" }
        tvHijri.text = HijriDate.displayHijri(
            System.currentTimeMillis(), loc.tzId, times.maghrib,
            prefs.hijriShift, onlineHijri, indonesian
        )
    }

    private fun fetchOnline(loc: ResolvedLocation, today: Calendar) {
        if (onlineFetchRunning) return
        onlineFetchRunning = true
        Thread {
            val methodId = if (!prefs.methodExplicit && prefs.detectedMethodId != 0) {
                prefs.detectedMethodId
            } else 20
            val res = AladhanClient.fetch(loc.lat, loc.lon, today, loc.tzId, methodId)
            runOnUiThread {
                onlineFetchRunning = false
                if (res == null) return@runOnUiThread // silent offline fallback
                var fajr = res.fajr
                var isha = res.isha
                if (prefs.methodPreset == "sihat" || prefs.methodPreset == "custom") {
                    // Aladhan ignores custom angles (method 99 always returns
                    // 15°/15°), so apply the offline-engine delta between
                    // the user's angles and Kemenag on top of method 20.
                    val user = DayTimes.offline(prefs, loc.lat, loc.lon, loc.tzId, today)
                    val base = DayTimes.kemenagBase(loc.lat, loc.lon, loc.tzId, today)
                    fajr += (user.fajr - base.fajr)
                    isha += (user.isha - base.isha)
                }
                val online = DayTimes(
                    fajr = fajr, sunrise = res.sunrise,
                    duha = res.sunrise + prefs.duhaOffsetMin * 60_000L,
                    dhuhr = res.dhuhr, asr = res.asr, maghrib = res.maghrib, isha = isha,
                    isFriday = today.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
                )
                val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone(loc.tzId)
                }.format(today.time)
                prefs.cachedOnlineDay = dayKey
                prefs.cachedFajr = fajr
                prefs.cachedSunrise = res.sunrise
                prefs.cachedDhuhr = res.dhuhr
                prefs.cachedAsr = res.asr
                prefs.cachedMaghrib = res.maghrib
                prefs.cachedIsha = isha
                prefs.cachedHijriDay = res.hijriDay
                prefs.cachedHijriMonth = res.hijriMonth
                prefs.cachedHijriYear = res.hijriYear
                onlineHijri = HijriDate.Hijri(res.hijriYear, res.hijriMonth, res.hijriDay)
                showTimes(online)
                updateHijri(online)
            }
        }.start()
    }

    private fun maybeAskLocationPermission() {
        if (!prefs.autoLocation) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        ) return
        if (prefs.locationPermissionAsked) return
        // Mark asked BEFORE showing: onCreate and onResume both call this,
        // and the second call would otherwise stack a duplicate dialog.
        prefs.locationPermissionAsked = true
        AlertDialog.Builder(this)
            .setTitle(R.string.location_permission_title)
            .setMessage(R.string.location_permission_rationale)
            .setPositiveButton(R.string.allow) { _, _ ->
                ActivityCompat.requestPermissions(
                    this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), REQ_LOCATION
                )
            }
            .setNegativeButton(R.string.not_now) { _, _ -> }
            .setCancelable(false)
            .show()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_LOCATION &&
            grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            updatePrayerTimes()
        }
        // Denied: fall back to the manual city quietly, no nagging loop.
    }

    private fun maybeAskBatteryExemption() {
        if (prefs.batteryAsked) return
        prefs.batteryAsked = true
        if (BatteryHelper.isExempt(this)) return
        AlertDialog.Builder(this)
            .setTitle(R.string.battery_title)
            .setMessage(R.string.battery_rationale)
            .setPositiveButton(R.string.allow) { _, _ ->
                BatteryHelper.requestExemption(this)
            }
            .setNegativeButton(R.string.not_now, null)
            .show()
    }

    private fun scheduleUpdates() {
        handler.postDelayed(object : Runnable {
            override fun run() {
                updateHero()
                rvPrayers.adapter?.notifyDataSetChanged()
                handler.postDelayed(this, 1000)
            }
        }, 1000)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }

    /** Share today's times as text (original ShareUtils, full-day share). */
    private fun shareDay() {
        if (prayerTimes.isEmpty()) return
        val tzId = location?.tzId ?: "Asia/Jakarta"
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone(tzId)
        }
        val rows = prayerTimes.map { getPrayerName(it.prayer) to fmt.format(Date(it.time)) }
        val title = getString(R.string.share_day_title, location?.label ?: "")
        ShareHelper.shareText(
            this,
            ShareHelper.dayText(title, tvHijri.text.toString(), location?.label ?: "", rows)
        )
    }

    private fun getPrayerName(prayer: Prayer): String = when (prayer) {
        Prayer.IMSAK -> getString(R.string.prayer_imsak)
        Prayer.FAJR -> getString(R.string.prayer_fajr)
        Prayer.SUNRISE -> getString(R.string.prayer_sunrise)
        Prayer.DUHA -> getString(R.string.prayer_duha)
        Prayer.DHUHR -> getString(R.string.prayer_dhuhr)
        Prayer.JUMUAH -> getString(R.string.prayer_jumuah)
        Prayer.ASR -> getString(R.string.prayer_asr)
        Prayer.MAGHRIB -> getString(R.string.prayer_maghrib)
        Prayer.ISHA -> getString(R.string.prayer_isha)
    }

    private fun formatCountdownHMS(ms: Long): String {
        if (ms < 0) return getString(R.string.past)
        val totalSeconds = ms / 1000
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return "%02d:%02d:%02d".format(h, m, s)
    }

    inner class PrayerAdapter(
        private val prayers: List<PrayerTime>,
        private var nextIndex: Int,
        tzId: String
    ) : RecyclerView.Adapter<PrayerAdapter.ViewHolder>() {

        private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone(tzId)
        }
        private val colorPrimary = resolveThemeColor(com.google.android.material.R.attr.colorPrimary)
        private val colorOnSurface = resolveThemeColor(com.google.android.material.R.attr.colorOnSurface)
        private val colorPrimaryContainer =
            resolveThemeColor(com.google.android.material.R.attr.colorPrimaryContainer)
        private val colorSurface = resolveThemeColor(com.google.android.material.R.attr.colorSurface)
        private val textSizes = when (prefs.textSize) {
            "small" -> Triple(15f, 15f, 12f)
            "large" -> Triple(21f, 21f, 16f)
            else -> Triple(18f, 18f, 14f)
        }
        private val nameSize = textSizes.first
        private val timeSize = textSizes.second
        private val countSize = textSizes.third

        private fun resolveThemeColor(attr: Int): Int {
            val tv = TypedValue()
            theme.resolveAttribute(attr, tv, true)
            return tv.data
        }

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val card: MaterialCardView = view as MaterialCardView
            val name: TextView = view.findViewById(R.id.tvPrayerName)
            val time: TextView = view.findViewById(R.id.tvPrayerTime)
            val countdown: TextView = view.findViewById(R.id.tvCountdown)
            val tags: TextView = view.findViewById(R.id.tvTags)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            return ViewHolder(
                LayoutInflater.from(parent.context).inflate(R.layout.item_prayer, parent, false)
            )
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = prayers[position]
            holder.name.text = getPrayerName(item.prayer)
            holder.time.text = timeFormat.format(Date(item.time))
            holder.name.setTextSize(TypedValue.COMPLEX_UNIT_SP, nameSize)
            holder.time.setTextSize(TypedValue.COMPLEX_UNIT_SP, timeSize)
            holder.countdown.setTextSize(TypedValue.COMPLEX_UNIT_SP, countSize)

            val now = System.currentTimeMillis()
            nextIndex = dayTimes?.nextIndex(now) ?: 0

            // Per-prayer tags (original show_tag): only the five
            // alarmable prayers have alert/azan/silent settings.
            val alarmable = item.prayer in listOf(
                Prayer.FAJR, Prayer.DHUHR, Prayer.JUMUAH,
                Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA
            )
            if (alarmable) {
                val parts = mutableListOf<String>()
                if (prefs.effectiveAlertEnabled(item.prayer)) parts.add("Alert")
                if (prefs.effectiveAutoAzan(item.prayer)) parts.add("Azan")
                if (prefs.effectiveAutoSilent(item.prayer)) parts.add("Silent")
                if (parts.isNotEmpty()) {
                    holder.tags.visibility = View.VISIBLE
                    holder.tags.text = parts.joinToString(" · ")
                } else {
                    holder.tags.visibility = View.GONE
                }
            } else {
                holder.tags.visibility = View.GONE
            }

            // Tap a row → per-prayer settings (original PrayerPrefFragment).
            holder.card.setOnClickListener {
                startActivity(
                    Intent(this@MainActivity, PrayerSettingsActivity::class.java).apply {
                        putExtra("prayer", item.prayer.name)
                    }
                )
            }

            if (position == nextIndex) {
                holder.name.setTextColor(colorPrimary)
                holder.time.setTextColor(colorPrimary)
                holder.card.setCardBackgroundColor(colorPrimaryContainer)
                holder.countdown.visibility = View.VISIBLE
                holder.countdown.text = getString(
                    R.string.time_until, formatCountdownHM(item.time - now)
                )
            } else {
                holder.name.setTextColor(colorOnSurface)
                holder.time.setTextColor(colorOnSurface)
                holder.card.setCardBackgroundColor(colorSurface)
                holder.countdown.visibility = View.GONE
            }
        }

        override fun getItemCount() = prayers.size

        private fun formatCountdownHM(ms: Long): String {
            if (ms < 0) return getString(R.string.past)
            val hours = ms / 3600000
            val minutes = (ms % 3600000) / 60000
            return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
        }
    }
}
