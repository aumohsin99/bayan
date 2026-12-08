package io.github.aumohsin99.bayan.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.aumohsin99.bayan.domain.AppSettings
import io.github.aumohsin99.bayan.domain.LanguageHint
import io.github.aumohsin99.bayan.domain.ProviderId
import io.github.aumohsin99.bayan.domain.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

private val SPEECH_PROVIDER = stringPreferencesKey("speech_provider")
private val CLEANUP_PROVIDER = stringPreferencesKey("cleanup_provider")
private val LANGUAGE = stringPreferencesKey("language")
private val CLEANUP_ENABLED = booleanPreferencesKey("cleanup_enabled")
private val ROMAN_URDU = booleanPreferencesKey("roman_urdu")
private val AUTO_INSERT = booleanPreferencesKey("auto_insert")
private val COPY_TO_CLIPBOARD = booleanPreferencesKey("copy_to_clipboard")
private val HISTORY_LIMIT = intPreferencesKey("history_limit")

/**
 * Settings persisted in Preferences DataStore (file "settings"). Enums are stored by name.
 * A missing or unknown stored value falls back to the [AppSettings] default.
 */
class DataStoreSettingsRepository(context: Context) : SettingsRepository {

    private val store: DataStore<Preferences> = context.applicationContext.settingsStore

    override val settings: Flow<AppSettings> = store.data.map { it.toAppSettings() }

    override suspend fun current(): AppSettings = settings.first()

    /** Read-modify-write in one DataStore edit, so concurrent updates never overwrite each other. */
    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        store.edit { prefs -> prefs.writeAll(transform(prefs.toAppSettings())) }
    }
}

private fun Preferences.toAppSettings(): AppSettings {
    val defaults = AppSettings()
    return AppSettings(
        speechProvider = this[SPEECH_PROVIDER].toEnum(defaults.speechProvider),
        cleanupProvider = this[CLEANUP_PROVIDER].toEnum(defaults.cleanupProvider),
        language = this[LANGUAGE].toEnum(defaults.language),
        cleanupEnabled = this[CLEANUP_ENABLED] ?: defaults.cleanupEnabled,
        romanUrdu = this[ROMAN_URDU] ?: defaults.romanUrdu,
        autoInsert = this[AUTO_INSERT] ?: defaults.autoInsert,
        copyToClipboard = this[COPY_TO_CLIPBOARD] ?: defaults.copyToClipboard,
        historyLimit = this[HISTORY_LIMIT] ?: defaults.historyLimit,
    )
}

private fun MutablePreferences.writeAll(settings: AppSettings) {
    this[SPEECH_PROVIDER] = settings.speechProvider.name
    this[CLEANUP_PROVIDER] = settings.cleanupProvider.name
    this[LANGUAGE] = settings.language.name
    this[CLEANUP_ENABLED] = settings.cleanupEnabled
    this[ROMAN_URDU] = settings.romanUrdu
    this[AUTO_INSERT] = settings.autoInsert
    this[COPY_TO_CLIPBOARD] = settings.copyToClipboard
    this[HISTORY_LIMIT] = settings.historyLimit
}

/** Maps a stored enum name back to the constant; unknown or missing names give [default]. */
private inline fun <reified E : Enum<E>> String?.toEnum(default: E): E =
    enumValues<E>().firstOrNull { it.name == this } ?: default
