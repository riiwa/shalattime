package riiwa.shalattime.app

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import riiwa.shalattime.app.data.Prayer
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.notification.PrayerAlarmManager

/**
 * Per-prayer settings (0.0.3, port of the original PrayerPrefFragment).
 * Opened by tapping a prayer row on the main screen: time offset,
 * alert on/off + minutes before, auto-silent on/off + duration, azan
 * on/off + sound, and "use defaults" (the global defaults in Settings).
 * Every change reschedules the alarms immediately.
 */
class PrayerSettingsActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs
    private var prayer: Prayer = Prayer.FAJR

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_prayer_settings)
        prefs = Prefs(this)
        prayer = try {
            Prayer.valueOf(intent.getStringExtra("prayer") ?: "FAJR")
        } catch (e: Exception) {
            Prayer.FAJR
        }
        findViewById<TextView>(R.id.tvPrayerSettingsTitle).text =
            getString(R.string.prayer_settings_title) + " — " + prayerName(prayer)

        val cbDefaults = findViewById<CheckBox>(R.id.cbUseDefaults)
        val cbAlert = findViewById<CheckBox>(R.id.cbAlert)
        val cbSilent = findViewById<CheckBox>(R.id.cbAutoSilent)
        val cbAzan = findViewById<CheckBox>(R.id.cbAutoAzan)
        val btnSound = findViewById<Button>(R.id.btnSound)

        // Duha has no offset of its own (it is sunrise + duhaOffsetMin).
        findViewById<View>(R.id.rowOffset).visibility =
            if (prayer == Prayer.DUHA) View.GONE else View.VISIBLE

        fun sync() {
            val useDefaults = prefs.prayerUseDefaults(prayer)
            cbDefaults.isChecked = useDefaults
            val enabled = !useDefaults
            cbAlert.isEnabled = enabled
            cbSilent.isEnabled = enabled
            cbAzan.isEnabled = enabled
            btnSound.isEnabled = enabled
            for (id in listOf(
                R.id.rowAlertMinutes, R.id.rowSilentDuration, R.id.btnOffsetMinus,
                R.id.btnOffsetPlus, R.id.btnAlertMinus, R.id.btnAlertPlus,
                R.id.btnSilentMinus, R.id.btnSilentPlus
            )) findViewById<View>(id).isEnabled = enabled
            cbAlert.isChecked = prefs.effectiveAlertEnabled(prayer)
            cbSilent.isChecked = prefs.effectiveAutoSilent(prayer)
            cbAzan.isChecked = prefs.effectiveAutoAzan(prayer)
            findViewById<TextView>(R.id.tvOffsetValue).text =
                getString(R.string.prayer_offset_value, prefs.prayerOffset(prayer))
            findViewById<TextView>(R.id.tvAlertValue).text =
                getString(R.string.alert_minutes_value, prefs.effectiveAlertMinutes(prayer))
            findViewById<TextView>(R.id.tvSilentValue).text =
                getString(R.string.silent_duration_value, prefs.effectiveSilentDuration(prayer))
            btnSound.text = soundLabel(prefs.alarmSound(prayer))
        }
        sync()

        cbDefaults.setOnCheckedChangeListener { _, v ->
            prefs.setPrayerUseDefaults(prayer, v)
            sync()
            PrayerAlarmManager.scheduleAllAlarms(this)
        }
        fun stepper(minusId: Int, plusId: Int, get: () -> Int, set: (Int) -> Unit, min: Int, max: Int, step: Int = 1) {
            findViewById<Button>(minusId).setOnClickListener {
                set((get() - step).coerceAtLeast(min)); sync()
                PrayerAlarmManager.scheduleAllAlarms(this)
            }
            findViewById<Button>(plusId).setOnClickListener {
                set((get() + step).coerceAtMost(max)); sync()
                PrayerAlarmManager.scheduleAllAlarms(this)
            }
        }
        stepper(R.id.btnOffsetMinus, R.id.btnOffsetPlus,
            { prefs.prayerOffset(prayer) }, { prefs.setPrayerOffset(prayer, it) }, -60, 60)
        stepper(R.id.btnAlertMinus, R.id.btnAlertPlus,
            { prefs.prayerAlertMinutes(prayer) }, { prefs.setPrayerAlertMinutes(prayer, it) }, 0, 60, 5)
        stepper(R.id.btnSilentMinus, R.id.btnSilentPlus,
            { prefs.prayerSilentDuration(prayer) }, { prefs.setPrayerSilentDuration(prayer, it) }, 5, 120, 5)
        cbAlert.setOnCheckedChangeListener { _, v ->
            prefs.setPrayerAlertEnabled(prayer, v)
            PrayerAlarmManager.scheduleAllAlarms(this)
        }
        cbSilent.setOnCheckedChangeListener { _, v ->
            prefs.setPrayerAutoSilent(prayer, v)
            PrayerAlarmManager.scheduleAllAlarms(this)
        }
        cbAzan.setOnCheckedChangeListener { _, v ->
            prefs.setPrayerAutoAzan(prayer, v)
            PrayerAlarmManager.scheduleAllAlarms(this)
        }
        btnSound.setOnClickListener {
            val options = arrayOf(
                getString(R.string.sound_default),
                getString(R.string.sound_adhan),
                getString(R.string.sound_silent)
            )
            val values = arrayOf("default", "adhan", "silent")
            val current = values.indexOf(prefs.alarmSound(prayer))
            AlertDialog.Builder(this)
                .setTitle(prayerName(prayer))
                .setSingleChoiceItems(options, current) { dialog, which ->
                    prefs.setAlarmSound(prayer, values[which])
                    btnSound.text = options[which]
                    dialog.dismiss()
                }
                .show()
        }
    }

    private fun soundLabel(sound: String): String = when (sound) {
        "adhan" -> getString(R.string.sound_adhan)
        "silent" -> getString(R.string.sound_silent)
        else -> getString(R.string.sound_default)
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
