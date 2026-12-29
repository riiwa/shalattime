package riiwa.shalattime.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import com.google.android.material.button.MaterialButton
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.slider.Slider
import riiwa.shalattime.app.data.Prayer
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.location.Cities
import riiwa.shalattime.app.notification.BatteryHelper
import riiwa.shalattime.app.notification.OngoingNotification
import riiwa.shalattime.app.notification.PrayerAlarmReceiver
import riiwa.shalattime.app.notification.SilentManager
import riiwa.shalattime.app.widget.WidgetBackground
import riiwa.shalattime.app.widget.WidgetPreviewActivity
import riiwa.shalattime.app.widget.WidgetRefresh

class SettingsActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        prefs = Prefs(this)

        setupLocation()
        setupMethod()
        setupAsr()
        setupAppearance()
        setupHijri()
        setupOnline()
        setupAlarmSound()
        setupDefaults()
        setupBattery()
        setupNotifWidget()
        setupTestAlert()
        setupWidget()
    }

    override fun onResume() {
        super.onResume()
        updateBatteryStatus()
        updateDndStatus()
        // Theme preset/mode and text size change in Settings (via recreate)
        // also change what the widgets render — push them live without
        // making the user remove and re-add any widget.
        WidgetRefresh.updateAll(this)
    }

    // --- Location ---
    private fun setupLocation() {
        val btnSelectCity = findViewById<Button>(R.id.btnSelectCity)
        val cbAutoLocation = findViewById<CheckBox>(R.id.cbAutoLocation)
        cbAutoLocation.isChecked = prefs.autoLocation
        val cityName = prefs.selectedCity ?: Cities.JAKARTA.name
        val city = Cities.ALL.find { it.name == cityName } ?: Cities.JAKARTA
        btnSelectCity.text = city.name

        btnSelectCity.setOnClickListener {
            val cities = Cities.ALL
            val names = cities.map { it.name }.toTypedArray()
            val current = cities.indexOfFirst { it.name == prefs.selectedCity }
            AlertDialog.Builder(this)
                .setTitle(R.string.select_city)
                .setSingleChoiceItems(names, current) { dialog, which ->
                    prefs.selectedCity = cities[which].name
                    btnSelectCity.text = cities[which].name
                    dialog.dismiss()
                }
                .show()
        }

        cbAutoLocation.setOnCheckedChangeListener { _, isChecked ->
            prefs.autoLocation = isChecked
            if (isChecked) {
                // Re-ask for permission on return to Main, if needed.
                prefs.locationPermissionAsked = false
            }
        }
    }

    // --- Calculation method ---
    private fun setupMethod() {
        val rgMethod = findViewById<RadioGroup>(R.id.rgMethod)
        val sliderFajr = findViewById<Slider>(R.id.sliderFajr)
        val sliderIsha = findViewById<Slider>(R.id.sliderIsha)
        val sliderDuha = findViewById<Slider>(R.id.sliderDuha)
        val tvDuhaOffset = findViewById<TextView>(R.id.tvDuhaOffset)

        sliderFajr.value = prefs.fajrAngle
        sliderIsha.value = prefs.ishaAngle
        sliderDuha.value = prefs.duhaOffsetMin.toFloat()
        tvDuhaOffset.text = getString(R.string.duha_offset_label, prefs.duhaOffsetMin)

        when (prefs.methodPreset) {
            "kemenag" -> findViewById<RadioButton>(R.id.rbKemenag).isChecked = true
            "sihat" -> findViewById<RadioButton>(R.id.rbSihat).isChecked = true
            "custom" -> findViewById<RadioButton>(R.id.rbCustom).isChecked = true
        }

        rgMethod.setOnCheckedChangeListener { _, checkedId ->
            prefs.methodExplicit = true
            when (checkedId) {
                R.id.rbKemenag -> {
                    prefs.methodPreset = "kemenag"
                    prefs.fajrAngle = 20f
                    prefs.ishaAngle = 18f
                    sliderFajr.value = 20f
                    sliderIsha.value = 18f
                }
                R.id.rbSihat -> {
                    prefs.methodPreset = "sihat"
                    prefs.fajrAngle = 18f
                    prefs.ishaAngle = 18f
                    sliderFajr.value = 18f
                    sliderIsha.value = 18f
                }
                R.id.rbCustom -> {
                    prefs.methodPreset = "custom"
                }
            }
        }

        sliderFajr.addOnChangeListener { _, value, _ ->
            prefs.fajrAngle = value
            if (prefs.methodPreset != "custom") {
                prefs.methodPreset = "custom"
                prefs.methodExplicit = true
                findViewById<RadioButton>(R.id.rbCustom).isChecked = true
            }
        }

        sliderIsha.addOnChangeListener { _, value, _ ->
            prefs.ishaAngle = value
            if (prefs.methodPreset != "custom") {
                prefs.methodPreset = "custom"
                prefs.methodExplicit = true
                findViewById<RadioButton>(R.id.rbCustom).isChecked = true
            }
        }

        sliderDuha.addOnChangeListener { _, value, _ ->
            prefs.duhaOffsetMin = value.toInt()
            tvDuhaOffset.text = getString(R.string.duha_offset_label, value.toInt())
        }
    }

    // --- Appearance ---
    private fun setupAppearance() {
        val swatches = listOf(
            R.id.btnSwatchGreen to "green",
            R.id.btnSwatchTeal to "teal",
            R.id.btnSwatchBlue to "blue",
            R.id.btnSwatchAmber to "amber",
            R.id.btnSwatchPurple to "purple",
            R.id.btnSwatchRose to "rose"
        )
        val markSelected = {
            for ((id, key) in swatches) {
                findViewById<Button>(id).text = if (key == prefs.themePreset) "✓" else ""
            }
        }
        markSelected()
        for ((id, key) in swatches) {
            findViewById<Button>(id).setOnClickListener {
                prefs.themePreset = key
                markSelected()
                recreate()
            }
        }

        when (prefs.themeMode) {
            "light" -> findViewById<RadioButton>(R.id.rbModeLight).isChecked = true
            "dark" -> findViewById<RadioButton>(R.id.rbModeDark).isChecked = true
            else -> findViewById<RadioButton>(R.id.rbModeSystem).isChecked = true
        }
        findViewById<RadioGroup>(R.id.rgThemeMode).setOnCheckedChangeListener { _, checkedId ->
            prefs.themeMode = when (checkedId) {
                R.id.rbModeLight -> "light"
                R.id.rbModeDark -> "dark"
                else -> "system"
            }
            recreate()
        }

        when (prefs.textSize) {
            "small" -> findViewById<RadioButton>(R.id.rbSizeSmall).isChecked = true
            "large" -> findViewById<RadioButton>(R.id.rbSizeLarge).isChecked = true
            else -> findViewById<RadioButton>(R.id.rbSizeMedium).isChecked = true
        }
        findViewById<RadioGroup>(R.id.rgTextSize).setOnCheckedChangeListener { _, checkedId ->
            prefs.textSize = when (checkedId) {
                R.id.rbSizeSmall -> "small"
                R.id.rbSizeLarge -> "large"
                else -> "medium"
            }
            recreate()
        }
    }

    // --- Asr juristic school (original CalcActivity: Shafi/Hanafi) ---
    private fun setupAsr() {
        if (prefs.asrJuristic == "hanafi") {
            findViewById<RadioButton>(R.id.rbAsrHanafi).isChecked = true
        } else {
            findViewById<RadioButton>(R.id.rbAsrShafi).isChecked = true
        }
        findViewById<RadioGroup>(R.id.rgAsr).setOnCheckedChangeListener { _, checkedId ->
            prefs.asrJuristic = if (checkedId == R.id.rbAsrHanafi) "hanafi" else "shafi"
        }
    }

    // --- Hijri date ---
    private fun setupHijri() {
        when (prefs.hijriShift) {
            -2 -> findViewById<RadioButton>(R.id.rbShiftMinus2).isChecked = true
            -1 -> findViewById<RadioButton>(R.id.rbShiftMinus).isChecked = true
            1 -> findViewById<RadioButton>(R.id.rbShiftPlus).isChecked = true
            2 -> findViewById<RadioButton>(R.id.rbShiftPlus2).isChecked = true
            else -> findViewById<RadioButton>(R.id.rbShift0).isChecked = true
        }
        findViewById<RadioGroup>(R.id.rgHijriShift).setOnCheckedChangeListener { _, checkedId ->
            prefs.hijriShift = when (checkedId) {
                R.id.rbShiftMinus2 -> -2
                R.id.rbShiftMinus -> -1
                R.id.rbShiftPlus -> 1
                R.id.rbShiftPlus2 -> 2
                else -> 0
            }
        }
    }

    // --- Online prayer times ---
    private fun setupOnline() {
        val cbOnline = findViewById<CheckBox>(R.id.cbOnlineTimes)
        cbOnline.isChecked = prefs.onlineTimes
        cbOnline.setOnCheckedChangeListener { _, isChecked ->
            prefs.onlineTimes = isChecked
        }
    }

    // --- Alarm sound per prayer ---
    private fun setupAlarmSound() {
        val container = findViewById<LinearLayout>(R.id.alarmSoundContainer)
        val prayers = listOf(
            Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA
        )
        for (prayer in prayers) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 8 }
            }
            val label = TextView(this).apply {
                text = prayerName(prayer)
                textSize = 16f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val btn = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = soundLabel(prefs.alarmSound(prayer))
            }
            btn.setOnClickListener {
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
                        btn.text = options[which]
                        dialog.dismiss()
                    }
                    .show()
            }
            row.addView(label)
            row.addView(btn)
            container.addView(row)
        }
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

    private fun soundLabel(sound: String): String = when (sound) {
        "adhan" -> getString(R.string.sound_adhan)
        "silent" -> getString(R.string.sound_silent)
        else -> getString(R.string.sound_default)
    }

    // --- Battery ---
    private fun setupBattery() {
        findViewById<Button>(R.id.btnBattery).setOnClickListener {
            BatteryHelper.requestExemption(this)
        }
        updateBatteryStatus()
    }

    private fun updateBatteryStatus() {
        val tv = findViewById<TextView>(R.id.tvBatteryStatus) ?: return
        tv.text = if (BatteryHelper.isExempt(this)) {
            getString(R.string.battery_exempt)
        } else {
            getString(R.string.battery_not_exempt)
        }
    }

    // --- Widget ---
    private fun setupWidget() {
        val mode = WidgetBackground.resolveMode(
            prefs.widgetBgModeStored, prefs.widgetBg,
            prefs.widgetBgOpacity, prefs.hasWidgetBg
        )
        when (mode) {
            WidgetBackground.MODE_SOLID ->
                findViewById<RadioButton>(R.id.rbWidgetSolid).isChecked = true
            WidgetBackground.MODE_TRANSLUCENT ->
                findViewById<RadioButton>(R.id.rbWidgetTranslucent).isChecked = true
            else ->
                findViewById<RadioButton>(R.id.rbWidgetTransparent).isChecked = true
        }
        findViewById<RadioGroup>(R.id.rgWidgetBg).setOnCheckedChangeListener { _, checkedId ->
            prefs.widgetBgModeStored = when (checkedId) {
                R.id.rbWidgetSolid -> WidgetBackground.MODE_SOLID
                R.id.rbWidgetTranslucent -> WidgetBackground.MODE_TRANSLUCENT
                else -> WidgetBackground.MODE_TRANSPARENT
            }
            WidgetRefresh.updateAll(this)
        }

        val cbSunrise = findViewById<CheckBox>(R.id.cbWidgetSunrise)
        val cbDuha = findViewById<CheckBox>(R.id.cbWidgetDuha)
        val cbHijri = findViewById<CheckBox>(R.id.cbWidgetHijri)
        val cbLocation = findViewById<CheckBox>(R.id.cbWidgetLocation)
        cbSunrise.isChecked = prefs.widgetShowSunrise
        cbDuha.isChecked = prefs.widgetShowDuha
        cbHijri.isChecked = prefs.widgetShowHijri
        cbLocation.isChecked = prefs.widgetShowLocation
        cbSunrise.setOnCheckedChangeListener { _, v -> prefs.widgetShowSunrise = v; WidgetRefresh.updateAll(this) }
        cbDuha.setOnCheckedChangeListener { _, v -> prefs.widgetShowDuha = v; WidgetRefresh.updateAll(this) }
        cbHijri.setOnCheckedChangeListener { _, v -> prefs.widgetShowHijri = v; WidgetRefresh.updateAll(this) }
        cbLocation.setOnCheckedChangeListener { _, v -> prefs.widgetShowLocation = v; WidgetRefresh.updateAll(this) }

        when {
            prefs.widgetClock24 -> findViewById<RadioButton>(R.id.rbClock24).isChecked = true
            else -> findViewById<RadioButton>(R.id.rbClock12).isChecked = true
        }
        findViewById<RadioGroup>(R.id.rgWidgetClock).setOnCheckedChangeListener { _, checkedId ->
            prefs.widgetClock24 = checkedId == R.id.rbClock24
            WidgetRefresh.updateAll(this)
        }

        when (prefs.widgetLabelLang) {
            "id" -> findViewById<RadioButton>(R.id.rbLabelId).isChecked = true
            "en" -> findViewById<RadioButton>(R.id.rbLabelEn).isChecked = true
            else -> findViewById<RadioButton>(R.id.rbLabelSystem).isChecked = true
        }
        findViewById<RadioGroup>(R.id.rgWidgetLabelLang).setOnCheckedChangeListener { _, checkedId ->
            prefs.widgetLabelLang = when (checkedId) {
                R.id.rbLabelId -> "id"
                R.id.rbLabelEn -> "en"
                else -> "system"
            }
            WidgetRefresh.updateAll(this)
        }

        val btnPreview = findViewById<Button>(R.id.btnPreviewWidget)
        btnPreview.setOnClickListener {
            startActivity(Intent(this, WidgetPreviewActivity::class.java))
        }
    }

    // --- Global defaults for per-prayer settings (original PrayerPrefFragment
    // "use defaults" rows) ---
    private fun setupDefaults() {
        fun syncLabels() {
            findViewById<TextView>(R.id.tvDefaultAlertMinutes).text =
                getString(R.string.alert_minutes_value, prefs.defaultAlertMinutes)
            findViewById<TextView>(R.id.tvDefaultSilentDuration).text =
                getString(R.string.silent_duration_value, prefs.defaultSilentDuration)
        }
        syncLabels()
        findViewById<Button>(R.id.btnDefaultAlertMinutes).setOnClickListener {
            val values = intArrayOf(0, 5, 10, 15, 30)
            AlertDialog.Builder(this)
                .setTitle(R.string.default_alert_minutes)
                .setSingleChoiceItems(
                    values.map { getString(R.string.alert_minutes_value, it) }.toTypedArray(),
                    values.indexOf(prefs.defaultAlertMinutes)
                ) { dialog, which ->
                    prefs.defaultAlertMinutes = values[which]
                    syncLabels()
                    dialog.dismiss()
                }
                .show()
        }
        findViewById<Button>(R.id.btnDefaultSilentDuration).setOnClickListener {
            val values = intArrayOf(5, 10, 15, 20, 30, 60)
            AlertDialog.Builder(this)
                .setTitle(R.string.default_silent_duration)
                .setSingleChoiceItems(
                    values.map { getString(R.string.silent_duration_value, it) }.toTypedArray(),
                    values.indexOf(prefs.defaultSilentDuration)
                ) { dialog, which ->
                    prefs.defaultSilentDuration = values[which]
                    syncLabels()
                    dialog.dismiss()
                }
                .show()
        }
        val cbSilent = findViewById<CheckBox>(R.id.cbDefaultAutoSilent)
        val cbAzan = findViewById<CheckBox>(R.id.cbDefaultAutoAzan)
        cbSilent.isChecked = prefs.defaultAutoSilent
        cbAzan.isChecked = prefs.defaultAutoAzan
        cbSilent.setOnCheckedChangeListener { _, v -> prefs.defaultAutoSilent = v }
        cbAzan.setOnCheckedChangeListener { _, v -> prefs.defaultAutoAzan = v }
    }

    // --- Ongoing notification widget (original pref_notify) ---
    private fun setupNotifWidget() {
        val cbToggle = findViewById<CheckBox>(R.id.cbNotifWidget)
        val cbBg = findViewById<CheckBox>(R.id.cbNotifWidgetBg)
        val cbInverse = findViewById<CheckBox>(R.id.cbNotifWidgetInverse)
        val cbLocation = findViewById<CheckBox>(R.id.cbNotifWidgetLocation)
        val cbIcon = findViewById<CheckBox>(R.id.cbNotifWidgetIcon)
        cbToggle.isChecked = prefs.notifWidget
        cbBg.isChecked = prefs.notifWidgetBg
        cbInverse.isChecked = prefs.notifWidgetInverse
        cbLocation.isChecked = prefs.notifWidgetLocation
        cbIcon.isChecked = prefs.notifWidgetIcon
        val refresh = { OngoingNotification.update(this) }
        cbToggle.setOnCheckedChangeListener { _, v -> prefs.notifWidget = v; refresh() }
        cbBg.setOnCheckedChangeListener { _, v -> prefs.notifWidgetBg = v; refresh() }
        cbInverse.setOnCheckedChangeListener { _, v -> prefs.notifWidgetInverse = v; refresh() }
        cbLocation.setOnCheckedChangeListener { _, v -> prefs.notifWidgetLocation = v; refresh() }
        cbIcon.setOnCheckedChangeListener { _, v -> prefs.notifWidgetIcon = v; refresh() }
    }

    // --- Test alert + Do-Not-Disturb access (original "Important" diagnostics) ---
    private fun setupTestAlert() {
        updateDndStatus()
        findViewById<Button>(R.id.btnDnd).setOnClickListener {
            SilentManager.requestDndAccess(this)
        }
        findViewById<Button>(R.id.btnTestAlert).setOnClickListener {
            sendBroadcast(
                Intent(this, PrayerAlarmReceiver::class.java).apply {
                    putExtra("prayer", Prayer.FAJR.name)
                }
            )
            Toast.makeText(this, R.string.test_alert_sent, Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateDndStatus() {
        findViewById<TextView>(R.id.tvDndStatus)?.text = if (SilentManager.hasDndAccess(this)) {
            getString(R.string.dnd_granted)
        } else {
            getString(R.string.dnd_not_granted)
        }
    }
}
