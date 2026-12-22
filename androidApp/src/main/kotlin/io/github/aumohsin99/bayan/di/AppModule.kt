package io.github.aumohsin99.bayan.di

import android.content.Context
import io.github.aumohsin99.bayan.accessibility.TextInserter
import io.github.aumohsin99.bayan.data.DataStoreSettingsRepository
import io.github.aumohsin99.bayan.data.FileRecordingRepository
import io.github.aumohsin99.bayan.data.MultiKeyValidator
import io.github.aumohsin99.bayan.data.ProviderRegistry
import io.github.aumohsin99.bayan.data.QuoteService
import io.github.aumohsin99.bayan.data.androidHttpClient
import io.github.aumohsin99.bayan.data.assemblyai.AssemblyAiSpeechToText
import io.github.aumohsin99.bayan.data.gemini.GeminiSpeechToText
import io.github.aumohsin99.bayan.data.gemini.GeminiTextCleanup
import io.github.aumohsin99.bayan.data.groq.GroqSpeechToText
import io.github.aumohsin99.bayan.data.groq.GroqTextCleanup
import io.github.aumohsin99.bayan.data.openai.OpenAiSpeechToText
import io.github.aumohsin99.bayan.data.openai.OpenAiTextCleanup
import io.github.aumohsin99.bayan.domain.KeyValidator
import io.github.aumohsin99.bayan.domain.RecordingRepository
import io.github.aumohsin99.bayan.domain.RecordingStatus
import io.github.aumohsin99.bayan.domain.SettingsRepository
import io.github.aumohsin99.bayan.domain.TextSink
import io.github.aumohsin99.bayan.domain.usecase.ProcessRecordingUseCase
import io.github.aumohsin99.bayan.domain.usecase.recordingsToPrune
import io.github.aumohsin99.bayan.recording.ProcessRecordingWorker
import io.github.aumohsin99.bayan.recording.RecordingEvents
import io.github.aumohsin99.bayan.recording.RecoveryManager
import io.github.aumohsin99.bayan.theme.ThemeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.dsl.worker
import org.koin.dsl.module

/** Single place where implementations are bound to the domain ports. */
val appModule = module {
    single { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single { ThemeRepository() }
    single { androidHttpClient() }

    single<RecordingRepository> { FileRecordingRepository(androidContext().filesDir) }
    single<SettingsRepository> { DataStoreSettingsRepository(androidContext()) }
    single { QuoteService(get()) }

    // Strategy (CLAUDE.md rule 4): every provider is registered here; Settings picks which one runs.
    single {
        ProviderRegistry(
            stt = listOf(
                GroqSpeechToText(get(), get()),
                OpenAiSpeechToText(get(), get()),
                GeminiSpeechToText(get(), get()),
                AssemblyAiSpeechToText(get(), get()),
            ),
            cleanup = listOf(GroqTextCleanup(get(), get()), OpenAiTextCleanup(get(), get()), GeminiTextCleanup(get(), get())),
        )
    }
    single<KeyValidator> { MultiKeyValidator(get()) }
    single<TextSink> { TextInserter(androidContext()) }
    single { ProcessRecordingUseCase(get(), get(), get(), get()) }
    single { RecoveryManager(get(), androidContext()) }
    single<RecordingEvents> { AppRecordingEvents(androidContext(), get(), get(), get()) }

    worker { ProcessRecordingWorker(get(), get()) }
}

/** After a recording is saved: process it, then apply the FIFO history limit (O36: prune skips pending items). */
private class AppRecordingEvents(
    private val context: Context,
    private val repo: RecordingRepository,
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
) : RecordingEvents {
    override fun onSaved(id: String) {
        ProcessRecordingWorker.enqueue(context, id)
        scope.launch { pruneHistory(repo, settings.current().historyLimit) }
    }

    override fun onCancelled(id: String) = Unit
}

/** O44/VN5: keep only the newest [limit] recordings (Settings › History size). */
suspend fun pruneHistory(repo: RecordingRepository, limit: Int) {
    recordingsToPrune(repo.observeAll().first(), limit).forEach { repo.delete(it.id) }
}

/** Bubble "Discard" (O43/VN20): keep the audio, mark "Not processed". */
suspend fun discard(repo: RecordingRepository, id: String) {
    val r = repo.get(id) ?: return
    repo.upsert(r.copy(status = RecordingStatus.NotProcessed))
}
