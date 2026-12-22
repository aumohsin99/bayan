package io.github.aumohsin99.bayan.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import io.github.aumohsin99.bayan.recording.RecorderService
import io.github.aumohsin99.bayan.theme.ThemeRepository
import io.github.aumohsin99.bayan.theme.Themes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt

/** What the bubble shows. Mapped from RecorderState and the latest recording by the service. */
sealed class BubbleState {
    object Idle : BubbleState()
    data class Recording(val startedAt: Long) : BubbleState()
    object Processing : BubbleState()

    /** O43: red "!" bubble. [reason] is shown in plain words in the Retry/Discard panel. */
    data class Failed(val id: String, val reason: String? = null) : BubbleState()
    object Done : BubbleState()
}

/**
 * Owns the floating bubble window, the trash target and the small Retry/Discard panel (O43).
 * Uses TYPE_ACCESSIBILITY_OVERLAY, so no SYSTEM_ALERT_WINDOW permission is needed.
 * Tap: Idle starts recording, Recording stops it.
 * Drag: moves the bubble and snaps it to the nearest screen edge on release. While recording, a
 * bin appears at the bottom; dropping the bubble on it discards the recording (nothing is sent to the AI).
 */
class BubbleController(
    private val context: Context,
    private val themeRepository: ThemeRepository,
    private val onRetry: (String) -> Unit,
    private val onDiscard: (String) -> Unit,
) {
    private val density = context.resources.displayMetrics.density
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private val bubbleSize = dp(56)
    private val viewSize = bubbleSize + 2 * dp(8)
    private val bubbleView = BubbleView(context)
    private val bubbleParams = overlayParams(viewSize, viewSize, Gravity.END or Gravity.CENTER_VERTICAL)
    private var bubbleAttached = false

    // Trash target: 80dp window around a 64dp bin whose bottom edge sits 48dp above the screen bottom.
    private val trashWindowSize = dp(80)
    private val trashRadius = dp(32)
    private val trashBottomGap = dp(48)
    private val trashZoneRadius = dp(90).toFloat()
    private val trashView = TrashTargetView(context)
    private val trashParams = overlayParams(trashWindowSize, trashWindowSize, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
        .apply {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            y = trashBottomGap - (trashWindowSize - 2 * trashRadius) / 2
        }
    private var trashShown = false
    private var inTrashZone = false

    private var colors: BubbleColors? = null
    private val stateFlow = MutableStateFlow<BubbleState>(BubbleState.Idle)
    val state: StateFlow<BubbleState> = stateFlow.asStateFlow()
    private var failed: BubbleState.Failed? = null
    private var panel: LinearLayout? = null

    private var tickJob: Job? = null
    private var doneJob: Job? = null
    private var startedAt = 0L
    private var snapAnimator: ValueAnimator? = null

    private var downRawX = 0f
    private var downRawY = 0f
    private var downX = 0
    private var downY = 0
    private var moved = false

    init {
        bubbleView.setOnTouchListener { _, event -> onTouch(event) }
        scope.launch { themeRepository.choice.collect { applyTheme() } }
    }

    /**
     * Adds the bubble to the screen. Safe to call more than once.
     * The trash window is added first so it stays underneath the bubble; it is invisible until a drag starts.
     */
    fun show() {
        if (bubbleAttached) return
        windowManager.addView(trashView, trashParams)
        windowManager.addView(bubbleView, bubbleParams)
        bubbleAttached = true
    }

    /** Removes the bubble, the trash target and the panel from the screen. */
    fun hide() {
        hidePanel()
        if (!bubbleAttached) return
        runCatching { windowManager.removeView(bubbleView) }
        runCatching { windowManager.removeView(trashView) }
        bubbleAttached = false
        trashShown = false
        inTrashZone = false
    }

    /** Releases everything. Call when the accessibility service stops. */
    fun destroy() {
        hide()
        snapAnimator?.cancel()
        scope.cancel()
    }

    /** Called when the device switches between light and dark mode (FollowDevice). */
    fun onSystemThemeChanged() = applyTheme()

    /** Passes the live mic level to the bubble's wave (see [BubbleView.setMicLevel]). */
    fun setMicLevel(level: Float, silenced: Boolean) = bubbleView.setMicLevel(level, silenced)

    fun setState(next: BubbleState) {
        if (next == stateFlow.value) return
        doneJob?.cancel()
        doneJob = null
        stateFlow.value = next
        when (next) {
            BubbleState.Idle -> {
                stopTicking()
                bubbleView.setVisual(BubbleView.Visual.Idle)
            }
            is BubbleState.Recording -> {
                startedAt = next.startedAt
                bubbleView.setVisual(BubbleView.Visual.Recording)
                startTicking()
            }
            BubbleState.Processing -> {
                stopTicking()
                bubbleView.setVisual(BubbleView.Visual.Processing)
            }
            is BubbleState.Failed -> {
                stopTicking()
                bubbleView.setVisual(BubbleView.Visual.Failed)
                failed = next
                if (panel != null) showPanel(next)
            }
            BubbleState.Done -> {
                stopTicking()
                bubbleView.setVisual(BubbleView.Visual.Done)
                // Brief check mark, then back to Idle
                doneJob = scope.launch {
                    delay(1500)
                    setState(BubbleState.Idle)
                }
            }
        }
        if (next !is BubbleState.Failed) {
            failed = null
            hidePanel()
        }
        // The recording stopped by other means while the bin was up: take the bin away.
        if (next !is BubbleState.Recording) hideTrash()
    }

    private fun applyTheme() {
        val choice = themeRepository.choice.value
        val dark = ThemeRepository.isDark(choice.mode, isSystemDark())
        val p = Themes.get(choice.name).palette(dark)
        colors = BubbleColors(
            bubbleFill = p.bubbleFill.toInt(),
            bubbleRing = p.bubbleRing.toInt(),
            bubbleShadow = p.bubbleShadow.toInt(),
            recording = p.recording.toInt(),
            onRecording = p.onRecording.toInt(),
            error = p.error.toInt(),
            onError = p.onError.toInt(),
            surface = p.surface.toInt(),
            primary = p.primary.toInt(),
            onPrimary = p.onPrimary.toInt(),
            text = p.text.toInt(),
            border = p.border.toInt(),
        )
        bubbleView.colors = colors
        trashView.colors = colors
        failed?.let { if (panel != null) showPanel(it) }
    }

    private fun isSystemDark(): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private fun startTicking() {
        stopTicking()
        tickJob = scope.launch {
            while (isActive) {
                bubbleView.elapsedText = formatElapsed(System.currentTimeMillis() - startedAt)
                delay(500)
            }
        }
    }

    private fun stopTicking() {
        tickJob?.cancel()
        tickJob = null
    }

    private fun formatElapsed(ms: Long): String {
        val seconds = (ms / 1000).coerceAtLeast(0)
        return "%d:%02d".format(seconds / 60, seconds % 60)
    }

    private fun onTouch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                downX = bubbleParams.x
                downY = bubbleParams.y
                moved = false
                snapAnimator?.cancel()
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY
                if (!moved && hypot(dx, dy) > touchSlop) {
                    moved = true
                    hidePanel()
                    // Drag-to-trash exists only while recording; idle drags behave as before.
                    if (stateFlow.value is BubbleState.Recording) showTrash()
                }
                if (moved) {
                    // x is the distance from the right edge (gravity END), so moving the finger right lowers x.
                    val x = (downX - dx).roundToInt().coerceIn(0, screenWidth() - viewSize)
                    val y = (downY + dy).roundToInt().coerceIn(-maxOffsetY(), maxOffsetY())
                    followFinger(x, y)
                }
            }
            MotionEvent.ACTION_UP -> when {
                moved && inTrashZone -> discardRecording()
                moved -> {
                    hideTrash()
                    snapToEdge()
                }
                else -> onTap()
            }
            MotionEvent.ACTION_CANCEL -> if (moved) {
                val wasInZone = inTrashZone
                hideTrash()
                if (!wasInZone) snapToEdge()
            }
        }
        return true
    }

    private fun onTap() {
        when (val current = stateFlow.value) {
            BubbleState.Idle -> {
                bubbleView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                RecorderService.start(context)
            }
            is BubbleState.Recording -> {
                bubbleView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                RecorderService.stop(context)
            }
            is BubbleState.Failed -> if (panel != null) hidePanel() else showPanel(current)
            BubbleState.Processing, BubbleState.Done -> Unit
        }
    }

    /** Moves the bubble with the finger, or holds it on the bin while the finger is inside the trash zone. */
    private fun followFinger(x: Int, y: Int) {
        if (trashShown) {
            // Distance is measured from the finger position, not the magnetized bubble, so leaving the zone works.
            val bubbleX = screenWidth() - x - viewSize / 2f
            val bubbleY = screenHeight() / 2f + y
            val (trashX, trashY) = trashCenter()
            setInTrashZone(hypot(bubbleX - trashX, bubbleY - trashY) < trashZoneRadius)
            if (inTrashZone) return
        }
        snapAnimator?.cancel()
        bubbleParams.x = x
        bubbleParams.y = y
        updateBubble()
    }

    private fun setInTrashZone(inside: Boolean) {
        if (inside == inTrashZone) return
        inTrashZone = inside
        trashView.setActive(inside)
        if (inside) {
            bubbleView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            // Magnet: pull the bubble onto the centre of the bin.
            val (trashX, trashY) = trashCenter()
            animateBubble(
                (screenWidth() - trashX - viewSize / 2f).roundToInt(),
                (trashY - screenHeight() / 2f).roundToInt(),
            )
        }
    }

    private fun showTrash() {
        trashShown = true
        trashView.colors = colors
        trashView.appear()
    }

    /** Hides the bin. If the bubble was on it, the bubble goes back to where the drag started. */
    private fun hideTrash() {
        if (inTrashZone) {
            inTrashZone = false
            animateBubble(downX, downY)
        }
        trashShown = false
        trashView.dismiss()
    }

    /** Drop on the bin: discard the recording (O36 rules do not apply, the user asked to cancel). */
    private fun discardRecording() {
        hideTrash()
        bubbleView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        RecorderService.cancel(context)
        Toast.makeText(context, "Recording discarded", Toast.LENGTH_SHORT).show()
        setState(BubbleState.Idle)
        animateBubble(downX, downY)
    }

    private fun snapToEdge() {
        val screenW = screenWidth()
        val centerX = screenW - bubbleParams.x - viewSize / 2
        val target = if (centerX > screenW / 2) 0 else screenW - viewSize
        animateBubble(target, bubbleParams.y)
    }

    /** Animates the bubble to a window position over 150 ms. */
    private fun animateBubble(targetX: Int, targetY: Int) {
        snapAnimator?.cancel()
        val startX = bubbleParams.x
        val startY = bubbleParams.y
        snapAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 150
            addUpdateListener {
                val f = it.animatedFraction
                bubbleParams.x = (startX + (targetX - startX) * f).roundToInt()
                bubbleParams.y = (startY + (targetY - startY) * f).roundToInt()
                updateBubble()
            }
            start()
        }
    }

    /** Centre of the bin in screen pixels. */
    private fun trashCenter(): Pair<Float, Float> =
        (screenWidth() / 2f) to (screenHeight() - trashBottomGap - trashRadius).toFloat()

    /** Small card next to the bubble with the reason and Retry / Discard (O43). */
    private fun showPanel(f: BubbleState.Failed) {
        hidePanel()
        val c = colors ?: return

        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = roundRect(c.surface, c.border, dp(12).toFloat())
        }
        box.addView(TextView(context).apply {
            val reason = f.reason?.takeIf { it.isNotBlank() } ?: "Processing failed."
            text = "$reason\nYour recording is saved."
            setTextColor(c.text)
            textSize = 14f
            maxWidth = dp(220)
        })

        val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(
            actionButton("Retry", filled = true, c) {
                hidePanel()
                onRetry(f.id)
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { marginEnd = dp(8) },
        )
        row.addView(
            actionButton("Discard", filled = false, c) {
                hidePanel()
                onDiscard(f.id)
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        box.addView(
            row,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = dp(8) },
        )

        box.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        val pw = box.measuredWidth
        val ph = box.measuredHeight
        val screenW = screenWidth()
        val screenH = screenHeight()

        // Bubble position in screen pixels (the window is anchored to the right edge and vertical center)
        val bubbleLeft = screenW - bubbleParams.x - viewSize
        val bubbleTop = (screenH - viewSize) / 2 + bubbleParams.y
        val onRightSide = bubbleLeft + viewSize / 2 > screenW / 2
        val gap = dp(6)
        val px = if (onRightSide) bubbleLeft - gap - pw else bubbleLeft + viewSize + gap
        val py = bubbleTop + viewSize / 2 - ph / 2

        val params = overlayParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.START,
        ).apply {
            x = px.coerceIn(0, (screenW - pw).coerceAtLeast(0))
            y = py.coerceIn(0, (screenH - ph).coerceAtLeast(0))
        }
        windowManager.addView(box, params)
        panel = box
    }

    private fun hidePanel() {
        val p = panel ?: return
        panel = null
        runCatching { windowManager.removeView(p) }
    }

    private fun actionButton(label: String, filled: Boolean, c: BubbleColors, onClick: () -> Unit): TextView =
        TextView(context).apply {
            text = label
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setTextColor(if (filled) c.onPrimary else c.text)
            background = if (filled) {
                roundRect(c.primary, c.primary, dp(8).toFloat())
            } else {
                roundRect(c.surface, c.border, dp(8).toFloat())
            }
            setOnClickListener { onClick() }
        }

    private fun roundRect(fill: Int, stroke: Int, radius: Float): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(fill)
            setStroke(dp(1), stroke)
        }

    private fun overlayParams(width: Int, height: Int, grav: Int): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = grav }

    private fun updateBubble() {
        if (bubbleAttached) windowManager.updateViewLayout(bubbleView, bubbleParams)
    }

    private fun screenWidth(): Int = context.resources.displayMetrics.widthPixels

    private fun screenHeight(): Int = context.resources.displayMetrics.heightPixels

    private fun maxOffsetY(): Int = screenHeight() / 2 - viewSize / 2

    private fun dp(value: Int): Int = (value * density).roundToInt()
}
