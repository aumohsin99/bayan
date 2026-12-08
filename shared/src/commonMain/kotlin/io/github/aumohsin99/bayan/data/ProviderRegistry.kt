package io.github.aumohsin99.bayan.data

import io.github.aumohsin99.bayan.domain.ProviderId
import io.github.aumohsin99.bayan.domain.SpeechToTextProvider
import io.github.aumohsin99.bayan.domain.TextCleanupProvider

/** Finds the speech and cleanup provider the user picked in Settings. */
class ProviderRegistry(
    private val stt: List<SpeechToTextProvider>,
    private val cleanup: List<TextCleanupProvider>,
) {
    /** Throws IllegalStateException when no speech provider has that id. */
    fun stt(id: ProviderId): SpeechToTextProvider =
        stt.firstOrNull { it.id == id } ?: error("${id.label} is not available")

    /** Throws IllegalStateException when no cleanup provider has that id. */
    fun cleanup(id: ProviderId): TextCleanupProvider =
        cleanup.firstOrNull { it.id == id } ?: error("${id.label} is not available")
}
