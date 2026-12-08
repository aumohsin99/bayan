package io.github.aumohsin99.bayan.data.prompts

import io.github.aumohsin99.bayan.domain.Mode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PromptsTest {

    @Test
    fun plainSpeechIsDictate() {
        assertEquals(Mode.Dictate, detectMode("haan main kal paanch baje aa jaunga"))
        assertEquals(Mode.Dictate, detectMode("Let's meet at five."))
    }

    @Test
    fun heyBotStartsInstruction() {
        assertEquals(Mode.Instruction, detectMode("Hey bot, write this more formally"))
        assertEquals(Mode.Instruction, detectMode("hey bot write this"))
    }

    @Test
    fun triggerIgnoresCaseLeadingSpacesAndPunctuation() {
        assertEquals(Mode.Instruction, detectMode("   HEY, BOT! reply politely"))
        assertEquals(Mode.Instruction, detectMode("...hey bot."))
    }

    @Test
    fun commonMisspellingsAreAccepted() {
        assertEquals(Mode.Instruction, detectMode("Hey bott, make it short"))
        assertEquals(Mode.Instruction, detectMode("Hay bot make it short"))
    }

    @Test
    fun urduTriggersAreAccepted() {
        assertEquals(Mode.Instruction, detectMode("ہے بوٹ، اسے رسمی بنا دو"))
        assertEquals(Mode.Instruction, detectMode("ہیلو بوٹ یہ ترجمہ کرو"))
    }

    @Test
    fun triggerMustBeAWholeWord() {
        assertEquals(Mode.Dictate, detectMode("hey bottle of water"))
    }

    @Test
    fun triggerInMiddleIsNotInstruction() {
        // RUNBOOK open question: only the start counts for now.
        assertEquals(Mode.Dictate, detectMode("I said hey bot to nobody"))
    }

    @Test
    fun promptsCoverRequiredRules() {
        assertTrue(Prompts.DICTATE.contains("Output ONLY"))
        assertTrue(Prompts.DICTATE.contains("corrects themselves"))
        assertTrue(Prompts.DICTATE.contains("Urdu script"))
        assertTrue(Prompts.INSTRUCTION.contains("Hey bot"))
        assertTrue(Prompts.INSTRUCTION.contains("Output ONLY"))
    }
}
