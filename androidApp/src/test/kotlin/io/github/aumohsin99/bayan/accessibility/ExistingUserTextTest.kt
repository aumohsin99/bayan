package io.github.aumohsin99.bayan.accessibility

import org.junit.Assert.assertEquals
import org.junit.Test

class ExistingUserTextTest {

    @Test fun placeholderReportedAsText_isTreatedAsEmpty() {
        assertEquals("", existingUserText("Message", showingHint = false, hint = "Message", contentDescription = null))
    }

    @Test fun placeholderInContentDescription_isTreatedAsEmpty() {
        assertEquals("", existingUserText("Message", showingHint = false, hint = null, contentDescription = "Message"))
    }

    @Test fun showingHintFlag_isTreatedAsEmpty() {
        assertEquals("", existingUserText("Type here", showingHint = true, hint = null, contentDescription = null))
    }

    @Test fun realTextIsKept() {
        assertEquals("Hello ", existingUserText("Hello ", showingHint = false, hint = "Message", contentDescription = null))
    }

    @Test fun nullText_isEmpty() {
        assertEquals("", existingUserText(null, showingHint = false, hint = "Message", contentDescription = null))
    }

    @Test fun typedTextMatchingTheLabel_withCursorAfterIt_isKept() {
        // An app that mirrors typed text into its accessibility label: the cursor is after the text.
        assertEquals("Meet at 5", existingUserText("Meet at 5", showingHint = false, hint = null, contentDescription = "Meet at 5", selectionStart = 9, selectionEnd = 9))
    }

    @Test fun whatsappEmptyBoxReportedAsHint_cursorAfterIt_isTreatedAsEmpty() {
        // Field reports only the hint as its text, cursor after it: must not be kept.
        assertEquals("", existingUserText("Message", showingHint = false, hint = "Message", contentDescription = null, selectionStart = 7, selectionEnd = 7))
    }

    @Test fun whatsappEmptyBoxWithNoHintOrLabel_isTreatedAsEmptyThroughKnownPlaceholder() {
        // WhatsApp reports text "Message" with no hint, no label and unknown selection (log, 2026-12-23).
        val hint = knownPlaceholderFor("com.whatsapp")
        assertEquals("", existingUserText("Message", showingHint = false, hint = hint, contentDescription = null))
    }

    @Test fun otherAppsHaveNoKnownPlaceholder() {
        assertEquals(null, knownPlaceholderFor("com.example.other"))
    }

    @Test fun labelMatchingTypedText_cursorAfterIt_isKept() {
        // A label that mirrors typed text: the cursor is after it, so it is kept.
        assertEquals("Message", existingUserText("Message", showingHint = false, hint = null, contentDescription = "Message", selectionStart = 7, selectionEnd = 7))
    }

    @Test fun placeholderWithCursorAtStart_isTreatedAsEmpty() {
        assertEquals("", existingUserText("Message", showingHint = false, hint = "Message", contentDescription = null, selectionStart = 0, selectionEnd = 0))
    }
}
