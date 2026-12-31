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
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.snackbar.Snackbar
import riiwa.shalattime.app.data.CalculationMethods
import riiwa.shalattime.app.data.DayTimes
import riiwa.shalattime.app.data.Prayer
import riiwa.shalattime.app.data.PrayerTime
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.data.TimetableFile
import riiwa.shalattime.app.engine.HijriDate
import riiwa.shalattime.app.location.Geocoder
import riiwa.shalattime.app.location.LocationResolver
import riiwa.shalattime.app.location.ResolvedLocation
import riiwa.shalattime.app.notification.BatteryHelper
import riiwa.shalattime.app.notification.PrayerAlarmManager
import riiwa.shalattime.app.online.AladhanClient
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class MainActivity : BaseActivity() {
    private lateinit var prefs: Prefs
    private lateinit var tvLocation: TextView
    private lateinit var tvLocationNote: TextView
    private lateinit var tvOnlineError: TextView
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
    /** Fresh GPS fix requested once per launch (0.0.5) — onResume must
     * not re-request on every return from another screen. */
    private var freshLocationRequested = false
    private var fixState = LocationResolver.FixState.IDLE
    private var appliedPreset = ""
    private var appliedMode = ""
    private var appliedTextSize = ""
    private var appliedUiFont = ""
    private var appliedAccent = -1
    private var appliedLanguage = ""
    /** The location-permission rationale dialog is showing — 0.0.6
     * guard: onCreate used to stack two of them (maybeAsk... and the
     * silent launch refresh both called askLocationPermissionNow). */
    private var permissionRationaleShowing = false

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
        appliedUiFont = AppFonts.uiFontOrDefault(prefs.uiFont)
        appliedAccent = prefs.customAccentArgb
        appliedLanguage = prefs.appLanguage
        FontManager.applyUiFont(findViewById(android.R.id.content), prefs)

        tvLocation = findViewById(R.id.tvLocation)
        tvLocationNote = findViewById(R.id.tvLocationNote)
        tvOnlineError = findViewById(R.id.tvOnlineError)
        tvOnlineError.setOnClickListener {
            // Tap the error to retry the online fetch.
            val loc = location
            if (loc != null && prefs.onlineTimes) fetchOnline(loc, Calendar.getInstance(TimeZone.getTimeZone(loc.tzId)))
        }
        tvHijri = findViewById(R.id.tvHijri)
        tvDate = findViewById(R.id.tvDate)
        tvNextName = findViewById(R.id.tvNextName)
        tvNextTime = findViewById(R.id.tvNextTime)
        tvNextCountdown = findViewById(R.id.tvNextCountdown)
        // Custom accent (0.0.5): tint the hero card + next-prayer text
        // with the picked color; without one the theme container stays.
        if (prefs.customAccentArgb != -1) {
            val accent = ThemeHelper.accentColor(this, prefs)
            findViewById<MaterialCardView>(R.id.heroCard)
                .setCardBackgroundColor(ThemeHelper.lighten(accent, 0.88f))
            val dark = ThemeHelper.darken(accent, 0.35f)
            tvNextName.setTextColor(dark)
            tvNextTime.setTextColor(dark)
            tvNextCountdown.setTextColor(dark)
            tvLocation.setTextColor(dark)
            tvLocationNote.setTextColor(dark)
        }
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
        // Refresh location on demand (0.0.5): ask for a fresh GPS fix,
        // show "updating…" while waiting, fall back with a reason.
        findViewById<View>(R.id.btnRefreshLocation).setOnClickListener {
            refreshLocation()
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
        // Refresh on launch, once (0.0.5): a fresh GPS fix when auto
        // location is on and permission is already granted.
        if (!freshLocationRequested) {
            freshLocationRequested = true
            refreshLocation(silent = true)
        }
        // Post the ongoing notification + arm its refresh on launch
        // (0.0.6): before this, nothing posted it until the user
        // visited Settings, rebooted, or placed a home-screen widget
        // — a fresh install showed no notification at all. The refresh
        // itself is event-driven (0.0.7): one exact alarm at the next
        // fard transition, no periodic work.
        riiwa.shalattime.app.widget.WidgetRefresh.updateAll(this)
        // Apply the custom app accent to the nav buttons (0.0.6).
        applyAppAccent()
        scheduleUpdates()
    }

    /**
     * Ask for one fresh GPS fix (0.0.5). Shows "Updating location…"
     * while waiting; on a fix, times recompute for the new position;
     * on failure the note says why and the previous location stays.
     * Silent mode (launch) only runs when permission is already
     * granted and never shows the "updating" note on its own — and
     * never prompts (0.0.6: the silent launch refresh used to stack
     * a second permission-rationale dialog on top of the one from
     * maybeAskLocationPermission).
     *
     * The request always triggers a real new fix attempt (0.0.6):
     * no early return when a previous request is still pending — the
     * newest request wins via LocationResolver's done flag.
     */
    private fun refreshLocation(silent: Boolean = false) {
        if (!prefs.autoLocation) {
            if (!silent) {
                Snackbar.make(
                    findViewById(android.R.id.content),
                    R.string.refresh_location_manual, Snackbar.LENGTH_SHORT
                ).show()
            }
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            if (silent) return
            // Permanently denied ("Don't ask again"): the system
            // request silently no-ops, so say so and offer Settings
            // instead of showing a rationale dialog that goes nowhere.
            if (prefs.locationPermissionAsked &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    this, Manifest.permission.ACCESS_FINE_LOCATION
                )
            ) {
                Snackbar.make(
                    findViewById(android.R.id.content),
                    R.string.location_permission_denied_permanent, Snackbar.LENGTH_LONG
                ).setAction(R.string.open_settings) {
                    startActivity(
                        Intent(
                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.fromParts("package", packageName, null)
                        )
                    )
                }.show()
                return
            }
            // Refresh is an explicit user action, so ask for the
            // permission now even if it was asked (and declined) before
            // — the guarded maybeAsk... only asks once per install.
            askLocationPermissionNow()
            return
        }
        fixState = LocationResolver.fixTransition(fixState, LocationResolver.FixEvent.START)
        if (!silent) {
            tvLocationNote.visibility = View.VISIBLE
            tvLocationNote.text = getString(R.string.updating_location)
        }
        LocationResolver.requestFreshLocation(this, prefs) { fix, reason ->
            runOnUiThread {
                if (fix != null) {
                    fixState = LocationResolver.fixTransition(
                        fixState, LocationResolver.FixEvent.FIX_ARRIVED
                    )
                    updatePrayerTimes()
                } else if (!silent) {
                    val event = when (reason) {
                        "gps_disabled" -> LocationResolver.FixEvent.PROVIDERS_OFF
                        "permission_denied" -> LocationResolver.FixEvent.PERMISSION_DENIED
                        else -> LocationResolver.FixEvent.NO_FIX
                    }
                    fixState = LocationResolver.fixTransition(fixState, event)
                    tvLocationNote.visibility = View.VISIBLE
                    tvLocationNote.text = getString(R.string.location_refresh_failed, reason)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Theme/text-size/font/accent changes in Settings need a
        // recreate to take effect.
        if (prefs.themePreset != appliedPreset || prefs.themeMode != appliedMode ||
            prefs.textSize != appliedTextSize ||
            AppFonts.uiFontOrDefault(prefs.uiFont) != appliedUiFont ||
            prefs.customAccentArgb != appliedAccent ||
            prefs.appLanguage != appliedLanguage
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
        val offline = DayTimes.offline(prefs, loc.lat, loc.lon, loc.tzId, today, TimetableFile.load(this))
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
        val indonesian = AppLocale.effectiveCode(prefs.appLanguage) == "id"
        tvHijri.text = HijriDate.displayHijri(
            System.currentTimeMillis(), loc.tzId, times.maghrib,
            prefs.hijriShift, onlineHijri, indonesian, prefs.hijriRolloverMaghrib
        )
    }

    private fun fetchOnline(loc: ResolvedLocation, today: Calendar) {
        if (onlineFetchRunning) return
        onlineFetchRunning = true
        Thread {
            // Auto-detected method (by country) only while the user
            // has never picked one themselves; otherwise the table id
            // for the chosen preset (0.0.5: MWL/ISNA/Egypt/Karachi/MUIS
            // added alongside Kemenag/Sihat/Custom).
            val method = CalculationMethods.forKey(prefs.methodPreset)
            val methodId = if (!prefs.methodExplicit && prefs.detectedMethodId != 0) {
                prefs.detectedMethodId
            } else method.aladhanId
            val result = AladhanClient.fetchResult(loc.lat, loc.lon, today, loc.tzId, methodId)
            runOnUiThread {
                onlineFetchRunning = false
                val res = when (result) {
                    is riiwa.shalattime.app.online.NetworkResult.Success -> {
                        tvOnlineError.visibility = View.GONE
                        result.value
                    }
                    is riiwa.shalattime.app.online.NetworkResult.Failure -> {
                        // 0.0.5: no more silent fallback — the offline
                        // times stay on screen, and the error says why
                        // with a tap-to-retry. The offline fallback
                        // itself still works (showTimes(offline) ran
                        // before this fetch).
                        tvOnlineError.visibility = View.VISIBLE
                        tvOnlineError.text = getString(
                            R.string.online_times_failed,
                            riiwa.shalattime.app.online.reasonLabel(result.reason)
                        )
                        return@runOnUiThread
                    }
                }
                var fajr = res.fajr
                var isha = res.isha
                if (CalculationMethods.usesOfflineDelta(prefs.methodPreset)) {
                    // Aladhan ignores custom angles (method 99 always returns
                    // 15°/15°), so apply the offline-engine delta between
                    // the user's angles and Kemenag on top of method 20.
                    val user = DayTimes.offline(prefs, loc.lat, loc.lon, loc.tzId, today, TimetableFile.load(this))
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
        askLocationPermissionNow()
    }

    /** Show the location-permission rationale dialog, unconditionally
     * (used by the on-demand refresh as well as the once-per-install
     * ask). Marks asked BEFORE showing so a double call cannot stack
     * a duplicate dialog — and no-ops while one is already showing
     * (0.0.6: onCreate called this twice, stacking two dialogs). */
    private fun askLocationPermissionNow() {
        if (permissionRationaleShowing) return
        // Mark asked BEFORE showing: onCreate and onResume both call this,
        // and the second call would otherwise stack a duplicate dialog.
        prefs.locationPermissionAsked = true
        permissionRationaleShowing = true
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
            .setOnDismissListener { permissionRationaleShowing = false }
            .show()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_LOCATION &&
            grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            // Granted: fetch a real fresh fix now (0.0.6) — before
            // this, granting only recomputed times from the stale
            // last-known fix (or fell back to the manual city with a
            // "GPS unavailable" note) until the next launch.
            refreshLocation()
        }
        // Denied: fall back to the manual city quietly, no nagging loop.
    }

    /** Tint the nav buttons with the custom app accent (0.0.6) — the
     * hero + next-prayer + current-prayer highlight already read it
     * in onCreate / the adapter; the outlined buttons need an explicit
     * stroke + text tint because the theme preset still owns their
     * default color. */
    private fun applyAppAccent() {
        if (prefs.customAccentArgb == -1) return
        val accent = ThemeHelper.accentColor(this, prefs)
        for (id in listOf(
            R.id.btnQibla, R.id.btnCalendar, R.id.btnTasbih, R.id.btnDuas,
            R.id.btnShare
        )) {
            ThemeHelper.tintOutlinedButton(findViewById(id), accent)
        }
        // Settings/More are filled buttons (no outlined style): tint
        // the fill, not just the text — otherwise they keep the preset
        // green fill with accent text on top.
        for (id in listOf(R.id.btnSettings, R.id.btnMore)) {
            ThemeHelper.tintFilledButton(findViewById(id), accent)
        }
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
        private val colorPrimary = if (prefs.customAccentArgb != -1) {
            ThemeHelper.accentColor(this@MainActivity, prefs)
        } else {
            resolveThemeColor(com.google.android.material.R.attr.colorPrimary)
        }
        private val colorOnSurface = resolveThemeColor(com.google.android.material.R.attr.colorOnSurface)
        private val colorPrimaryContainer = if (prefs.customAccentArgb != -1) {
            ThemeHelper.lighten(ThemeHelper.accentColor(this@MainActivity, prefs), 0.85f)
        } else {
            resolveThemeColor(com.google.android.material.R.attr.colorPrimaryContainer)
        }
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
            val bell: android.widget.ImageButton = view.findViewById(R.id.ivBell)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_prayer, parent, false)
            FontManager.applyUiFont(view, prefs)
            return ViewHolder(view)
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

            // Alert bell (0.0.7, like the original's Clock tab): its own
            // tap target, separate from the row tap. State = the same
            // effectiveAlertEnabled the per-prayer screen and the
            // "Alert notification" dialog read (single source of truth).
            // Tapping flips that same store: the default set when this
            // prayer uses defaults, its own stored toggle otherwise —
            // then the alarms are rescheduled and the row rebinds (the
            // "Alert" tag above follows the bell). Jumuah flips the
            // JUMUAH entry, exactly like the dialog's Jumat checkbox.
            if (alarmable) {
                val alertOn = prefs.effectiveAlertEnabled(item.prayer)
                holder.bell.visibility = View.VISIBLE
                holder.bell.setColorFilter(
                    if (alertOn) colorPrimary else colorOnSurface
                )
                holder.bell.alpha = if (alertOn) 1f else 0.4f
                holder.bell.contentDescription = getString(
                    if (alertOn) R.string.alert_on else R.string.alert_off
                )
                holder.bell.setOnClickListener {
                    if (prefs.prayerUseDefaults(item.prayer)) {
                        val set = prefs.defaultAlertSet.toMutableSet()
                        if (item.prayer in set) set.remove(item.prayer)
                        else set.add(item.prayer)
                        prefs.defaultAlertSet = set
                    } else {
                        prefs.setPrayerAlertEnabled(
                            item.prayer, !prefs.prayerAlertEnabled(item.prayer)
                        )
                    }
                    PrayerAlarmManager.scheduleAllAlarms(this@MainActivity)
                    notifyItemChanged(position)
                }
            } else {
                holder.bell.visibility = View.GONE
                holder.bell.setOnClickListener(null)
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
