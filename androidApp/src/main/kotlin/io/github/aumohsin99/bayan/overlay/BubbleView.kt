package io.github.aumohsin99.bayan.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.min

/** Bubble colors converted from theme Palette tokens (O48). Every value is ARGB Int. */
data class BubbleColors(
    val bubbleFill: Int,
    val bubbleRing: Int,
    val bubbleShadow: Int,
    val recording: Int,
    val onRecording: Int,
    val error: Int,
    val onError: Int,
    val surface: Int,
    val primary: Int,
    val onPrimary: Int,
    val text: Int,
    val border: Int,
)

/**
 * The round mic bubble (O43 states). Plain Android View drawn on a Canvas.
 * The view is 8dp larger than the bubble on every side so the recording pulse and shadow fit.
 */
class BubbleView(context: Context) : View(context) {

    enum class Visual { Idle, Recording, Processing, Failed, Done }

    var colors: BubbleColors? = null
        set(value) {
            field = value
            invalidate()
        }

    var visual: Visual = Visual.Idle
        private set

    /** Shown inside the bubble while recording, e.g. "0:42". */
    var elapsedText: String = ""
        set(value) {
            field = value
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private val padPx = 8f * density
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val arcRect = RectF()

    /** Live mic level 0..1 and whether Android muted the mic. Drives the wave while recording. */
    private var micLevel = 0f
    private var micSilenced = false
    private val waveWeights = floatArrayOf(0.5f, 0.8f, 1f, 0.8f, 0.5f)
    private var pulse = 0f
    private var spin = 0f
    private var pulseAnimator: ValueAnimator? = null
    private var spinAnimator: ValueAnimator? = null

    init {
        // Software layer so the shadow layer renders on every device.
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    /** Called about every 100 ms while recording. A flat wave means no voice; red means Android muted the mic. */
    fun setMicLevel(level: Float, silenced: Boolean) {
        if (level == micLevel && silenced == micSilenced) return
        micLevel = level
        micSilenced = silenced
        invalidate()
    }

    fun setVisual(next: Visual) {
        if (next == visual) return
        visual = next
        syncAnimations()
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        syncAnimations()
    }

    override fun onDetachedFromWindow() {
        stopPulse()
        stopSpin()
        super.onDetachedFromWindow()
    }

    private fun syncAnimations() {
        if (!isAttachedToWindow) return
        if (visual == Visual.Recording) startPulse() else stopPulse()
        if (visual == Visual.Processing) startSpin() else stopSpin()
    }

    private fun startPulse() {
        if (pulseAnimator != null) return
        pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1200
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            interpolator = LinearInterpolator()
            addUpdateListener {
                pulse = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun stopPulse() {
        pulseAnimator?.cancel()
        pulseAnimator = null
        pulse = 0f
    }

    private fun startSpin() {
        if (spinAnimator != null) return
        spinAnimator = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 900
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            interpolator = LinearInterpolator()
            addUpdateListener {
                spin = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun stopSpin() {
        spinAnimator?.cancel()
        spinAnimator = null
        spin = 0f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val c = colors ?: return
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f - padPx
        val ringWidth = (if (visual == Visual.Failed) 3f else 2f) * density

        // Pulsing halo while recording
        if (visual == Visual.Recording) {
            fillPaint.color = c.recording
            fillPaint.alpha = ((1f - pulse) * 110).toInt()
            canvas.drawCircle(cx, cy, r + padPx * pulse, fillPaint)
            fillPaint.alpha = 255
        }

        // Body with shadow (O-visual: bubbleShadow token)
        fillPaint.color = bodyColor(c)
        fillPaint.setShadowLayer(3f * density, 0f, 1.5f * density, c.bubbleShadow)
        canvas.drawCircle(cx, cy, r, fillPaint)
        fillPaint.clearShadowLayer()

        // Ring: red for a failed recording, otherwise the normal ring
        strokePaint.strokeWidth = ringWidth
        strokePaint.color = if (visual == Visual.Failed) c.error else c.bubbleRing
        canvas.drawCircle(cx, cy, r - ringWidth / 2f, strokePaint)

        when (visual) {
            Visual.Idle -> drawMic(canvas, cx, cy, r * 0.9f, c.onPrimary)
            Visual.Recording -> {
                drawText(canvas, elapsedText, cx, cy - r * 0.22f, 11f * density, c.onRecording)
                drawWave(canvas, cx, cy + r * 0.38f, r * 0.55f, c)
            }
            Visual.Processing -> drawSpinner(canvas, cx, cy, r * 0.5f, c.onPrimary)
            Visual.Failed -> drawText(canvas, "!", cx, cy, r * 1.25f, c.error)
            Visual.Done -> drawCheck(canvas, cx, cy, r * 0.5f, c.onPrimary)
        }
    }

    private fun bodyColor(c: BubbleColors): Int = when (visual) {
        Visual.Recording -> c.recording
        Visual.Failed -> c.surface
        else -> c.bubbleFill
    }

    private fun drawMic(canvas: Canvas, cx: Float, cy: Float, s: Float, color: Int) {
        fillPaint.color = color
        canvas.drawRoundRect(
            cx - s * 0.18f, cy - s * 0.45f, cx + s * 0.18f, cy + s * 0.08f,
            s * 0.18f, s * 0.18f, fillPaint,
        )
        strokePaint.color = color
        strokePaint.strokeWidth = 2f * density
        arcRect.set(cx - s * 0.3f, cy - s * 0.3f, cx + s * 0.3f, cy + s * 0.3f)
        canvas.drawArc(arcRect, 0f, 180f, false, strokePaint)
        canvas.drawLine(cx, cy + s * 0.3f, cx, cy + s * 0.42f, strokePaint)
        canvas.drawLine(cx - s * 0.14f, cy + s * 0.42f, cx + s * 0.14f, cy + s * 0.42f, strokePaint)
    }

    /** Five bars around the centre line. Heights follow the mic level; with no voice they stay flat. */
    private fun drawWave(canvas: Canvas, cx: Float, cy: Float, halfWidth: Float, c: BubbleColors) {
        strokePaint.color = if (micSilenced) c.error else c.onRecording
        strokePaint.strokeWidth = 2f * density
        val gain = (micLevel * 2.5f).coerceIn(0f, 1f)
        val maxHalfHeight = 4f * density
        val step = halfWidth * 2f / (waveWeights.size - 1)
        waveWeights.forEachIndexed { i, weight ->
            val x = cx - halfWidth + step * i
            val h = if (micSilenced) 0f else gain * weight * maxHalfHeight
            canvas.drawLine(x, cy - h, x, cy + h, strokePaint)
        }
    }

    private fun drawSpinner(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        strokePaint.color = color
        strokePaint.strokeWidth = 3f * density
        arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius)
        canvas.drawArc(arcRect, spin, 270f, false, strokePaint)
    }

    private fun drawCheck(canvas: Canvas, cx: Float, cy: Float, s: Float, color: Int) {
        strokePaint.color = color
        strokePaint.strokeWidth = 3f * density
        canvas.drawLine(cx - s, cy, cx - s / 3f, cy + s * 0.7f, strokePaint)
        canvas.drawLine(cx - s / 3f, cy + s * 0.7f, cx + s, cy - s * 0.6f, strokePaint)
    }

    private fun drawText(canvas: Canvas, text: String, cx: Float, cy: Float, size: Float, color: Int) {
        textPaint.color = color
        textPaint.textSize = size
        val fm = textPaint.fontMetrics
        canvas.drawText(text, cx, cy - (fm.ascent + fm.descent) / 2f, textPaint)
    }
}
