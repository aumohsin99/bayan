package io.github.aumohsin99.bayan.ui

import io.github.aumohsin99.bayan.ui.home.HomeViewModel
import io.github.aumohsin99.bayan.ui.settings.SettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Koin bindings for the screens. The integrator adds this module to startKoin. */
val uiModule = module {
    viewModel { HomeViewModel(get(), androidContext()) }
    viewModel { SettingsViewModel(get(), get(), get(), get()) }
}
