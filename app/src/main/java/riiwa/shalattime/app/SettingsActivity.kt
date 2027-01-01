package riiwa.shalattime.app

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import com.google.android.material.button.MaterialButton
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.material.slider.Slider
import riiwa.shalattime.app.data.AlertPrayers
import riiwa.shalattime.app.data.CalculationMethods
import riiwa.shalattime.app.data.Prayer
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.data.TimetableFile
import riiwa.shalattime.app.location.Cities
import riiwa.shalattime.app.location.CityDatabase
import riiwa.shalattime.app.notification.BatteryHelper
import riiwa.shalattime.app.notification.OngoingNotification
import riiwa.shalattime.app.notification.PrayerAlarmManager
import riiwa.shalattime.app.notification.PrayerAlarmReceiver
import riiwa.shalattime.app.notification.SilentManager
import riiwa.shalattime.app.widget.WidgetBackground
import riiwa.shalattime.app.widget.WidgetLabels
import riiwa.shalattime.app.widget.WidgetPreviewActivity
import riiwa.shalattime.app.widget.WidgetRefresh

class SettingsActivity : BaseActivity() {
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
        setupCustomNames()
        setupSearch()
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
        val cbDefaults = findViewById<CheckBox>(R.id.cbCalcDefaults)
        val advanced = findViewById<View>(R.id.calcAdvancedContainer)
        val spMaghrib = findViewById<Spinner>(R.id.spMaghribMode)
        val etMaghrib = findViewById<EditText>(R.id.etMaghribValue)
        val tvMaghribLabel = findViewById<TextView>(R.id.tvMaghribValueLabel)
        val spIsha = findViewById<Spinner>(R.id.spIshaMode)
        val etIsha = findViewById<EditText>(R.id.etIshaValue)
        val tvIshaLabel = findViewById<TextView>(R.id.tvIshaValueLabel)
        val spHighLat = findViewById<Spinner>(R.id.spHighLat)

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

