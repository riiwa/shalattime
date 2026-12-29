package riiwa.shalattime.app.qibla

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import riiwa.shalattime.app.ThemeHelper
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Qibla dial, simplified in 0.0.6 to match the original APK's compass
 * tab (live reference: `screenshots/original-apk/compass-tab.png`):
 * just N/E/S/W letters, four diagonal ticks, a small north triangle,
 * and one green needle pointing at the Qibla bearing. No circle
 * border, no 15° ticks, no Kaaba marker, no degree readout, no
 * distance text — the 0.0.5 dial over-built all of that.
 *
 * The dial (letters + ticks + north triangle + needle) rotates by
 * −azimuth so the needle stays fixed to the real world; with no
 * compass sensor the dial sits static north-up and the needle points
 * at the bearing. Rotation is unwrapped through 0°/360°
 * ([QiblaCompassState.sanitizeRotation]) so the dial never spins
 * backwards across north. Drawn with Canvas — no Compose, no image
 * assets, so it works in the manual aapt2 build.
 */
class QiblaCompassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    /** Qibla bearing in degrees, 0-360. */
    var qiblaBearing: Float = 0f
        set(value) {
            field = QiblaCompassState.normalizeDegrees(value)
            invalidate()
        }

    /** Last smoothed dial rotation (unwrapped, may run past ±360). */
    var dialRotation: Float = 0f
        private set

    private val accent = resolveThemeColor(
        com.google.android.material.R.attr.colorPrimary, 0xFF2E7D32.toInt()
    )
    private val textColor = if (ThemeHelper.isNight(context)) 0xFFE0E0E0.toInt() else 0xFF1A1A1A.toInt()
    private val mutedColor = if (ThemeHelper.isNight(context)) 0xFF9E9E9E.toInt() else 0xFF757575.toInt()

    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedColor
        style = Paint.Style.STROKE
        strokeWidth = 2f * resources.displayMetrics.density
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textAlign = Paint.Align.CENTER
    }
    private val needlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        style = Paint.Style.FILL
    }
    private val northPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        style = Paint.Style.FILL
    }

    private fun resolveThemeColor(attr: Int, fallback: Int): Int {
        val tv = TypedValue()
        return if (context.theme.resolveAttribute(attr, tv, true)) tv.data else fallback
    }

    /** Feed a new device heading (0-360, 0 = north); unwraps + redraws. */
    fun setAzimuth(azimuth: Float) {
        val target = QiblaCompassState.dialRotation(azimuth)
        dialRotation = QiblaCompassState.sanitizeRotation(target, dialRotation)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = min(width, height) / 2f - 4f * resources.displayMetrics.density
        if (radius <= 0f) return
        val density = resources.displayMetrics.density

        canvas.save()
        canvas.rotate(dialRotation, cx, cy)

        // Four diagonal ticks only (the original has no 15° ticks).
        val tickLen = 22f * density
        for (deg in listOf(45f, 135f, 225f, 315f)) {
            val rad = Math.toRadians(deg.toDouble())
            val inner = radius - tickLen
            canvas.drawLine(
                (cx + sin(rad) * radius).toFloat(),
                (cy - cos(rad) * radius).toFloat(),
                (cx + sin(rad) * inner).toFloat(),
                (cy - cos(rad) * inner).toFloat(),
                tickPaint
            )
        }

        // Cardinal letters on the dial.
        val letterSize = radius * 0.17f
        textPaint.textSize = letterSize
        val letters = listOf("N" to 0f, "E" to 90f, "S" to 180f, "W" to 270f)
        for ((letter, deg) in letters) {
            val rad = Math.toRadians(deg.toDouble())
            val x = cx + sin(rad) * (radius - 40f * density)
            val y = cy - cos(rad) * (radius - 40f * density)
            canvas.drawText(letter, x.toFloat(), (y + letterSize * 0.35f).toFloat(), textPaint)
        }

        // Small north triangle above N (the original's ▲).
        val tri = 9f * density
        val triY = cy - radius + 8f * density
        canvas.drawPath(android.graphics.Path().apply {
            moveTo(cx - tri, triY + tri * 1.4f)
            lineTo(cx + tri, triY + tri * 1.4f)
            lineTo(cx, triY)
            close()
        }, northPaint)

        // The needle: one long green triangle from the centre toward
        // the Qibla bearing (replaces the 0.0.5 Kaaba square).
        canvas.save()
        canvas.rotate(qiblaBearing, cx, cy)
        val halfBase = 13f * density
        val tipY = cy - radius + 26f * density
        canvas.drawPath(android.graphics.Path().apply {
            moveTo(cx - halfBase, cy)
            lineTo(cx + halfBase, cy)
            lineTo(cx, tipY)
            close()
        }, needlePaint)
        canvas.restore()

        canvas.restore()
    }
}
