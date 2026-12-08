package io.github.aumohsin99.bayan.accessibility

import android.content.ClipData
import android.content.Context
import android.content.ClipboardManager
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import io.github.aumohsin99.bayan.domain.TextSink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Delivers the final text: always copies it to the clipboard (O37), then inserts it at the cursor
 * of the focused field. Insert falls back to paste. Clipboard is set even when insert fails,
 * so the text is never lost (RUNBOOK 2b item 9).
 */
class TextInserter(context: Context) : TextSink {

    private val appContext = context.applicationContext
    private val clipboard = appContext.getSystemService(ClipboardManager::class.java)

    override suspend fun deliver(text: String): Boolean = withContext(Dispatchers.Main) {
        copyToClipboard(text)
        insertIntoFocus(text)
    }

    private fun copyToClipboard(text: String) {
        clipboard.setPrimaryClip(ClipData.newPlainText(LABEL, text))
    }

    /** Returns true if the text was placed into the focused field. */
    private fun insertIntoFocus(text: String): Boolean {
        val service = BayanAccessibilityService.instance ?: return false
        val node = service.findEditableFocus() ?: return false
        try {
            // Never insert into password fields.
            if (node.isPassword) return false

            // Hint text is not user text, so treat the field as empty.
            val showingHint = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && node.isShowingHintText
            val current = if (showingHint) "" else node.text?.toString().orEmpty()

            // -1 means no selection info, so insert at the end.
            val selStart = node.textSelectionStart
            val selEnd = node.textSelectionEnd
            val start = if (selStart < 0) current.length else selStart.coerceIn(0, current.length)
            val end = if (selEnd < 0) start else selEnd.coerceIn(0, current.length)
            val from = minOf(start, end)
            val to = maxOf(start, end)

            val updated = current.substring(0, from) + text + current.substring(to)
            val setArgs = Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, updated)
            }
            if (node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, setArgs)) {
                // Put the cursor right after the inserted text.
                val cursor = from + text.length
                val selArgs = Bundle().apply {
                    putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, cursor)
                    putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, cursor)
                }
                node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, selArgs)
                return true
            }

            // Fallback: paste. The clipboard already holds the text.
            return node.performAction(AccessibilityNodeInfo.ACTION_PASTE)
        } finally {
            BayanAccessibilityService.recycleNode(node)
        }
    }

    private companion object {
        const val LABEL = "Bayan"
    }
}
