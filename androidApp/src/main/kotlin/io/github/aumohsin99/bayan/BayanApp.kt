package io.github.aumohsin99.bayan

import android.app.Application
import io.github.aumohsin99.bayan.accessibility.BayanAccessibilityService
import io.github.aumohsin99.bayan.di.appModule
import io.github.aumohsin99.bayan.di.discard
import io.github.aumohsin99.bayan.domain.RecordingRepository
import io.github.aumohsin99.bayan.recording.ProcessRecordingWorker
import io.github.aumohsin99.bayan.recording.RecoveryManager
import io.github.aumohsin99.bayan.security.securityModule
import io.github.aumohsin99.bayan.ui.uiModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin

class BayanApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@BayanApp)
            workManagerFactory()
            modules(appModule, securityModule, uiModule)
        }
        val scope: CoroutineScope = get()
        val repo: RecordingRepository = get()

        // O36: repair recordings interrupted by a crash or kill, then queue them.
        scope.launch { get<RecoveryManager>().recover() }

        // O43: bubble error card actions.
        BayanAccessibilityService.onRetry = { id -> ProcessRecordingWorker.enqueue(this, id) }
        BayanAccessibilityService.onDiscard = { id -> scope.launch { discard(repo, id) } }
    }
}
