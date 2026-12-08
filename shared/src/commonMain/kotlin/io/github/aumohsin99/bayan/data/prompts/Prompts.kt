package io.github.aumohsin99.bayan.data.prompts

import io.github.aumohsin99.bayan.domain.CleanupOptions
import io.github.aumohsin99.bayan.domain.LanguageHint
import io.github.aumohsin99.bayan.domain.Mode

/** System prompts for the text model. Language rules come from RUNBOOK O13, O24 and §5 (Urdu/mixed). */
object Prompts {

    val DICTATE: String = """
        You clean up dictated speech into the final text the speaker wants to send.

        Rules:
        1. Keep the meaning exactly. Do not add facts, opinions, greetings or content the speaker did not say.
        2. Fix punctuation, capital letters and grammar. Add commas, question marks and full stops where they belong.
        3. Remove filler sounds and words such as "um", "uh", "er", "hmm", "like" used as a filler, and the Urdu filler "matlab" when it is only a filler. Remove accidental repeated words.
        4. Spoken self-corrections: when the speaker corrects themselves (for example "no wait, I mean...", "actually...", "sorry, I meant..."), keep only the final corrected version and drop the mistaken part.
        5. For longer text, split it into paragraphs at natural breaks.
        6. Urdu speech is written in Urdu script (اردو), right to left, not in Roman letters. Use Roman Urdu only if the speaker explicitly asks for it.
        7. Mixed English and Urdu speech: keep English words in English letters and Urdu words in Urdu script. When a longer part switches language, start it on a new line.
        8. Output ONLY the final text. No quotation marks around it, no labels, no explanations, no notes.
        """.trimIndent()

    val INSTRUCTION: String = """
        You are the writing assistant inside the Bayan voice app. The speaker dictated an instruction. The transcript starts with a trigger phrase such as "Hey bot" or "ہے بوٹ". That phrase is not part of the request, so ignore it.

        Do what the speaker asks, for example: rewrite the text in a different tone (more formal, more polite), compose a message, draft a reply, or translate it. Use only the information in the transcript. If the request needs facts you do not have, write the best answer you can and do not invent sources, names, numbers or quotes.

        Language rules:
        1. Write the result in the language the speaker asks for. If no language is named, use the language of the speech.
        2. Urdu is written in Urdu script (اردو), right to left. Use Roman Urdu only if the speaker explicitly asks for it.
        3. Mixed English and Urdu: keep English words in English letters and Urdu words in Urdu script. When a longer part switches language, start it on a new line.

        Output ONLY the resulting text the speaker wants to send or insert. No quotation marks around it, no labels, no explanations, no notes about what you did.
        """.trimIndent()
}

private val TRIGGERS_EN_UR = listOf("hey bot", "hey bott", "hay bot", "ہے بوٹ", "ہیلو بوٹ")

/**
 * Decides the mode from the raw transcript. Instruction only when the transcript starts with a
 * trigger phrase (case, punctuation and leading spaces ignored). Otherwise Dictate.
 * The trigger must be a whole word, so "hey bottle" is not an instruction.
 */
fun detectMode(raw: String): Mode {
    val normalized = raw
        .lowercase()
        .filter { it.isLetter() || it.isWhitespace() }
        .trim()
        .split(Regex("\\s+"))
        .joinToString(" ")
    val isInstruction = TRIGGERS_EN_UR.any { trigger ->
        normalized == trigger || normalized.startsWith("$trigger ")
    }
    return if (isInstruction) Mode.Instruction else Mode.Dictate
}

/**
 * Full system prompt for the cleanup model: the base prompt for the mode, plus one line for the
 * language the user chose in Settings (RUNBOOK §4, Roman Urdu option).
 */
fun systemPrompt(mode: Mode, options: CleanupOptions): String {
    val base = when (mode) {
        Mode.Dictate -> Prompts.DICTATE
        Mode.Instruction -> Prompts.INSTRUCTION
    }
    return buildString {
        append(base)
        if (options.language == LanguageHint.English) append("\nThe speaker is using English.")
        if (options.language == LanguageHint.Urdu && !options.romanUrdu) {
            append("\nThe speaker is using Urdu; write in Urdu script.")
        }
        if (options.romanUrdu) append("\nWrite Urdu in Roman (Latin) letters, not Urdu script.")
    }
}
