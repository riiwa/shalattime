package riiwa.shalattime.app.widget

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import riiwa.shalattime.app.AppLocale
import riiwa.shalattime.app.BaseActivity
import riiwa.shalattime.app.PrayerLabels
import riiwa.shalattime.app.R
import riiwa.shalattime.app.ThemeHelper
import riiwa.shalattime.app.data.Prayer
import riiwa.shalattime.app.data.Prefs

/**
 * Widget options + live preview (0.0.3, replaces the static 0.0.2 preview).
 *
 * Renders the strip widget's exact RemoteViews inside the app, since
 * Tinydroid's launcher has no widget picker and the widget cannot be
 * hosted live there. RemoteViews.apply() inflates the real widget layout
 * with the real update code, so this is a faithful render.
 *
 * Stability: every control writes its pref and calls [refreshPreview],
 * which swaps the preview child in place inside the same container —
 * the activity is never recreated, the ScrollView keeps its position.
 * Hidden columns are GONE (0.0.7), so the remaining columns re-lay out
 * in the preview exactly as they do on the home screen. The same change
 * is pushed to the real widgets via WidgetRefresh.updateAll, so options
 * apply live without removing and re-adding the widget.
 *
 * Colors (0.0.7): three separate pickers — text, background, highlight
 * — each opening the shared HSV + hex dialog ([WidgetColorPicker]).
 * They replaced the single widget color picker (Material grid + inline
 * HSV); the old color survives once via the Prefs migration into the
 * background picker.
 */
