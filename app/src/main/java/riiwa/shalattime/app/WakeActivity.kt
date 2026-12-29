package riiwa.shalattime.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import riiwa.shalattime.app.data.DayTimes
import riiwa.shalattime.app.data.Prayer
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.data.TimetableFile
import riiwa.shalattime.app.location.LocationResolver
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Wake / prayer-tap popup (0.0.3, port of the original WidgetActivity).
 *
 * Shown full-screen when a prayer alarm fires and when a strip-widget
 * cell is tapped: prayer name, its time (or a countdown when it is still
 * ahead), and the original's actions — play/stop the azan, silence the
 * phone for the prayer duration (or restore it), nearby mosque (geo
 * intent), qibla, share. No ads (the original showed a banner here for
 * non-premium users; there is nothing to show). Shown on the lock screen.
 */
class WakeActivity : AppCompatActivity() {
    private var player: MediaPlayer? = null
    private var playing = false
    private lateinit var prefs: Prefs
    private var prayer: Prayer = Prayer.FAJR

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        setContentView(R.layout.activity_wake)
        prefs = Prefs(this)
        prayer = try {
            Prayer.valueOf(intent.getStringExtra("prayer") ?: "FAJR")
        } catch (e: Exception) {
            Prayer.FAJR
        }

        val loc = LocationResolver.resolveSync(this, prefs)
        val today = Calendar.getInstance(TimeZone.getTimeZone(loc.tzId))
        val times = DayTimes.offline(prefs, loc.lat, loc.lon, loc.tzId, today, TimetableFile.load(this))
        val entry = times.list().firstOrNull { it.prayer == prayer }
            ?: times.list().firstOrNull { it.prayer == Prayer.DHUHR }!!
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone(loc.tzId)
        }
        val now = System.currentTimeMillis()
        val info = if (entry.time > now) {
            val mins = (entry.time - now) / 60_000
            getString(R.string.time_until, "${mins}m") + " • " + fmt.format(Date(entry.time))
        } else {
            getString(R.string.prayer_time_now) + " • " + fmt.format(Date(entry.time))
        }
        findViewById<TextView>(R.id.tvWakeName).text = prayerName(prayer)
        findViewById<TextView>(R.id.tvWakeInfo).text = info

        val btnAzan = findViewById<Button>(R.id.btnWakeAzan)
        btnAzan.setOnClickListener {
            if (playing) stopAzan() else playAzan()
            btnAzan.text = if (playing) getString(R.string.wake_stop_azan) else getString(R.string.wake_azan)
        }

        val btnSilent = findViewById<Button>(R.id.btnWakeSilent)
        fun syncSilent() {
            btnSilent.text = if (riiwa.shalattime.app.notification.SilentManager.isSilenced(this)) {
                getString(R.string.wake_restore)
            } else {
                getString(R.string.wake_silent, prefs.effectiveSilentDuration(prayer))
            }
        }
        syncSilent()
        btnSilent.setOnClickListener {
            if (riiwa.shalattime.app.notification.SilentManager.isSilenced(this)) {
                riiwa.shalattime.app.notification.SilentManager.restore(this)
            } else {
                riiwa.shalattime.app.notification.SilentManager.setSilent(
                    this, prefs.effectiveSilentDuration(prayer)
                )
            }
            syncSilent()
        }

        findViewById<Button>(R.id.btnWakeMosque).setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?&q=mosque")))
            } catch (e: ActivityNotFoundException) {
                startActivity(Intent(this, MosquesActivity::class.java))
            }
        }
        findViewById<Button>(R.id.btnWakeQibla).setOnClickListener {
            startActivity(Intent(this, QiblaActivity::class.java))
        }
        findViewById<Button>(R.id.btnWakeShare).setOnClickListener {
            val rows = times.list().map { prayerName(it.prayer) to fmt.format(Date(it.time)) }
            val title = getString(R.string.share_day_title, loc.label)
            ShareHelper.shareText(
                this,
                ShareHelper.dayText(title, "", loc.label, rows)
            )
        }
        findViewById<Button>(R.id.btnWakeClose).setOnClickListener { finish() }
    }

    private fun playAzan() {
        stopAzan()
        player = MediaPlayer.create(this, R.raw.adhan)?.apply {
            setOnCompletionListener { playing = false }
            start()
        }
        playing = player != null
    }

    private fun stopAzan() {
        player?.let {
            try {
                if (it.isPlaying) it.stop()
            } catch (e: Exception) {
            }
            it.release()
        }
        player = null
        playing = false
    }

    override fun onDestroy() {
        stopAzan()
        super.onDestroy()
    }

    private fun prayerName(prayer: Prayer): String = when (prayer) {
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
}
