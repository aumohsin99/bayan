package io.github.aumohsin99.bayan.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import kotlin.math.min

/**
 * Round bin shown at the bottom of the screen while a recording is dragged (drag-to-trash cancel).
 * Colors come from the same theme tokens as the bubble (O48). It lives in its own overlay window
 * that never takes touches; the bubble is dropped onto it to discard the recording.
 */
class TrashTargetView(context: Context) : View(context) {

    var colors: BubbleColors? = null
        set(value) {
            field = value
            invalidate()
        }

    /** True while the bubble is over the bin: the bin grows and switches to the error colors. */
    var active: Boolean = false
        private set

    private val density = resources.displayMetrics.density
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()

    init {
        visibility = INVISIBLE
    }

    /** Fades and scales the bin in over 150 ms. */
    fun appear() {
        animate().cancel()
        visibility = VISIBLE
        alpha = 0f
        scaleX = APPEAR_SCALE
        scaleY = APPEAR_SCALE
        animate()
            .alpha(1f)
            .scaleX(currentScale())
            .scaleY(currentScale())
            .setDuration(150)
            .start()
    }

    /** Switches between the normal and the "bubble is over me" look (scales to 1.25x). */
    fun setActive(value: Boolean) {
        if (value == active) return
        active = value
        invalidate()
        animate()
            .scaleX(currentScale())
            .scaleY(currentScale())
            .setDuration(120)
            .start()
    }

    /** Hides the bin right away and resets it for the next drag. */
    fun dismiss() {
        animate().cancel()
        active = false
        visibility = INVISIBLE
    }

    private fun currentScale(): Float = if (active) ACTIVE_SCALE else 1f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val c = colors ?: return
        val cx = width / 2f
        val cy = height / 2f
        // Window is 80dp; the circle is 64dp, so 1.25x still fits inside the window.
        val r = min(width, height) * 0.4f
        val ringWidth = 1.5f * density

        fillPaint.color = if (active) c.error else c.surface
        canvas.drawCircle(cx, cy, r, fillPaint)
        if (!active) {
            strokePaint.strokeWidth = ringWidth
            strokePaint.color = c.border
            canvas.drawCircle(cx, cy, r - ringWidth / 2f, strokePaint)
        }

        // Bin glyph: lid, handle, tapered body and two inner lines.
        strokePaint.color = if (active) c.onError else c.text
        strokePaint.strokeWidth = 2f * density
        canvas.drawLine(cx - r * 0.45f, cy - r * 0.28f, cx + r * 0.45f, cy - r * 0.28f, strokePaint)
        path.reset()
        path.moveTo(cx - r * 0.15f, cy - r * 0.28f)
        path.lineTo(cx - r * 0.15f, cy - r * 0.44f)
        path.lineTo(cx + r * 0.15f, cy - r * 0.44f)
        path.lineTo(cx + r * 0.15f, cy - r * 0.28f)
        canvas.drawPath(path, strokePaint)
        path.reset()
        path.moveTo(cx - r * 0.36f, cy - r * 0.28f)
        path.lineTo(cx - r * 0.30f, cy + r * 0.42f)
        path.lineTo(cx + r * 0.30f, cy + r * 0.42f)
        path.lineTo(cx + r * 0.36f, cy - r * 0.28f)
        canvas.drawPath(path, strokePaint)
        canvas.drawLine(cx - r * 0.14f, cy - r * 0.08f, cx - r * 0.14f, cy + r * 0.26f, strokePaint)
        canvas.drawLine(cx + r * 0.14f, cy - r * 0.08f, cx + r * 0.14f, cy + r * 0.26f, strokePaint)
    }

    private companion object {
        const val ACTIVE_SCALE = 1.25f
        const val APPEAR_SCALE = 0.6f
    }
}
