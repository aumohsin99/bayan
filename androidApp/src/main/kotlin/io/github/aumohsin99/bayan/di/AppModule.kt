package io.github.aumohsin99.bayan.di

import io.github.aumohsin99.bayan.theme.ThemeRepository
import org.koin.dsl.module

/** Single place where implementations are bound to the domain ports. Integrator owns this file. */
val appModule = module {
    single { ThemeRepository() }
}
