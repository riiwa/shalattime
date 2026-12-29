package riiwa.shalattime.app.qibla

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import riiwa.shalattime.app.ThemeHelper
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Clean circular Qibla dial (0.0.5), drawn with Canvas — no Compose,
 * no image assets, so it works in the manual aapt2 build.
 *
 * Rendering follows hassaanjamil/hj-qibla-compass (Apache-2.0): the dial
 * (ticks + cardinal letters + Kaaba marker) rotates by −azimuth so the
 * marker stays fixed to the real world, and the marker sits at the
 * Qibla bearing on the dial. A fixed accent triangle at the top marks
 * the device's heading direction. Rotation is unwrapped through
 * 0°/360° ([QiblaCompassState.sanitizeRotation]) so the dial never
 * spins backwards across north.
 *
 * The Kaaba is a small black square with a gold band, drawn at the
 * bearing angle near the rim. With no heading yet the dial sits static
 * at north; the activity hides this view entirely when the device has
 * no compass sensor at all.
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

    private val night = ThemeHelper.isNight(context)
    private val accent = resolveThemeColor(
        com.google.android.material.R.attr.colorPrimary, 0xFF2E7D32.toInt()
    )
    private val textColor = if (night) 0xFFE0E0E0.toInt() else 0xFF1A1A1A.toInt()
    private val mutedColor = if (night) 0xFF9E9E9E.toInt() else 0xFF757575.toInt()
    private val dialBg = if (night) 0xFF1F1F1F.toInt() else 0xFFF5F5F5.toInt()

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = dialBg
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        style = Paint.Style.STROKE
        strokeWidth = 3f * resources.displayMetrics.density
    }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedColor
        style = Paint.Style.STROKE
        strokeWidth = 2f * resources.displayMetrics.density
    }
    private val majorTickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        style = Paint.Style.STROKE
        strokeWidth = 3f * resources.displayMetrics.density
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textAlign = Paint.Align.CENTER
    }
    private val northPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val pointerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        style = Paint.Style.FILL
    }
    private val kaabaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.FILL
    }
    private val kaabaBandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFC9A227.toInt()
        style = Paint.Style.FILL
    }
    private val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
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

        // Dial face + border.
        canvas.drawCircle(cx, cy, radius, bgPaint)
        canvas.drawCircle(cx, cy, radius, borderPaint)

        canvas.save()
        canvas.rotate(dialRotation, cx, cy)

        // Ticks every 15°; longer + stronger at the cardinals.
        for (deg in 0 until 360 step 15) {
            val rad = Math.toRadians(deg.toDouble())
            val major = deg % 90 == 0
            val inner = radius - (if (major) 18f else 10f) * density
            val paint = if (major) majorTickPaint else tickPaint
            canvas.drawLine(
                (cx + sin(rad) * radius).toFloat(),
                (cy - cos(rad) * radius).toFloat(),
                (cx + sin(rad) * inner).toFloat(),
                (cy - cos(rad) * inner).toFloat(),
                paint
            )
        }

        // Cardinal letters on the dial (N accent, E/S/W plain).
        val letterSize = radius * 0.16f
        textPaint.textSize = letterSize
        northPaint.textSize = letterSize
        val letters = listOf("N" to 0f, "E" to 90f, "S" to 180f, "W" to 270f)
        for ((letter, deg) in letters) {
            val rad = Math.toRadians(deg.toDouble())
            val x = cx + sin(rad) * (radius - 34f * density)
            val y = cy - cos(rad) * (radius - 34f * density)
            val paint = if (letter == "N") northPaint else textPaint
            canvas.drawText(letter, x.toFloat(), (y + letterSize * 0.35f).toFloat(), paint)
        }

        // Kaaba marker at the bearing, near the rim.
        canvas.save()
        canvas.rotate(qiblaBearing, cx, cy)
        val k = 11f * density // half-size of the Kaaba square
        val ky = cy - radius + 52f * density
        canvas.drawRect(RectF(cx - k, ky - k, cx + k, ky + k), kaabaPaint)
        canvas.drawRect(RectF(cx - k, ky - k, cx + k, ky - k + 4f * density), kaabaBandPaint)
        canvas.restore()

        canvas.restore()

        // Fixed heading pointer at the top (device faces this way).
        val p = 10f * density
        val py = cy - radius + 2f * density
        val path = android.graphics.Path().apply {
            moveTo(cx - p, py)
            lineTo(cx + p, py)
            lineTo(cx, py + 14f * density)
            close()
        }
        canvas.drawPath(path, pointerPaint)

        // Center dot.
        canvas.drawCircle(cx, cy, 5f * density, centerPaint)
    }
}
