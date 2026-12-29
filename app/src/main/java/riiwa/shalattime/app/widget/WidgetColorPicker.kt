package riiwa.shalattime.app.widget

import android.app.AlertDialog
import android.content.Context
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import riiwa.shalattime.app.R

/**
 * Shared HSV + hex color picker dialog (0.0.7).
 *
 * One picker, reused by all three widget color rows (text, background,
 * highlight) in the widget options — and the same design as the app
 * accent picker in Settings. [currentArgb] of -1 means "Default" and
 * opens the dialog on the theme green; OK calls [onPicked] with the
 * chosen ARGB color (or -1 when the user taps "Use default").
 */
object WidgetColorPicker {

    fun show(
        context: Context,
        title: String,
        currentArgb: Int,
        onPicked: (Int) -> Unit
    ) {
        val pad = (16 * context.resources.displayMetrics.density).toInt()
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        fun label(text: String) = TextView(context).apply {
            this.text = text
            textSize = 14f
        }
        fun slider(max: Int, progress: Int) =
            android.widget.SeekBar(context).apply {
                this.max = max
                this.progress = progress
            }
        val start = if (currentArgb != -1) currentArgb else 0xFF43A047.toInt()
        val (h0, s0, v0) = CustomColor.argbToHsv(start)
        val sbHue = slider(360, h0.toInt())
        val sbSat = slider(100, s0.toInt())
        val sbVal = slider(100, v0.toInt())
        val etHex = EditText(context).apply {
            hint = "#RRGGBB"
            inputType = android.text.InputType.TYPE_CLASS_TEXT
        }
        val preview = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (48 * context.resources.displayMetrics.density).toInt()
            ).apply { topMargin = pad / 2 }
        }
        fun currentHsv() = CustomColor.hsvToArgb(
            sbHue.progress.toFloat(), sbSat.progress.toFloat(), sbVal.progress.toFloat()
        )
        fun refreshFromSliders() {
            val c = currentHsv()
            preview.setBackgroundColor(c)
            etHex.setText(CustomColor.formatHex(c))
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
        layout.addView(label(context.getString(R.string.color_hue))); layout.addView(sbHue)
        layout.addView(label(context.getString(R.string.color_saturation))); layout.addView(sbSat)
        layout.addView(label(context.getString(R.string.color_value))); layout.addView(sbVal)
        layout.addView(preview)
        layout.addView(etHex)
        refreshFromSliders()
        AlertDialog.Builder(context)
            .setTitle(title)
            .setView(layout)
            .setPositiveButton(R.string.color_apply) { _, _ ->
                val typed = etHex.text.toString()
                val fromHex = CustomColor.parseHex(typed)
                when {
                    fromHex != null -> onPicked(fromHex)
                    typed.isBlank() -> onPicked(currentHsv())
                    else -> Toast.makeText(
                        context, R.string.color_invalid_hex, Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNeutralButton(R.string.widget_color_default) { _, _ -> onPicked(-1) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
