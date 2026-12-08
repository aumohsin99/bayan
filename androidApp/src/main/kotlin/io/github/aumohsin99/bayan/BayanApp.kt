package io.github.aumohsin99.bayan

import android.app.Application
import io.github.aumohsin99.bayan.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin

class BayanApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@BayanApp)
            workManagerFactory()
            modules(appModule)
        }
    }
}
