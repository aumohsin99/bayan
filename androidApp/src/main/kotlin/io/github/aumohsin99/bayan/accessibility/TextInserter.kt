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
 * Delivers the final text: copies it to the clipboard (O37, if on), then inserts it at the cursor
 * of the focused field. Insert falls back to paste. Clipboard is set even when insert fails,
 * so the text is never lost (RUNBOOK 2b item 9).
 */
class TextInserter(context: Context) : TextSink {

    private val appContext = context.applicationContext
    private val clipboard = appContext.getSystemService(ClipboardManager::class.java)

    /** [insert] = O1 "Type into the text box" setting, [copy] = O37 "Copy to clipboard" setting. */
    override suspend fun deliver(text: String, insert: Boolean, copy: Boolean): Boolean = withContext(Dispatchers.Main) {
        if (copy) copyToClipboard(text)
        if (insert) insertIntoFocus(text, canPaste = copy) else false
    }

    private fun copyToClipboard(text: String) {
        clipboard.setPrimaryClip(ClipData.newPlainText(LABEL, text))
    }

    /** Returns true if the text was placed into the focused field. */
    private fun insertIntoFocus(text: String, canPaste: Boolean): Boolean {
        val service = BayanAccessibilityService.instance ?: return false
        val node = service.findEditableFocus() ?: return false
        try {
            // Never insert into password fields.
            if (node.isPassword) return false

            // Hint text (the grey "Message" in WhatsApp) is not user text, so treat the field as
            // empty. Some apps don't set isShowingHintText and report the hint as the text, so
            // also compare it with the hint and the content description.
            val showingHint = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && node.isShowingHintText
            val hint = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) node.hintText else null
            val current = existingUserText(
                text = node.text?.toString(),
                showingHint = showingHint,
                hint = hint?.toString() ?: knownPlaceholderFor(node.packageName?.toString()),
                contentDescription = node.contentDescription?.toString(),
                selectionStart = node.textSelectionStart,
                selectionEnd = node.textSelectionEnd,
            )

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

            // Fallback: paste, only when the clipboard holds our text. Otherwise it stays in History.
            return canPaste && node.performAction(AccessibilityNodeInfo.ACTION_PASTE)
        } finally {
            BayanAccessibilityService.recycleNode(node)
        }
    }

    private companion object {
        const val LABEL = "Bayan"
    }
}

/**
 * Placeholder text of apps that report an empty box as its text, with no hint and no label
 * (seen on WhatsApp: text "Message", selection unknown). Only these exact apps are listed.
 */
internal fun knownPlaceholderFor(packageName: String?): String? = when (packageName) {
    "com.whatsapp" -> "Message"
    else -> null
}

/**
 * The text the user really typed in the focused box, or "" when the box only shows its
 * placeholder. Without this, inserting into an empty WhatsApp box produced "Message<your text>".
 */
internal fun existingUserText(
    text: String?,
    showingHint: Boolean,
    hint: String?,
    contentDescription: String?,
    selectionStart: Int = -1,
    selectionEnd: Int = -1,
): String {
    if (text.isNullOrEmpty() || showingHint) return ""
    val t = text.trim()
    // The hint is the box's grey placeholder. WhatsApp reports its empty box as the hint
    // ("Message") with the cursor after it, so when the whole text is the hint, it is empty.
    // The content description can mirror typed text, so it still needs the cursor at the start.
    val cursorAtStart = selectionStart <= 0 && selectionEnd <= 0
    val isHint = !hint.isNullOrBlank() && hint.trim().equals(t, ignoreCase = true)
    val isLabel = cursorAtStart && !contentDescription.isNullOrBlank() &&
        contentDescription.trim().equals(t, ignoreCase = true)
    return if (isHint || isLabel) "" else text
}