class WidgetPreviewActivity : BaseActivity() {
    private lateinit var prefs: Prefs
    private lateinit var scroll: ScrollView
    private lateinit var previewContainer: FrameLayout
    private var applyingProgrammatic = false

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_widget_options)
        prefs = Prefs(this)
        scroll = findViewById(R.id.scrollOptions)
        previewContainer = findViewById(R.id.previewContainer)

        setupBackground()
        setupOpacity()
        setupWidgetColors()
        setupHighlight()
        setupDateFormat()
        setupToggles()
        setupWidgetShown()
        setupTextSize()
        setupWidgetFont()
        setupWidgetFontWeight()
        setupPerElementFonts()
        setupClock()
        setupLabelLang()
        setupIdSpelling()
        setupResetWidget()
        setupWidgetSearch()
        refreshPreview()
    }

    /**
     * Live search over the widget options (0.0.9, same pattern as the
     * Settings search in 0.0.7). Sections are the runs of views under
     * each header tagged `section:<key>` in the layout; a section
     * stays visible when its header or any control text inside it
     * contains the query (case-insensitive). Empty query shows all.
     * The title, search field and live preview stay visible always.
     */
    private fun setupWidgetSearch() {
        val search = findViewById<EditText>(R.id.etWidgetSearch)
        val empty = findViewById<TextView>(R.id.tvWidgetSearchEmpty)
        val root = findViewById<LinearLayout>(R.id.llOptionsRoot)
        // Group root children into sections by tagged header.
        val sections = mutableListOf<List<View>>()
        var current = mutableListOf<View>()
        var started = false
        for (i in 0 until root.childCount) {
            val child = root.getChildAt(i)
            val tag = child.tag as? String
            if (tag != null && tag.startsWith("section:")) {
                if (started) sections.add(current)
                current = mutableListOf(child)
                started = true
            } else if (started) {
                current.add(child)
            }
        }
        if (started) sections.add(current)
        val resetBtn = findViewById<Button>(R.id.btnResetWidget)

        fun haystack(view: View): String {
            val sb = StringBuilder()
            fun walk(v: View) {
                if (v is TextView) sb.append(' ').append(v.text)
                if (v is ViewGroup) {
                    for (i in 0 until v.childCount) walk(v.getChildAt(i))
                }
            }
            walk(view)
            return sb.toString().lowercase()
        }

        fun applyFilter(query: String) {
            val q = query.trim().lowercase()
            var anyVisible = false
            for (section in sections) {
                val match = WidgetSearch.sectionMatches(
                    section.map { haystack(it) }, query
                )
                for (v in section) v.visibility = if (match) View.VISIBLE else View.GONE
                if (match) anyVisible = true
            }
            val resetMatch = q.isEmpty() ||
                getString(R.string.reset_widget).lowercase().contains(q)
            resetBtn.visibility = if (resetMatch) View.VISIBLE else View.GONE
            if (resetMatch) anyVisible = true
            empty.visibility = if (!anyVisible) View.VISIBLE else View.GONE
            scroll.post { scroll.scrollTo(0, 0) }
        }

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                applyFilter(s?.toString() ?: "")
            }
        })
    }

    /** Re-render the preview in place; keep the scroll position. */
    private fun refreshPreview() {
        val y = scroll.scrollY
        previewContainer.removeAllViews()
        val views = StripWidget.buildRemoteViews(this)
        // Inflate with the APPLICATION context, not the activity: the
        // activity's Material inflater substitutes MaterialTextView
        // for <TextView>, and MaterialTextView's setTextAppearance(int)
        // is not usable from RemoteViews (ActionException — it crashed
        // the preview in 0.0.7). The application context inflates
        // plain framework TextViews, exactly like the launcher /
        // SystemUI do for the real widget and notification strip.
        previewContainer.addView(views.apply(applicationContext, previewContainer))
        scroll.post { scroll.scrollTo(0, y) }
        WidgetRefresh.updateAll(this)
    }

    private fun setupBackground() {
        val rg = findViewById<RadioGroup>(R.id.rgOptBg)
        fun check() {
            if (applyingProgrammatic) return
            val mode = WidgetBackground.resolveMode(
                prefs.widgetBgModeStored, prefs.widgetBg,
                prefs.widgetBgOpacity, prefs.hasWidgetBg
            )
            when (mode) {
                WidgetBackground.MODE_SOLID ->
                    findViewById<RadioButton>(R.id.rbOptSolid).isChecked = true
                WidgetBackground.MODE_TRANSLUCENT ->
                    findViewById<RadioButton>(R.id.rbOptTranslucent).isChecked = true
                else ->
                    findViewById<RadioButton>(R.id.rbOptTransparent).isChecked = true
            }
            // The opacity SeekBar only does something in translucent
            // mode (solid is opaque, transparent has no background).
            findViewById<SeekBar>(R.id.sbOpacity).isEnabled =
                mode == WidgetBackground.MODE_TRANSLUCENT
        }
        check()
        rg.setOnCheckedChangeListener { _, checkedId ->
            if (applyingProgrammatic) return@setOnCheckedChangeListener
            prefs.widgetBgModeStored = when (checkedId) {
                R.id.rbOptSolid -> WidgetBackground.MODE_SOLID
                R.id.rbOptTranslucent -> WidgetBackground.MODE_TRANSLUCENT
                else -> WidgetBackground.MODE_TRANSPARENT
            }
            // Switching modes never touches the stored opacity, so a
            // translucent value survives a trip through solid/transparent.
            syncOpacityLabel()
            check()
            refreshPreview()
        }
    }

    private fun syncOpacityLabel() {
        findViewById<TextView>(R.id.tvOpacityLabel).text =
            getString(R.string.widget_opacity_value, prefs.widgetBgOpacity)
        val sb = findViewById<SeekBar>(R.id.sbOpacity)
        if (sb.progress != prefs.widgetBgOpacity) sb.progress = prefs.widgetBgOpacity
    }

    private fun setupOpacity() {
        val sb = findViewById<SeekBar>(R.id.sbOpacity)
        syncOpacityLabel()
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                prefs.widgetBgOpacity = progress
                findViewById<TextView>(R.id.tvOpacityLabel).text =
                    getString(R.string.widget_opacity_value, progress)
                refreshPreview()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })
    }

    /**
     * The three widget color pickers (0.0.7). Each row shows the current
     * color (swatch + hex, or "Theme color" when unset) and opens the
     * shared HSV + hex dialog; "Use default" in the dialog clears that
     * picker. The colors apply to the strip, the live widget and the
     * notification strip (same builder).
     */
    private fun setupWidgetColors() {
        setupColorRow(
            R.id.vwTextColorSwatch, R.id.tvTextColorSummary, R.id.btnPickTextColor,
            R.string.widget_text_color,
            { prefs.widgetTextColorArgb }, { prefs.widgetTextColorArgb = it }
        )
        setupColorRow(
            R.id.vwBgColorSwatch, R.id.tvBgColorSummary, R.id.btnPickBgColor,
            R.string.widget_bg_color,
            { prefs.widgetBgColorArgb }, { prefs.widgetBgColorArgb = it }
        )
        setupColorRow(
            R.id.vwHighlightColorSwatch, R.id.tvHighlightColorSummary, R.id.btnPickHighlightColor,
            R.string.widget_highlight_color,
            { prefs.widgetHighlightColorArgb }, { prefs.widgetHighlightColorArgb = it }
        )
    }

    private fun setupColorRow(
        swatchId: Int, summaryId: Int, buttonId: Int, titleRes: Int,
        get: () -> Int, set: (Int) -> Unit
    ) {
        val swatch = findViewById<View>(swatchId)
        val summary = findViewById<TextView>(summaryId)
        fun sync() {
            val c = get()
            if (c == -1) {
                summary.text = getString(R.string.widget_color_default_summary, prefs.themePreset)
                summary.setTextColor(Color.parseColor("#888888"))
                swatch.setBackgroundColor(ThemeHelper.presetPrimary(this, prefs.themePreset))
            } else {
                summary.text = CustomColor.formatHex(c)
                summary.setTextColor(c)
                swatch.setBackgroundColor(c)
            }
        }
        sync()
        findViewById<Button>(buttonId).setOnClickListener {
            WidgetColorPicker.show(this, getString(titleRes), get()) { picked ->
                set(picked)
                sync()
                refreshPreview()
            }
        }
    }

    private fun setupHighlight() {
        val rg = findViewById<RadioGroup>(R.id.rgOptHighlight)
        if (prefs.widgetHighlightNext) {
            findViewById<RadioButton>(R.id.rbHlgNext).isChecked = true
        } else {
            findViewById<RadioButton>(R.id.rbHlgCurrent).isChecked = true
        }
        rg.setOnCheckedChangeListener { _, checkedId ->
            prefs.widgetHighlightNext = checkedId == R.id.rbHlgNext
            refreshPreview()
        }
    }

    private fun setupDateFormat() {
        val rg = findViewById<RadioGroup>(R.id.rgOptDateFormat)
        val ids = listOf(R.id.rbDf0, R.id.rbDf1, R.id.rbDf2, R.id.rbDf3, R.id.rbDf4, R.id.rbDf5)
        findViewById<RadioButton>(ids[prefs.widgetDateFormat.coerceIn(0, 5)]).isChecked = true
        rg.setOnCheckedChangeListener { _, checkedId ->
            prefs.widgetDateFormat = ids.indexOf(checkedId).coerceIn(0, 5)
            refreshPreview()
        }
    }

    private fun setupToggles() {
        fun bind(id: Int, get: () -> Boolean, set: (Boolean) -> Unit) {
            val cb = findViewById<CheckBox>(id)
            cb.isChecked = get()
            cb.setOnCheckedChangeListener { _, v ->
                set(v)
                refreshPreview()
            }
        }
        bind(R.id.cbOptHijri, { prefs.widgetShowHijri }, { prefs.widgetShowHijri = it })
        bind(R.id.cbOptLocation, { prefs.widgetShowLocation }, { prefs.widgetShowLocation = it })
    }

    /**
     * "Widget to display" (0.0.7): the original's multi-choice dialog.
     * The chosen set is the single source of truth for strip columns;
     * OK saves it, re-renders the preview and pushes it to the real
     * widgets (and the notification strip, same builder).
     */
    private fun setupWidgetShown() {
        val summary = findViewById<TextView>(R.id.tvWidgetShownSummary)
        fun sync() {
            val shown = prefs.widgetShownPrayers
            summary.text = if (shown.isEmpty()) getString(R.string.widget_shown_none)
            else WidgetShown.ALL.filter { it in shown }.joinToString(", ") { prayerName(it) }
        }
        sync()
        findViewById<Button>(R.id.btnWidgetShown).setOnClickListener {
            val checked = WidgetShown.ALL.map { it in prefs.widgetShownPrayers }.toBooleanArray()
            val names = WidgetShown.ALL.map { prayerName(it) }.toTypedArray()
            AlertDialog.Builder(this)
                .setTitle(R.string.widget_to_display)
                .setMultiChoiceItems(names, checked) { _, which, isChecked ->
                    checked[which] = isChecked
                }
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    prefs.widgetShownPrayers =
                        WidgetShown.ALL.filterIndexed { i, _ -> checked[i] }.toSet()
                    sync()
                    refreshPreview()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }
    }

    private fun prayerName(prayer: Prayer): String = PrayerLabels.name(this, prayer)

    private fun setupTextSize() {
        val rg = findViewById<RadioGroup>(R.id.rgOptTextSize)
        when (prefs.textSize) {
            "small" -> findViewById<RadioButton>(R.id.rbSizeSmall).isChecked = true
            "large" -> findViewById<RadioButton>(R.id.rbSizeLarge).isChecked = true
            else -> findViewById<RadioButton>(R.id.rbSizeMedium).isChecked = true
        }
        rg.setOnCheckedChangeListener { _, checkedId ->
            prefs.textSize = when (checkedId) {
                R.id.rbSizeSmall -> "small"
                R.id.rbSizeLarge -> "large"
                else -> "medium"
            }
            refreshPreview()
        }
    }

    private fun setupWidgetFont() {
        // Bundled fonts live in the strip layout (font resources in XML
        // need API 26+), so on older devices only the system font is
        // offered; layoutRes() falls back the same way.
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) {
            for (id in listOf(R.id.rbFontNotoSans, R.id.rbFontAmiri, R.id.rbFontKfgqpc, R.id.rbFontScheherazade)) {
                findViewById<RadioButton>(id).visibility = android.view.View.GONE
            }
        }
        val rg = findViewById<RadioGroup>(R.id.rgOptFont)
        val ids = mapOf(
            "system" to R.id.rbFontSystem,
            "noto_sans" to R.id.rbFontNotoSans,
            "amiri" to R.id.rbFontAmiri,
            "kfgqpc" to R.id.rbFontKfgqpc,
            "scheherazade" to R.id.rbFontScheherazade
        )
        findViewById<RadioButton>(
            ids[WidgetStripFont.fontOrDefault(prefs.widgetFont)] ?: R.id.rbFontSystem
        ).isChecked = true
        rg.setOnCheckedChangeListener { _, checkedId ->
            prefs.widgetFont = ids.entries.firstOrNull { it.value == checkedId }?.key ?: "system"
            refreshPreview()
        }
    }

    private fun setupWidgetFontWeight() {
        val rg = findViewById<RadioGroup>(R.id.rgOptFontWeight)
        when (WidgetStripFont.weightOrDefault(prefs.widgetFontWeight)) {
            "bold" -> findViewById<RadioButton>(R.id.rbWeightBold).isChecked = true
            "regular" -> findViewById<RadioButton>(R.id.rbWeightRegular).isChecked = true
            else -> findViewById<RadioButton>(R.id.rbWeightDefault).isChecked = true
        }
        rg.setOnCheckedChangeListener { _, checkedId ->
            prefs.widgetFontWeight = when (checkedId) {
                R.id.rbWeightBold -> "bold"
                R.id.rbWeightRegular -> "regular"
                else -> "default"
            }
            refreshPreview()
        }
    }

    private fun setupPerElementFonts() {
        setupElementFont(
            R.id.spOptFontTimes, R.id.rgOptWeightTimes,
            R.id.rbWeightTimesInherit, R.id.rbWeightTimesDefault, R.id.rbWeightTimesBold, R.id.rbWeightTimesRegular,
            { prefs.widgetFontTimes }, { prefs.widgetFontTimes = it },
            { prefs.widgetWeightTimes }, { prefs.widgetWeightTimes = it }
        )
        setupElementFont(
            R.id.spOptFontLabels, R.id.rgOptWeightLabels,
            R.id.rbWeightLabelsInherit, R.id.rbWeightLabelsDefault, R.id.rbWeightLabelsBold, R.id.rbWeightLabelsRegular,
            { prefs.widgetFontLabels }, { prefs.widgetFontLabels = it },
            { prefs.widgetWeightLabels }, { prefs.widgetWeightLabels = it }
        )
        setupElementFont(
            R.id.spOptFontHeader, R.id.rgOptWeightHeader,
            R.id.rbWeightHeaderInherit, R.id.rbWeightHeaderDefault, R.id.rbWeightHeaderBold, R.id.rbWeightHeaderRegular,
            { prefs.widgetFontHeader }, { prefs.widgetFontHeader = it },
            { prefs.widgetWeightHeader }, { prefs.widgetWeightHeader = it }
        )
    }

    private fun setupElementFont(
        spinnerId: Int, rgId: Int,
        inheritId: Int, defaultId: Int, boldId: Int, regularId: Int,
        getFont: () -> String?, setFont: (String?) -> Unit,
        getWeight: () -> String?, setWeight: (String?) -> Unit
    ) {
        val sp = findViewById<Spinner>(spinnerId)
        val keys: List<String?> = if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) {
            listOf(null, "system")
        } else {
            listOf(null, "system", "noto_sans", "amiri", "kfgqpc", "scheherazade")
        }
        val labels = keys.map { key ->
            when (key) {
                null -> getString(R.string.widget_follow_global)
                "system" -> getString(R.string.widget_font_system)
                "noto_sans" -> getString(R.string.widget_font_noto_sans)
                "amiri" -> getString(R.string.widget_font_amiri)
                "kfgqpc" -> getString(R.string.widget_font_kfgqpc)
                "scheherazade" -> getString(R.string.widget_font_scheherazade)
                else -> key
            }
        }
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        val curFont = getFont()
        val selIdx = keys.indexOf(if (curFont.isNullOrEmpty()) null else curFont).coerceAtLeast(0)
        sp.setSelection(selIdx)
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, pos: Int, id: Long) {
                val chosen = keys[pos]
                val normalizedPrev = getFont()?.takeIf { it.isNotEmpty() }
                if (chosen != normalizedPrev) {
                    setFont(chosen)
                    refreshPreview()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        val rg = findViewById<RadioGroup>(rgId)
        val curWeight = getWeight()?.takeIf { it.isNotEmpty() }
        val checkedId = when (curWeight) {
            "default" -> defaultId
            "bold" -> boldId
            "regular" -> regularId
            else -> inheritId
        }
        findViewById<RadioButton>(checkedId).isChecked = true
        rg.setOnCheckedChangeListener { _, id ->
            val next = when (id) {
                defaultId -> "default"
                boldId -> "bold"
                regularId -> "regular"
                else -> null
            }
            setWeight(next)
            refreshPreview()
        }
    }

    private fun setupClock() {
        val rg = findViewById<RadioGroup>(R.id.rgOptClock)
        if (prefs.widgetClock24) {
            findViewById<RadioButton>(R.id.rbClock24).isChecked = true
        } else {
            findViewById<RadioButton>(R.id.rbClock12).isChecked = true
        }
        rg.setOnCheckedChangeListener { _, checkedId ->
            prefs.widgetClock24 = checkedId == R.id.rbClock24
            refreshPreview()
        }
    }

    private fun setupLabelLang() {
        val sp = findViewById<Spinner>(R.id.spOptLabelLang)
        val options = WidgetLabels.LANGS
        val labels = options.map { code ->
            if (code == "system") getString(R.string.widget_label_system)
            else {
                val opt = AppLocale.LANGUAGES.firstOrNull { it.code == code }
                if (opt != null) AppLocale.displayName(opt) else code
            }
        }
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        sp.setSelection(options.indexOf(prefs.widgetLabelLang).coerceIn(0, options.size - 1))
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, pos: Int, id: Long) {
                val v = options[pos]
                if (v != prefs.widgetLabelLang) {
                    prefs.widgetLabelLang = v
                    refreshPreview()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    /**
     * Indonesian spelling (0.0.10): EBI (Baku) vs Kemenag — the same
     * pref as Settings, live preview refresh, no restart. The preview
     * renders through the strip path, so it shows custom names too.
     */
    private fun setupIdSpelling() {
        val sp = findViewById<Spinner>(R.id.spOptIdSpelling)
        val options = listOf(WidgetLabels.SPELLING_EBI, WidgetLabels.SPELLING_KEMENAG)
        val names = listOf(
            getString(R.string.id_spelling_ebi),
            getString(R.string.id_spelling_kemenag)
        )
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, names)
        sp.setSelection(options.indexOf(prefs.idSpelling).coerceAtLeast(0))
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, pos: Int, id: Long) {
                val v = options[pos]
                if (v != prefs.idSpelling) {
                    prefs.idSpelling = v
                    refreshPreview()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    /**
     * "Reset widget" (0.0.7): one tap restores ALL widget settings to
     * defaults (Prefs.resetWidgetSettings), behind a confirmation
     * dialog so it can't be hit by accident. The activity restarts
     * fresh so every control re-reads the reset prefs — NOT recreate():
     * recreate() restores the old controls' view state after onCreate,
     * and the change listeners write those stale values back over the
     * reset prefs (weight and label language survived the reset that
     * way). A fresh start has no saved state to restore.
     */
    private fun setupResetWidget() {
        findViewById<Button>(R.id.btnResetWidget).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.reset_widget_title)
                .setMessage(R.string.reset_widget_message)
                .setPositiveButton(R.string.reset_widget) { _, _ ->
                    prefs.resetWidgetSettings()
                    finish()
                    startActivity(intent)
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }
    }
}
