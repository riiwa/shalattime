package riiwa.shalattime.app

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import com.google.android.material.button.MaterialButton
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.slider.Slider
import riiwa.shalattime.app.data.CalculationMethods
import riiwa.shalattime.app.data.Prayer
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.data.TimetableFile
import riiwa.shalattime.app.location.Cities
import riiwa.shalattime.app.location.CityDatabase
import riiwa.shalattime.app.notification.BatteryHelper
import riiwa.shalattime.app.notification.OngoingNotification
import riiwa.shalattime.app.notification.PrayerAlarmReceiver
import riiwa.shalattime.app.notification.SilentManager
import riiwa.shalattime.app.widget.WidgetBackground
import riiwa.shalattime.app.widget.WidgetPreviewActivity
import riiwa.shalattime.app.widget.WidgetRefresh

class SettingsActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs

    // Custom timetable file (0.0.6): the file text picked via the
    // system picker, held until the user taps Save in the dialog.
    private var pendingTimetableText: String? = null
    private var timetableDialog: AlertDialog? = null

    private val timetablePicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri == null) {
                showTimetableFileDialog()
                return@registerForActivityResult
            }
            val text = try {
                contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
            } catch (e: Exception) {
                null
            }
            if (text.isNullOrBlank() || TimetableFile.parseCsv(text).isEmpty()) {
                Toast.makeText(this, R.string.timetable_invalid, Toast.LENGTH_LONG).show()
            } else {
                pendingTimetableText = text
            }
            showTimetableFileDialog()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        prefs = Prefs(this)
        FontManager.applyUiFont(findViewById(android.R.id.content), prefs)

        setupLocation()
        setupMethod()
        setupAsr()
        setupAppearance()
        setupFonts()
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
        // The button shows the picked city by name — including DB-only
        // cities (0.0.6): 0.0.5 looked it up in the 10-city list and
        // showed "Jakarta" for any city outside it. With a custom
        // timetable file active, it shows the file's location name.
        btnSelectCity.text =
            if (prefs.useCustomTimetable && prefs.customTimetableName.isNotBlank()) {
                prefs.customTimetableName
            } else {
                prefs.selectedCity ?: Cities.JAKARTA.name
            }

        btnSelectCity.setOnClickListener {
            // Searchable city picker (0.0.5): the bundled GeoNames DB
            // (6,511 cities) with type-to-filter, not just the 10
            // bundled Indonesian cities. Loads lazily off the UI thread
            // the first time; the dialog shows the largest cities while
            // the user types.
            val dialogView = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(32, 16, 32, 16)
            }
            val search = android.widget.EditText(this).apply {
                hint = getString(R.string.city_search_hint)
            }
            val list = android.widget.ListView(this)
            dialogView.addView(search)
            dialogView.addView(list)
            val dialog = AlertDialog.Builder(this)
                .setTitle(R.string.select_city)
                .setView(dialogView)
                // Second path from the original's Location dialog
                // (0.0.6): "Use timetable file" next to search.
                .setNeutralButton(R.string.use_timetable_file) { _, _ ->
                    showTimetableFileDialog()
                }
                .show()
            Thread {
                val all = CityDatabase.load(this, riiwa.shalattime.app.R.raw.cities)
                runOnUiThread {
                    fun refresh(query: String) {
                        val hits = CityDatabase.search(all, query)
                        val names = hits.map { it.displayName }.toTypedArray()
                        if (hits.isEmpty()) {
                            list.adapter = android.widget.ArrayAdapter(
                                this, android.R.layout.simple_list_item_1,
                                arrayOf(getString(R.string.no_city_found))
                            )
                            return
                        }
                        list.adapter = android.widget.ArrayAdapter(
                            this, android.R.layout.simple_list_item_1, names
                        )
                        list.setOnItemClickListener { _, _, pos, _ ->
                            val picked = hits[pos]
                            prefs.setSelectedDbCity(picked)
                            // Picking a city means manual location (0.0.6):
                            // 0.0.5 saved the city but left auto-location
                            // on, so resolveSync kept preferring the
                            // stored GPS fix and the pick visibly did
                            // nothing. Turn auto off + refresh widgets
                            // so the new city applies immediately.
                            prefs.autoLocation = false
                            cbAutoLocation.isChecked = false
                            btnSelectCity.text = picked.name
                            WidgetRefresh.updateAll(this)
                            dialog.dismiss()
                        }
                    }
                    refresh("")
                    search.addTextChangedListener(object : android.text.TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                        override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
                        override fun afterTextChanged(s: android.text.Editable?) {
                            refresh(s?.toString() ?: "")
                        }
                    })
                }
            }.start()
        }

        cbAutoLocation.setOnCheckedChangeListener { _, isChecked ->
            prefs.autoLocation = isChecked
            if (isChecked) {
                // Re-ask for permission on return to Main, if needed.
                prefs.locationPermissionAsked = false
            }
        }
    }

    // --- Custom timetable file (0.0.6, original-apk fidelity) ---
    //
    // The original's Location dialog offers "Use timetable file" next
    // to "Search location": the user picks a CSV (date,fajr,sunrise,
    // dhuhr,asr,maghrib,isha per line) and types the location name.
    // The file's times then override the calculation for that
    // location; coords still come from the selected city.
    private fun showTimetableFileDialog() {
        val hasFile = prefs.useCustomTimetable || TimetableFile.exists(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 16, 32, 16)
        }
        val nameInput = EditText(this).apply {
            hint = getString(R.string.timetable_name_hint)
            setText(prefs.customTimetableName)
        }
        val status = TextView(this).apply {
            text = when {
                pendingTimetableText != null -> getString(R.string.timetable_file_chosen)
                hasFile -> getString(R.string.timetable_file_set)
                else -> getString(R.string.timetable_no_file)
            }
        }
        val btnSelect = Button(this).apply {
            text = getString(R.string.timetable_select_file)
            setOnClickListener {
                timetableDialog?.dismiss()
                timetablePicker.launch("*/*")
            }
        }
        val cbUseFile = CheckBox(this).apply {
            text = getString(R.string.use_file_time)
            isChecked = prefs.useFileTime
        }
        layout.addView(nameInput)
        layout.addView(status)
        layout.addView(btnSelect)
        layout.addView(cbUseFile)
        val builder = AlertDialog.Builder(this)
            .setTitle(R.string.use_timetable_file)
            .setView(layout)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(android.R.string.cancel, null)
        if (hasFile) {
            builder.setNeutralButton(R.string.timetable_remove) { _, _ ->
                TimetableFile.delete(this)
                prefs.useCustomTimetable = false
                prefs.customTimetableName = ""
                pendingTimetableText = null
                findViewById<Button>(R.id.btnSelectCity)?.text =
                    prefs.selectedCity ?: Cities.JAKARTA.name
                WidgetRefresh.updateAll(this)
            }
        }
        val dialog = builder.show()
        timetableDialog = dialog
        // Validate on Save without auto-dismissing: a missing name or
        // a missing file must not silently "save" nothing.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name = nameInput.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(this, R.string.timetable_name_required, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val text = pendingTimetableText
            if (text != null) {
                TimetableFile.save(this, text)
            } else if (!TimetableFile.exists(this)) {
                Toast.makeText(this, R.string.timetable_no_file, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            prefs.customTimetableName = name
            prefs.useCustomTimetable = true
            prefs.useFileTime = cbUseFile.isChecked
            // A file location is a manual location, like picking a
            // city: GPS must not override its label/times.
            prefs.autoLocation = false
            findViewById<CheckBox>(R.id.cbAutoLocation)?.isChecked = false
            findViewById<Button>(R.id.btnSelectCity)?.text = name
            pendingTimetableText = null
            WidgetRefresh.updateAll(this)
            dialog.dismiss()
        }
    }

    // --- Calculation method ---
    //
    // 0.0.5 fix for the jump bug: the old code set the sliders
    // programmatically when a preset was picked, and the slider
    // listeners fired for those programmatic changes (they never
    // checked `fromUser`), flipping the preset straight back to
    // "custom" and checking rbCustom — the selector visibly jumped
    // off the method just chosen. Now: slider listeners ignore
    // programmatic changes (fromUser == false), and the preset's
    // angles come from CalculationMethods, the single source of truth.
    private fun setupMethod() {
        val rgMethod = findViewById<RadioGroup>(R.id.rgMethod)
        val sliderFajr = findViewById<Slider>(R.id.sliderFajr)
        val sliderIsha = findViewById<Slider>(R.id.sliderIsha)
        val sliderDuha = findViewById<Slider>(R.id.sliderDuha)
        val tvDuhaOffset = findViewById<TextView>(R.id.tvDuhaOffset)

        val radioFor = mapOf(
            "kemenag" to R.id.rbKemenag,
            "sihat" to R.id.rbSihat,
            "mwl" to R.id.rbMwl,
            "isna" to R.id.rbIsna,
            "egypt" to R.id.rbEgypt,
            "karachi" to R.id.rbKarachi,
            "muis" to R.id.rbMuis,
            "custom" to R.id.rbCustom
        )

        fun syncSliders() {
            val method = CalculationMethods.forKey(prefs.methodPreset)
            // Custom keeps the user's own angles; named methods show
            // their table angles. Programmatic sets (fromUser false)
            // no longer flip the preset — that was the jump bug.
            sliderFajr.value = if (method.key == "custom") prefs.fajrAngle else method.fajrAngle.toFloat()
            sliderIsha.value = if (method.key == "custom") prefs.ishaAngle else method.ishaAngle.toFloat()
        }
        sliderDuha.value = prefs.duhaOffsetMin.toFloat()
        tvDuhaOffset.text = getString(R.string.duha_offset_label, prefs.duhaOffsetMin)
        findViewById<RadioButton>(radioFor[prefs.methodPreset] ?: R.id.rbKemenag).isChecked = true
        syncSliders()

        rgMethod.setOnCheckedChangeListener { _, checkedId ->
            prefs.methodExplicit = true
            val key = radioFor.entries.find { it.value == checkedId }?.key ?: "kemenag"
            prefs.methodPreset = key
            val method = CalculationMethods.forKey(key)
            if (method.key != "custom") {
                prefs.fajrAngle = method.fajrAngle.toFloat()
                prefs.ishaAngle = method.ishaAngle.toFloat()
            }
            syncSliders()
        }

        sliderFajr.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            prefs.fajrAngle = value
            if (prefs.methodPreset != "custom") {
                prefs.methodPreset = "custom"
                prefs.methodExplicit = true
                findViewById<RadioButton>(R.id.rbCustom).isChecked = true
            }
        }

        sliderIsha.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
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
        setupCustomAccent()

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

    // --- Custom app accent (0.0.6) ---
    //
    // The HSV-sliders + hex-input picker from the widget color picker
    // (0.0.5), in a dialog, writing ONLY prefs.customAccentArgb —
    // the widget's own color (widgetColorArgb) is untouched. The
    // accent applies to the main screen (hero, nav buttons,
    // current-prayer highlight) on top of the preset theme; "Use theme
    // color" resets it (-1), the same reset pattern as the widget
    // color. It persists in prefs, so it survives restarts.
    private fun setupCustomAccent() {
        val preview = findViewById<View>(R.id.vwAccentPreview)
        val hexLabel = findViewById<TextView>(R.id.tvAccentHex)
        fun syncRow() {
            val custom = prefs.customAccentArgb
            if (custom == -1) {
                preview.setBackgroundColor(ThemeHelper.presetPrimary(this, prefs.themePreset))
                hexLabel.text = getString(R.string.theme_color)
            } else {
                preview.setBackgroundColor(custom)
                hexLabel.text = riiwa.shalattime.app.widget.CustomColor.formatHex(custom)
            }
        }
        syncRow()
        findViewById<Button>(R.id.btnPickAccent).setOnClickListener {
            showAccentPickerDialog { syncRow() }
        }
        findViewById<Button>(R.id.btnResetAccent).setOnClickListener {
            prefs.customAccentArgb = -1
            syncRow()
        }
    }

    private fun showAccentPickerDialog(onApplied: () -> Unit) {
        val pad = (16 * resources.displayMetrics.density).toInt()
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        fun label(text: String) = TextView(this).apply {
            this.text = text
            textSize = 14f
        }
        fun slider(max: Int, progress: Int) =
            android.widget.SeekBar(this).apply {
                this.max = max
                this.progress = progress
            }
        val stored = prefs.customAccentArgb
        val (h0, s0, v0) = if (stored != -1) {
            riiwa.shalattime.app.widget.CustomColor.argbToHsv(stored)
        } else {
            riiwa.shalattime.app.widget.CustomColor.argbToHsv(
                ThemeHelper.presetPrimary(this, prefs.themePreset)
            )
        }
        val sbHue = slider(360, h0.toInt())
        val sbSat = slider(100, s0.toInt())
        val sbVal = slider(100, v0.toInt())
        val etHex = android.widget.EditText(this).apply {
            hint = "#RRGGBB"
            inputType = android.text.InputType.TYPE_CLASS_TEXT
        }
        val preview = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (48 * resources.displayMetrics.density).toInt()
            ).apply { topMargin = pad / 2 }
        }
        fun currentHsv() = riiwa.shalattime.app.widget.CustomColor.hsvToArgb(
            sbHue.progress.toFloat(), sbSat.progress.toFloat(), sbVal.progress.toFloat()
        )
        fun refreshFromSliders() {
            val c = currentHsv()
            preview.setBackgroundColor(c)
            etHex.setText(riiwa.shalattime.app.widget.CustomColor.formatHex(c))
        }
        val listener = object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                refreshFromSliders()
            }
            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {}
        }
        sbHue.setOnSeekBarChangeListener(listener)
        sbSat.setOnSeekBarChangeListener(listener)
        sbVal.setOnSeekBarChangeListener(listener)
        layout.addView(label("Hue")); layout.addView(sbHue)
        layout.addView(label("Saturation")); layout.addView(sbSat)
        layout.addView(label("Value")); layout.addView(sbVal)
        layout.addView(preview)
        layout.addView(etHex)
        refreshFromSliders()
        AlertDialog.Builder(this)
            .setTitle(R.string.custom_color)
            .setView(layout)
            .setPositiveButton(R.string.color_apply) { _, _ ->
                val typed = etHex.text.toString()
                val fromHex = riiwa.shalattime.app.widget.CustomColor.parseHex(typed)
                when {
                    fromHex != null -> {
                        prefs.customAccentArgb = fromHex
                        onApplied()
                    }
                    typed.isBlank() -> {
                        prefs.customAccentArgb = currentHsv()
                        onApplied()
                    }
                    else -> android.widget.Toast.makeText(
                        this, R.string.color_invalid_hex, android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    // --- Fonts (0.0.5; pattern: QuranyApp stable-key prefs + code-applied
    // typefaces + a live preview of the chosen Quran font) ---
    private fun setupFonts() {
        val preview = findViewById<TextView>(R.id.tvQuranFontPreview)
        preview.text = getString(R.string.font_preview_bismillah)
        fun syncPreview() {
            preview.typeface = FontManager.quranTypeface(this, prefs)
        }
        fun syncQuranRadios() {
            val id = when (AppFonts.quranFontOrDefault(prefs.quranFont)) {
                "kfgqpc" -> R.id.rbQuranKfgqpc
                "scheherazade" -> R.id.rbQuranScheherazade
                else -> R.id.rbQuranAmiri
            }
            findViewById<RadioButton>(id).isChecked = true
        }
        syncQuranRadios()
        syncPreview()
        // Each radio label previews its own font in the Bismillah line is
        // the preview above; the labels stay Latin (font names).
        findViewById<RadioGroup>(R.id.rgQuranFont).setOnCheckedChangeListener { _, checkedId ->
            prefs.quranFont = when (checkedId) {
                R.id.rbQuranKfgqpc -> "kfgqpc"
                R.id.rbQuranScheherazade -> "scheherazade"
                else -> "amiri"
            }
            syncPreview()
        }
        // UI font applies immediately: recreate this screen (Main applies
        // it on return via its recreate check).
        val uiId = when (AppFonts.uiFontOrDefault(prefs.uiFont)) {
            "noto_sans" -> R.id.rbUiNotoSans
            else -> R.id.rbUiSystem
        }
        findViewById<RadioButton>(uiId).isChecked = true
        findViewById<RadioGroup>(R.id.rgUiFont).setOnCheckedChangeListener { _, checkedId ->
            val next = if (checkedId == R.id.rbUiNotoSans) "noto_sans" else "system"
            if (next != AppFonts.uiFontOrDefault(prefs.uiFont)) {
                prefs.uiFont = next
                recreate()
            }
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
