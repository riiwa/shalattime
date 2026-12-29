package riiwa.shalattime.app.widget

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import riiwa.shalattime.app.R
import riiwa.shalattime.app.ThemeHelper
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
 * the activity is never recreated, the ScrollView keeps its position,
 * and the strip columns are fixed-weight with INVISIBLE (never GONE)
 * slots, so toggling an option cannot move anything else. The same
 * change is pushed to the real widgets via WidgetRefresh.updateAll,
 * so options apply live without removing and re-adding the widget.
 *
 * Color picker: the original APK's model (19 Material groups in a grid
 * + a variant SeekBar, stored as a `Group_Variant` seal) re-implemented
 * here — see MaterialColors. "Default" follows the theme preset.
 */
class WidgetPreviewActivity : AppCompatActivity() {
    private lateinit var prefs: Prefs
    private lateinit var scroll: ScrollView
    private lateinit var previewContainer: FrameLayout
    private var selectedGroup = 9 // Green
    private var selectedVariant = 5 // 500
    private var applyingProgrammatic = false

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_widget_options)
        prefs = Prefs(this)
        scroll = findViewById(R.id.scrollOptions)
        previewContainer = findViewById(R.id.previewContainer)

        // Restore the picker's selection from the stored color, if any.
        MaterialColors.parseName(prefs.widgetColorName)?.let {
            selectedGroup = it.first
            selectedVariant = it.second
        }

        setupBackground()
        setupOpacity()
        setupColorPicker()
        setupCustomColor()
        setupHighlight()
        setupDateFormat()
        setupToggles()
        setupTextSize()
        setupClock()
        setupLabelLang()
        refreshPreview()
    }

    /** Re-render the preview in place; keep the scroll position. */
    private fun refreshPreview() {
        val y = scroll.scrollY
        previewContainer.removeAllViews()
        val views = StripWidget.buildRemoteViews(this)
        previewContainer.addView(views.apply(this, previewContainer))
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

    private fun setupColorPicker() {
        val grid = findViewById<GridLayout>(R.id.gridColors)
        val swatches = mutableListOf<View>()
        for (g in MaterialColors.GROUPS.indices) {
            val swatch = View(this).apply {
                val size = (48 * resources.displayMetrics.density).toInt()
                layoutParams = GridLayout.LayoutParams().apply {
                    width = size
                    height = size
                    setMargins(6, 6, 6, 6)
                }
                setBackgroundColor(MaterialColors.colorFor(g, 5))
                setOnClickListener {
                    selectedGroup = g
                    applyColor()
                    markSelectedSwatch(swatches)
                }
            }
            swatches.add(swatch)
            grid.addView(swatch)
        }
        markSelectedSwatch(swatches)
        val sbVariant = findViewById<SeekBar>(R.id.sbVariant)
        sbVariant.progress = selectedVariant
        sbVariant.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                selectedVariant = progress
                applyColor()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })
        findViewById<Button>(R.id.btnColorDefault).setOnClickListener {
            prefs.widgetColorArgb = -1
            prefs.customAccentArgb = -1
            prefs.widgetColorName = "Default"
            syncColorSummary()
            refreshPreview()
        }
        syncColorSummary()
    }

    /**
     * Full custom color picker (0.0.5): HSV sliders + hex input,
     * alongside the Material grid. The chosen color applies to the
     * widget background/highlight (widgetColorArgb) AND the app theme
     * accent (customAccentArgb), and both persist across restarts and
     * widget re-adds because they live in prefs and are read back in
     * onCreate/onUpdate. Reopening restores the HSV sliders + hex
     * from the stored color — the old grid-only restore reset a
     * custom color to Green.
     */
    private fun setupCustomColor() {
        val sbHue = findViewById<SeekBar>(R.id.sbHue)
        val sbSat = findViewById<SeekBar>(R.id.sbSat)
        val sbVal = findViewById<SeekBar>(R.id.sbVal)
        val etHex = findViewById<EditText>(R.id.etHex)
        val preview = findViewById<View>(R.id.vwCustomPreview)

        val stored = prefs.widgetColorArgb
        if (stored != -1) {
            val (h, s, v) = CustomColor.argbToHsv(stored)
            sbHue.progress = h.toInt()
            sbSat.progress = s.toInt()
            sbVal.progress = v.toInt()
            etHex.setText(CustomColor.formatHex(stored))
            preview.setBackgroundColor(stored)
        } else {
            sbHue.progress = 140
            sbSat.progress = 60
            sbVal.progress = 55
            val c = CustomColor.hsvToArgb(140f, 60f, 55f)
            preview.setBackgroundColor(c)
            etHex.setText(CustomColor.formatHex(c))
        }

        fun currentHsv() = CustomColor.hsvToArgb(
            sbHue.progress.toFloat(), sbSat.progress.toFloat(), sbVal.progress.toFloat()
        )
        val listener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                val c = currentHsv()
                preview.setBackgroundColor(c)
                etHex.setText(CustomColor.formatHex(c))
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        }
        sbHue.setOnSeekBarChangeListener(listener)
        sbSat.setOnSeekBarChangeListener(listener)
        sbVal.setOnSeekBarChangeListener(listener)

        findViewById<Button>(R.id.btnApplyCustomColor).setOnClickListener {
            val typed = etHex.text.toString()
            val fromHex = CustomColor.parseHex(typed)
            when {
                fromHex != null -> {
                    val (h, s, v) = CustomColor.argbToHsv(fromHex)
                    sbHue.progress = h.toInt()
                    sbSat.progress = s.toInt()
                    sbVal.progress = v.toInt()
                    applyCustomColor(fromHex)
                }
                typed.isBlank() -> applyCustomColor(currentHsv())
                else -> Toast.makeText(this, R.string.color_invalid_hex, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun applyCustomColor(color: Int) {
        prefs.widgetColorArgb = color
        prefs.customAccentArgb = color
        prefs.widgetColorName = "Custom ${CustomColor.formatHex(color)}"
        syncColorSummary()
        refreshPreview()
    }

    private fun markSelectedSwatch(swatches: List<View>) {
        for ((i, v) in swatches.withIndex()) {
            v.alpha = if (i == selectedGroup && prefs.widgetColorArgb != -1) 1.0f else 0.55f
            // Selected swatch gets a white outline via elevation + full alpha.
            v.elevation = if (i == selectedGroup) 8f else 0f
        }
    }

    private fun applyColor() {
        prefs.widgetColorArgb = MaterialColors.colorFor(selectedGroup, selectedVariant)
        prefs.widgetColorName = MaterialColors.nameFor(selectedGroup, selectedVariant)
        syncColorSummary()
        refreshPreview()
    }

    private fun syncColorSummary() {
        val summary = findViewById<TextView>(R.id.tvColorSummary)
        if (prefs.widgetColorArgb == -1) {
            summary.text = getString(R.string.widget_color_default_summary, prefs.themePreset)
            summary.setTextColor(Color.parseColor("#888888"))
        } else {
            summary.text = prefs.widgetColorName.replace("_", " ")
            summary.setTextColor(prefs.widgetColorArgb)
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
        bind(R.id.cbOptSunrise, { prefs.widgetShowSunrise }, { prefs.widgetShowSunrise = it })
        bind(R.id.cbOptDuha, { prefs.widgetShowDuha }, { prefs.widgetShowDuha = it })
        bind(R.id.cbOptHijri, { prefs.widgetShowHijri }, { prefs.widgetShowHijri = it })
        bind(R.id.cbOptLocation, { prefs.widgetShowLocation }, { prefs.widgetShowLocation = it })
    }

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
        val rg = findViewById<RadioGroup>(R.id.rgOptLabelLang)
        when (prefs.widgetLabelLang) {
            "id" -> findViewById<RadioButton>(R.id.rbLabelId).isChecked = true
            "en" -> findViewById<RadioButton>(R.id.rbLabelEn).isChecked = true
            else -> findViewById<RadioButton>(R.id.rbLabelSystem).isChecked = true
        }
        rg.setOnCheckedChangeListener { _, checkedId ->
            prefs.widgetLabelLang = when (checkedId) {
                R.id.rbLabelId -> "id"
                R.id.rbLabelEn -> "en"
                else -> "system"
            }
            refreshPreview()
        }
    }
}
