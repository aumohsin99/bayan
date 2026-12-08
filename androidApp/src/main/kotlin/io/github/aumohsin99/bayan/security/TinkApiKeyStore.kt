package io.github.aumohsin99.bayan.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import io.github.aumohsin99.bayan.domain.ApiKeyStore
import io.github.aumohsin99.bayan.domain.ProviderId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Base64

private val Context.secureKeysStore: DataStore<Preferences> by preferencesDataStore(name = "secure_keys")

/**
 * Stores API keys encrypted (O41). Each key is encrypted with Tink AES-256-GCM, using a master
 * key held in the Android Keystore. Only the ciphertext (Base64) is written to DataStore.
 * The provider name is bound as associated data, so a value cannot be moved to another provider.
 * Keys are never logged.
 */
class TinkApiKeyStore(context: Context) : ApiKeyStore {
    private val appContext = context.applicationContext

    private val aead: Aead by lazy {
        AeadConfig.register()
        AndroidKeysetManager.Builder()
            .withSharedPref(appContext, KEYSET_NAME, KEYSET_NAME)
            .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
            .withMasterKeyUri(MASTER_KEY_URI)
            .build()
            .keysetHandle
            .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    }

    private val store: DataStore<Preferences> get() = appContext.secureKeysStore

    override suspend fun get(provider: ProviderId): String? = withContext(Dispatchers.IO) {
        val encoded = store.data.first()[keyFor(provider)] ?: return@withContext null
        try {
            val plain = aead.decrypt(Base64.getDecoder().decode(encoded), aadFor(provider))
            String(plain, Charsets.UTF_8)
        } catch (e: Exception) {
            // Do not include the value or the exception message in logs: it may contain key material.
            null
        }
    }

    override suspend fun set(provider: ProviderId, key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) {
            clear(provider)
            return
        }
        withContext(Dispatchers.IO) {
            val cipher = aead.encrypt(trimmed.toByteArray(Charsets.UTF_8), aadFor(provider))
            val encoded = Base64.getEncoder().encodeToString(cipher)
            store.edit { it[keyFor(provider)] = encoded }
        }
    }

    override suspend fun clear(provider: ProviderId) {
        withContext(Dispatchers.IO) {
            store.edit { it.remove(keyFor(provider)) }
        }
    }

    override fun hasKey(provider: ProviderId): Flow<Boolean> =
        store.data.map { it[keyFor(provider)] != null }.distinctUntilChanged()

    private fun keyFor(provider: ProviderId) = stringPreferencesKey("key_${provider.name}")

    private fun aadFor(provider: ProviderId): ByteArray = provider.name.toByteArray(Charsets.UTF_8)

    private companion object {
        const val KEYSET_NAME = "bayan_keyset"
        const val MASTER_KEY_URI = "android-keystore://bayan_master_key"
    }
}
