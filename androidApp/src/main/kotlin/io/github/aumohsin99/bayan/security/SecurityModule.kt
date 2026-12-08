package io.github.aumohsin99.bayan.security

import io.github.aumohsin99.bayan.domain.ApiKeyStore
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Koin bindings for the security layer. The integrator adds this module to startKoin. */
val securityModule = module {
    single<ApiKeyStore> { TinkApiKeyStore(androidContext()) }
}