        val maghribModes = listOf("time", "angle")
        spMaghrib.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            listOf(getString(R.string.maghrib_time_based), getString(R.string.maghrib_angle_based)))
        val ishaModes = listOf("angle", "time")
        spIsha.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            listOf(getString(R.string.isha_angle_based), getString(R.string.isha_time_based)))
        val highLats = listOf("none", "middle", "seventh", "angle")
        spHighLat.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            listOf(
                getString(R.string.high_lat_none), getString(R.string.high_lat_middle),
                getString(R.string.high_lat_seventh), getString(R.string.high_lat_angle)
            ))

        fun syncAdvanced() {
            advanced.visibility = if (prefs.calcUseDefaults) View.GONE else View.VISIBLE
            cbDefaults.isChecked = prefs.calcUseDefaults
            sliderFajr.value = prefs.fajrAngle
            sliderIsha.value = prefs.ishaAngle
            spMaghrib.setSelection(maghribModes.indexOf(prefs.maghribMode).coerceAtLeast(0))
            tvMaghribLabel.text = getString(
                if (prefs.maghribMode == "angle") R.string.maghrib_value_angle
                else R.string.maghrib_value_minutes
            )
            etMaghrib.setText(
                if (prefs.maghribMode == "angle") prefs.maghribAngle.toString()
                else prefs.maghribMinutes.toString()
            )
            spIsha.setSelection(ishaModes.indexOf(prefs.ishaMode).coerceAtLeast(0))
            // The Isha angle lives on the slider; the value field is
            // only for time-based Isha (minutes after Maghrib).
            val ishaTime = prefs.ishaMode == "time"
            tvIshaLabel.visibility = if (ishaTime) View.VISIBLE else View.GONE
            etIsha.visibility = if (ishaTime) View.VISIBLE else View.GONE
            if (ishaTime) etIsha.setText(prefs.ishaMinutes.toString())
            spHighLat.setSelection(highLats.indexOf(prefs.highLat).coerceAtLeast(0))
        }
        /** Wire a spinner to a stored value; programmatic setSelection is ignored. */
        fun bindSpinner(sp: Spinner, options: List<String>, get: () -> String, set: (String) -> Unit) {
            sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>, view: View?, pos: Int, id: Long) {
                    val v = options[pos]
                    if (v != get()) {
                        set(v)
                        syncAdvanced()
                        WidgetRefresh.updateAll(this@SettingsActivity)
                    }
                }
                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
        }

        bindSpinner(spMaghrib, maghribModes, { prefs.maghribMode }, { prefs.maghribMode = it })
        bindSpinner(spIsha, ishaModes, { prefs.ishaMode }, { prefs.ishaMode = it })
        bindSpinner(spHighLat, highLats, { prefs.highLat }, { prefs.highLat = it })
        syncAdvanced()

        // Commit a value field when the user leaves it (or presses Done).
        fun commitOnDone(et: EditText, commit: (String) -> Unit) {
            et.setOnFocusChangeListener { _, hasFocus ->
                if (!hasFocus) commit(et.text.toString())
            }
            et.setOnEditorActionListener { _, _, _ ->
                et.clearFocus()
                true
            }
        }
        commitOnDone(etMaghrib) { raw ->
            val v = raw.toFloatOrNull() ?: return@commitOnDone
            if (prefs.maghribMode == "angle") {
                prefs.maghribAngle = v.coerceIn(0f, 10f)
            } else {
                prefs.maghribMinutes = v.toInt().coerceIn(0, 120)
            }
            syncAdvanced()
            WidgetRefresh.updateAll(this)
        }
        commitOnDone(etIsha) { raw ->
            val v = raw.toFloatOrNull() ?: return@commitOnDone
            prefs.ishaMinutes = v.toInt().coerceIn(0, 240)
            syncAdvanced()
            WidgetRefresh.updateAll(this)
        }

        sliderDuha.value = prefs.duhaOffsetMin.toFloat()
        tvDuhaOffset.text = getString(R.string.duha_offset_label, prefs.duhaOffsetMin)
        findViewById<RadioButton>(radioFor[prefs.methodPreset] ?: R.id.rbKemenag).isChecked = true

        // Picking a method prefills the advanced fields with that
        // method's defaults (angles, Maghrib at sunset, angle-based
        // Isha, no high-lat adjustment) — like the original — so
        // turning defaults off afterwards keeps the same times.
        rgMethod.setOnCheckedChangeListener { _, checkedId ->
            prefs.methodExplicit = true
            val key = radioFor.entries.find { it.value == checkedId }?.key ?: "kemenag"
            prefs.methodPreset = key
            val method = CalculationMethods.forKey(key)
            prefs.fajrAngle = method.fajrAngle.toFloat()
            prefs.ishaAngle = method.ishaAngle.toFloat()
            prefs.maghribMode = "time"
            prefs.maghribMinutes = 0
            prefs.ishaMode = "angle"
            prefs.highLat = "none"
            syncAdvanced()
            WidgetRefresh.updateAll(this)
        }

        // "Use default settings" (0.0.7, the original's calc_default):
        // ON hides the advanced fields and the method table wins; OFF
        // shows them and the values above win. The method tune is
        // folded into the user offsets on the OFF transition (and back
        // out on ON, same method) so the times don't jump by the tune.
        cbDefaults.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked == prefs.calcUseDefaults) return@setOnCheckedChangeListener
            val method = CalculationMethods.forKey(prefs.methodPreset)
            if (isChecked) {
                if (prefs.calcTuneFoldedFrom == method.key) {
                    prefs.foldMethodTune(method, foldIn = false)
                } else {
                    prefs.calcTuneFoldedFrom = null
                }
            } else {
                if (prefs.calcTuneFoldedFrom == null) {
                    prefs.foldMethodTune(method, foldIn = true)
                }
            }
            prefs.calcUseDefaults = isChecked
            syncAdvanced()
            WidgetRefresh.updateAll(this)
        }

        sliderFajr.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            prefs.fajrAngle = value
            WidgetRefresh.updateAll(this)
        }

        sliderIsha.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            prefs.ishaAngle = value
            WidgetRefresh.updateAll(this)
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
        setupLanguage()
        setupIdSpelling()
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

    // --- App language (0.0.8: 15 languages, Muslim-majority first) ---
    private fun setupLanguage() {
        val sp = findViewById<Spinner>(R.id.spAppLanguage)
        val codes = AppLocale.CODES
        val names = codes.map { code ->
            if (code == "system") getString(R.string.lang_system)
            else {
                val opt = AppLocale.LANGUAGES.firstOrNull { it.code == code }
                if (opt != null) AppLocale.displayName(opt) else code
            }
        }
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, names)
        sp.setSelection(codes.indexOf(AppLocale.normalizeCode(prefs.appLanguage)).coerceAtLeast(0))
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, pos: Int, id: Long) {
                val chosen = codes[pos]
                if (chosen != AppLocale.normalizeCode(prefs.appLanguage)) {
                    prefs.appLanguage = chosen
                    // 0.0.9: the search query is in the old language — a
                    // stale query can hide every section after recreate
                    // (e.g. "Language" matches nothing in Indonesian).
                    findViewById<EditText>(R.id.etSearchSettings)?.setText("")
                    WidgetRefresh.updateAll(this@SettingsActivity)
                    recreate()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    // --- Indonesian spelling (0.0.10: EBI/Baku vs Kemenag) ---
    //
    // Applies to Indonesian only (the helper says so); the choice
    // flips Dhuhr/Asr/Maghrib between Zuhur/Asar/Magrib and
    // Dhuhur/Ashar/Maghrib everywhere at once — app, strip, shade —
    // via PrayerLabels/WidgetLabels, no restart of the app needed,
    // just this screen's recreate (same as the language change).
    // Switching spelling never wipes custom names: they override the
    // preset per prayer and are stored separately, per language.
    private fun setupIdSpelling() {
        val sp = findViewById<Spinner>(R.id.spIdSpelling)
        val options = listOf(WidgetLabels.SPELLING_EBI, WidgetLabels.SPELLING_KEMENAG)
        val names = listOf(
            getString(R.string.id_spelling_ebi),
            getString(R.string.id_spelling_kemenag)
        )
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, names)
        sp.setSelection(options.indexOf(prefs.idSpelling).coerceAtLeast(0))
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, pos: Int, id: Long) {
                val chosen = options[pos]
                if (chosen != prefs.idSpelling) {
                    prefs.idSpelling = chosen
                    WidgetRefresh.updateAll(this@SettingsActivity)
                    // The custom-name fields show preset names, which
                    // just changed — recreate rebinds them (and the
                    // default-alert names) from prefs. The fields
                    // have isSaveEnabled=false, so recreate() cannot
                    // restore a stale name over the fresh preset.
                    recreate()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    // --- Custom prayer names (0.0.10) ---
    //
    // One editable field per prayer, showing the current effective
    // name; the hint is the preset for the current language +
    // spelling. Editing overrides the preset for THAT prayer only;
    // clearing the field removes the custom name and the preset
    // returns. Custom names are stored PER effective language
    // (custom_name_<lang>_<prayer> — see Prefs), so an Indonesian
    // custom name never leaks into Arabic/English, and switching
    // the app language shows that language's own custom names.
    // "System" app language stores under the RESOLVED device
    // language, never under "system" (PrayerLabels.effectiveLang).
    // Max 20 chars (WidgetLabels.MAX_CUSTOM_NAME_LEN): enforced by
    // the EditText maxLength filter AND by sanitizeCustomName on
    // save, so the main rows (maxLines=1, ellipsize=end) and the
    // strip cells (same) can never grow or overlap.
    private val customNameFields = mutableMapOf<Prayer, EditText>()

    private fun setupCustomNames() {
        val container = findViewById<LinearLayout>(R.id.llCustomNames)
        container.removeAllViews()
        customNameFields.clear()
        val lang = PrayerLabels.effectiveLang(this)
        val density = resources.displayMetrics.density
        for (prayer in Prayer.values()) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (4 * density).toInt() }
            }
            // Fixed canonical label (English prayer key) so the row
            // is identifiable in every language.
            val label = TextView(this).apply {
                text = prayer.name.lowercase().replaceFirstChar { it.uppercase() }
                textSize = 15f
                layoutParams = LinearLayout.LayoutParams(
                    (96 * density).toInt(),
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            val field = EditText(this).apply {
                // Never restore a stale name across recreate(): the
                // fields are always rebound from prefs in onCreate.
                isSaveEnabled = false
                isSingleLine = true
                imeOptions = EditorInfo.IME_ACTION_DONE
                filters = arrayOf(InputFilter.LengthFilter(WidgetLabels.MAX_CUSTOM_NAME_LEN))
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
            }
            var dirty = false
            field.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) { dirty = true }
            })
            fun saveField() {
                if (!dirty) return
                val clean = WidgetLabels.sanitizeCustomName(field.text.toString())
                val stored = prefs.customPrayerName(lang, prayer)
                if (clean != stored) {
                    prefs.setCustomPrayerName(lang, prayer, field.text.toString())
                    WidgetRefresh.updateAll(this@SettingsActivity)
                }
                // Normalize the display: empty reverts to the preset,
                // over-long input shows the truncated stored value.
                // (setText fires the watcher, so dirty is cleared
                // after it, not before.)
                field.setText(PrayerLabels.name(this@SettingsActivity, prayer))
                dirty = false
            }
            field.setOnFocusChangeListener { _, hasFocus -> if (!hasFocus) saveField() }
            field.setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    saveField()
                    field.clearFocus()
                    true
                } else false
            }
            row.addView(label)
            row.addView(field)
            container.addView(row)
            customNameFields[prayer] = field
        }
        refreshCustomNameFields()
        findViewById<Button>(R.id.btnResetCustomNames).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.custom_names_title)
                .setMessage(R.string.custom_names_reset)
                .setPositiveButton(R.string.custom_names_reset) { _, _ ->
                    prefs.resetCustomPrayerNames(PrayerLabels.effectiveLang(this))
                    refreshCustomNameFields()
                    WidgetRefresh.updateAll(this)
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }
    }

    /** Rebind every custom-name field: text = current effective name,
     * hint = preset for the current language + spelling. */
    private fun refreshCustomNameFields() {
        val lang = PrayerLabels.effectiveLang(this)
        for ((prayer, field) in customNameFields) {
            field.hint = WidgetLabels.label(lang, prayer, prefs.idSpelling)
            field.setText(PrayerLabels.name(this, prayer))
        }
    }

    // --- Custom app accent (0.0.6) ---
    //
    // The HSV-sliders + hex-input picker from the widget color picker
    // (0.0.5), in a dialog, writing ONLY prefs.customAccentArgb —
    // the widget's own colors (the three separate text / background /
    // highlight pickers, 0.0.7) are untouched. The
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

    private fun prayerName(prayer: Prayer): String = PrayerLabels.name(this, prayer)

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

        val cbHijri = findViewById<CheckBox>(R.id.cbWidgetHijri)
        val cbLocation = findViewById<CheckBox>(R.id.cbWidgetLocation)
        cbHijri.isChecked = prefs.widgetShowHijri
        cbLocation.isChecked = prefs.widgetShowLocation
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

        // Prayer-label language (0.0.8: all 15 languages; "system" follows app language).
        val spLabel = findViewById<Spinner>(R.id.spLabelLang)
        val labelOptions = WidgetLabels.LANGS
        val labelNames = labelOptions.map { code ->
            if (code == "system") getString(R.string.widget_label_system)
            else {
                val opt = AppLocale.LANGUAGES.firstOrNull { it.code == code }
                if (opt != null) AppLocale.displayName(opt) else code
            }
        }
        spLabel.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labelNames)
        spLabel.setSelection(labelOptions.indexOf(prefs.widgetLabelLang).coerceIn(0, labelOptions.size - 1))
        spLabel.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, pos: Int, id: Long) {
                val v = labelOptions[pos]
                if (v != prefs.widgetLabelLang) {
                    prefs.widgetLabelLang = v
                    WidgetRefresh.updateAll(this@SettingsActivity)
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        val btnPreview = findViewById<Button>(R.id.btnPreviewWidget)
        btnPreview.setOnClickListener {
            startActivity(Intent(this, WidgetPreviewActivity::class.java))
        }
        findViewById<Button>(R.id.btnResetWidget).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.reset_widget_title)
                .setMessage(R.string.reset_widget_message)
                .setPositiveButton(R.string.reset_widget) { _, _ ->
                    prefs.resetWidgetSettings()
                    // Fresh restart, not recreate(): recreate() restores
                    // the old controls' view state after onCreate and
                    // the listeners write the stale values back over
                    // the reset prefs (see WidgetPreviewActivity).
                    finish()
                    startActivity(intent)
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }
    }

    /**
     * Settings search (0.0.7): a field at the top live-filters the
     * sections below by their title + subtitle text. Settings is a
     * static ScrollView/LinearLayout, so the filter is built from the
     * live view tree: each section header owns the views up to the
     * next header, and the group's text is the collected text of all
     * its TextViews (Buttons/CheckBoxes/RadioButtons are TextViews;
     * the dynamic alarm-sound rows are collected at filter time).
     * A non-matching group is GONE; an empty query shows everything.
     * Rows stay directly tappable — that IS "tap the result to open
     * it" — and a match scrolls the first visible group into view.
     */
    private fun setupSearch() {
        val scroll = findViewById<ScrollView>(R.id.svSettings)
        val root = findViewById<LinearLayout>(R.id.settingsRoot)
        val search = findViewById<EditText>(R.id.etSearchSettings)
        val headerIds = listOf(
            R.id.tvHeaderLocation, R.id.tvHeaderMethod, R.id.tvHeaderAppearance,
            R.id.tvHeaderCustomNames,
            R.id.tvHeaderFonts, R.id.tvHeaderOnline, R.id.tvHeaderAlarmSound,
            R.id.tvHeaderAsr, R.id.tvHeaderBattery, R.id.tvHeaderWidget,
            R.id.tvHeaderDefaults, R.id.tvHeaderNotif, R.id.tvHeaderDnd
        )
        fun collectText(v: View): List<String> {
            val out = mutableListOf<String>()
            when (v) {
                is TextView -> v.text?.toString()?.let { out.add(it) }
                is ViewGroup -> for (i in 0 until v.childCount) out.addAll(collectText(v.getChildAt(i)))
            }
            return out
        }
        data class Group(val header: View, val views: List<View>, val text: String)
        val headerViews = headerIds.mapNotNull { root.findViewById<View>(it) }
        val groups = headerViews.map { header ->
            val start = root.indexOfChild(header)
            val nextStart = headerViews.map { root.indexOfChild(it) }
                .filter { it > start }.minOrNull() ?: root.childCount
            val views = (start until nextStart).map { root.getChildAt(it) }
            Group(header, views, views.flatMap { collectText(it) }.joinToString(" ").lowercase())
        }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                val q = s?.toString()?.trim()?.lowercase() ?: ""
                for (g in groups) {
                    val show = q.isEmpty() || g.text.contains(q)
                    for (v in g.views) {
                        // The advanced calc container's visibility is
                        // owned by "Use default settings", not the
                        // search: never force it visible while defaults
                        // are on, or the sliders would leak out.
                        if (v.id == R.id.calcAdvancedContainer) {
                            v.visibility = if (show && !prefs.calcUseDefaults) View.VISIBLE else View.GONE
                        } else {
                            v.visibility = if (show) View.VISIBLE else View.GONE
                        }
                    }
                }
                if (q.isNotEmpty()) {
                    groups.firstOrNull { g -> g.views.any { it.visibility == View.VISIBLE } }
                        ?.let { scroll.smoothScrollTo(0, it.header.top) }
                }
            }
        })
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

        // "Alert notification" (0.0.7): the original's Default Alert
        // multi-select dialog. The chosen set IS the default alert set
        // (Prefs.defaultAlertSet) — the single source of truth: the
        // per-prayer screen reads the same set through
        // effectiveAlertEnabled, so a change here changes the
        // per-prayer toggles and vice versa. OK reschedules the alarms.
        fun syncAlertSummary() {
            val set = prefs.defaultAlertSet
            findViewById<TextView>(R.id.tvDefaultAlertPrayers).text =
                if (set.isEmpty()) getString(R.string.default_alert_prayers_none)
                else AlertPrayers.ALL.filter { it in set }.joinToString(", ") { prayerName(it) }
        }
        syncAlertSummary()
        findViewById<Button>(R.id.btnDefaultAlertPrayers).setOnClickListener {
            val checked = AlertPrayers.ALL.map { it in prefs.defaultAlertSet }.toBooleanArray()
            val names = AlertPrayers.ALL.map { prayerName(it) }.toTypedArray()
            AlertDialog.Builder(this)
                .setTitle(R.string.default_alert_prayers)
                .setMultiChoiceItems(names, checked) { _, which, isChecked ->
                    checked[which] = isChecked
                }
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    prefs.defaultAlertSet =
                        AlertPrayers.ALL.filterIndexed { i, _ -> checked[i] }.toSet()
                    syncAlertSummary()
                    PrayerAlarmManager.scheduleAllAlarms(this)
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }

        // Jumuah toggle (0.0.9): show Jumuah or Dhuhr on Friday
        val cbShowJumuah = findViewById<CheckBox>(R.id.cbShowJumuah)
        cbShowJumuah.isChecked = prefs.showJumuah
        cbShowJumuah.setOnCheckedChangeListener { _, v ->
            prefs.showJumuah = v
            PrayerAlarmManager.scheduleAllAlarms(this)
            WidgetRefresh.updateAll(this)
            OngoingNotification.update(this)
        }
    }

    // --- Ongoing notification widget (original pref_notify) ---
    // 0.0.7: the "App icon in statusbar" toggle is gone — the
    // notification always uses a fully transparent small icon, so no
    // icon can ever show again (see OngoingNotification).
    private fun setupNotifWidget() {
        val cbToggle = findViewById<CheckBox>(R.id.cbNotifWidget)
        val cbBg = findViewById<CheckBox>(R.id.cbNotifWidgetBg)
        val cbInverse = findViewById<CheckBox>(R.id.cbNotifWidgetInverse)
        val cbLocation = findViewById<CheckBox>(R.id.cbNotifWidgetLocation)
        cbToggle.isChecked = prefs.notifWidget
        cbBg.isChecked = prefs.notifWidgetBg
        cbInverse.isChecked = prefs.notifWidgetInverse
        cbLocation.isChecked = prefs.notifWidgetLocation
        val refresh = { OngoingNotification.update(this) }
        cbToggle.setOnCheckedChangeListener { _, v -> prefs.notifWidget = v; refresh() }
        cbBg.setOnCheckedChangeListener { _, v -> prefs.notifWidgetBg = v; refresh() }
        cbInverse.setOnCheckedChangeListener { _, v -> prefs.notifWidgetInverse = v; refresh() }
        cbLocation.setOnCheckedChangeListener { _, v -> prefs.notifWidgetLocation = v; refresh() }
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
