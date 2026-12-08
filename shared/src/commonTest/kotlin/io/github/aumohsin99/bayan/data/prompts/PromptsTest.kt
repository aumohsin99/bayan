package io.github.aumohsin99.bayan.data.prompts

import io.github.aumohsin99.bayan.domain.CleanupOptions
import io.github.aumohsin99.bayan.domain.LanguageHint
import io.github.aumohsin99.bayan.domain.Mode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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

    @Test
    fun systemPromptAutoLanguageIsBaseOnly() {
        assertEquals(Prompts.DICTATE, systemPrompt(Mode.Dictate, CleanupOptions()))
        assertEquals(Prompts.INSTRUCTION, systemPrompt(Mode.Instruction, CleanupOptions()))
    }

    @Test
    fun systemPromptEnglishAddsEnglishLine() {
        val prompt = systemPrompt(Mode.Dictate, CleanupOptions(LanguageHint.English))
        assertEquals(Prompts.DICTATE + "\nThe speaker is using English.", prompt)
    }

    @Test
    fun systemPromptUrduAddsUrduScriptLine() {
        val prompt = systemPrompt(Mode.Instruction, CleanupOptions(LanguageHint.Urdu))
        assertEquals(Prompts.INSTRUCTION + "\nThe speaker is using Urdu; write in Urdu script.", prompt)
    }

    @Test
    fun systemPromptRomanUrduReplacesUrduScriptLine() {
        val prompt = systemPrompt(Mode.Dictate, CleanupOptions(LanguageHint.Urdu, romanUrdu = true))
        assertTrue(prompt.endsWith("\nWrite Urdu in Roman (Latin) letters, not Urdu script."))
        assertFalse(prompt.contains("write in Urdu script."))
    }

    @Test
    fun systemPromptKeepsBaseRulesForEveryOption() {
        for (language in LanguageHint.entries) {
            for (roman in listOf(false, true)) {
                val prompt = systemPrompt(Mode.Dictate, CleanupOptions(language, roman))
                assertTrue(prompt.startsWith(Prompts.DICTATE), "$language roman=$roman")
            }
        }
    }
}
