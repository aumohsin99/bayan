package io.github.aumohsin99.bayan.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import io.github.aumohsin99.bayan.domain.Recording
import io.github.aumohsin99.bayan.domain.RecordingRepository
import io.github.aumohsin99.bayan.domain.RecordingStatus
import io.github.aumohsin99.bayan.overlay.BubbleController
import io.github.aumohsin99.bayan.overlay.BubbleState
import io.github.aumohsin99.bayan.recording.RecorderService
import io.github.aumohsin99.bayan.recording.RecorderState
import io.github.aumohsin99.bayan.theme.ThemeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Detects when a text field is focused, shows the bubble, and keeps the bubble in step
 * with recording and processing (O43). It never reads screen text except the focused field
 * needed for insertion (O14). It is not used for anything else.
 */
class BayanAccessibilityService : AccessibilityService(), KoinComponent {

    companion object {
        /** Set by the service while connected. TextInserter uses it to reach the focused field. */
        @Volatile
        var instance: BayanAccessibilityService? = null

        /** Set by the integrator: called with the failed recording id when the user taps Retry (O43). */
        var onRetry: ((String) -> Unit)? = null

        /** Set by the integrator: called with the failed recording id when the user taps Discard (O43). */
        var onDiscard: ((String) -> Unit)? = null

        private const val HIDE_DELAY_MS = 1500L

        /** True when the user has switched this service on in Settings > Accessibility. */
        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            val mine = ComponentName(context, BayanAccessibilityService::class.java)
            return enabled.split(':').any { ComponentName.unflattenFromString(it) == mine }
        }

        /** Recycles a node on Android versions below 13, where nodes must be recycled by the caller. */
        @Suppress("DEPRECATION")
        fun recycleNode(node: AccessibilityNodeInfo?) {
            if (node != null && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) node.recycle()
        }
    }

    private val recordings: RecordingRepository by inject()
    private val themeRepository: ThemeRepository by inject()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var scope: CoroutineScope? = null
    private var controller: BubbleController? = null
    private var editableFocused = false
    private var processingId: String? = null

    private val hideRunnable = Runnable {
        val bubble = controller ?: return@Runnable
        if (!editableFocused && bubble.state.value == BubbleState.Idle) bubble.hide()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this

        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        scope = newScope
        val bubble = BubbleController(
            context = this,
            themeRepository = themeRepository,
            onRetry = { id -> onRetry?.invoke(id) },
            onDiscard = { id -> onDiscard?.invoke(id) },
        )
        controller = bubble

        // Keep the bubble on screen while it is busy, hide it when idle and no text field has focus.
        newScope.launch {
            bubble.state.collect { refreshVisibility() }
        }
        // Live mic level drives the wave inside the bubble while recording.
        newScope.launch {
            RecorderService.mic.collect { bubble.setMicLevel(it.level, it.silencedBySystem) }
        }
        // Map recorder + latest recording to the bubble state.
        newScope.launch {
            combine(RecorderService.state, recordings.observeAll()) { rec, all -> bubbleFor(rec, all) }
                .distinctUntilChanged()
                .collect { bubble.setState(it) }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.packageName?.toString() == packageName) return // ignore our own app
        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_FOCUSED,
            AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> updateEditableFocus()
            else -> return
        }
    }

    override fun onInterrupt() {
        // Nothing to stop: the bubble keeps its state.
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        controller?.onSystemThemeChanged()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        cleanup()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }

    /**
     * Returns the focused text field of the active window, or null if none is focused.
     * The caller owns the returned node and must pass it to [recycleNode] when done.
     * The node is fetched fresh each time rather than cached, so it is never stale.
     */
    fun findEditableFocus(): AccessibilityNodeInfo? {
        val root = rootInActiveWindow ?: return null
        val node = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        recycleNode(root)
        if (node == null) return null
        if (node.isEditable && node.packageName?.toString() != packageName) return node
        recycleNode(node)
        return null
    }

    private fun updateEditableFocus() {
        val node = findEditableFocus()
        editableFocused = node != null
        recycleNode(node)
        refreshVisibility()
    }

    /** Shows the bubble while a field is focused or the bubble is busy; otherwise hides it after 1.5 s. */
    private fun refreshVisibility() {
        val bubble = controller ?: return
        mainHandler.removeCallbacks(hideRunnable)
        val busy = bubble.state.value != BubbleState.Idle
        if (editableFocused || busy) {
            bubble.show()
        } else {
            mainHandler.postDelayed(hideRunnable, HIDE_DELAY_MS)
        }
    }

    private fun bubbleFor(rec: RecorderState, all: List<Recording>): BubbleState {
        if (rec is RecorderState.Recording) return BubbleState.Recording(rec.startedAtMillis)
        // Only the newest recording drives the bubble.
        val latest = all.maxByOrNull { it.createdAtMillis } ?: return BubbleState.Idle
        return when (latest.status) {
            RecordingStatus.Saved, RecordingStatus.Processing -> {
                processingId = latest.id
                BubbleState.Processing
            }
            RecordingStatus.Failed -> BubbleState.Failed(latest.id, latest.errorMessage)
            RecordingStatus.Done -> if (processingId == latest.id) {
                processingId = null
                BubbleState.Done
            } else {
                BubbleState.Idle
            }
            RecordingStatus.Recording, RecordingStatus.NotProcessed -> BubbleState.Idle
        }
    }

    private fun cleanup() {
        mainHandler.removeCallbacks(hideRunnable)
        scope?.cancel()
        scope = null
        controller?.destroy()
        controller = null
        editableFocused = false
        if (instance === this) instance = null
    }
}
