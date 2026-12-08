package io.github.aumohsin99.bayan.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aumohsin99.bayan.data.Quote
import io.github.aumohsin99.bayan.data.QuoteService
import io.github.aumohsin99.bayan.domain.ApiKeyStore
import io.github.aumohsin99.bayan.domain.AppSettings
import io.github.aumohsin99.bayan.domain.KeyValidator
import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.ProviderId
import io.github.aumohsin99.bayan.domain.SettingsRepository
import io.github.aumohsin99.bayan.security.mask
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What one provider's key section shows. The full key is never kept in this state once saved. */
data class ApiKeyState(
    val hasKey: Boolean = false,
    val maskedKey: String? = null,
    /** True while the entry field is shown even though a key exists (after "Change"). */
    val editing: Boolean = false,
    val input: String = "",
    val showInput: Boolean = false,
    val checking: Boolean = false,
    val result: String? = null,
    val resultIsError: Boolean = false,
)

/** Settings screen state: app settings, one key section per provider, and the quote card. */
class SettingsViewModel(
    private val keys: ApiKeyStore,
    private val validator: KeyValidator,
    private val settingsRepo: SettingsRepository,
    private val quotes: QuoteService,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepo.settings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings(),
    )

    private val _keyStates = MutableStateFlow(ProviderId.entries.associateWith { ApiKeyState() })
    val keyStates: StateFlow<Map<ProviderId, ApiKeyState>> = _keyStates.asStateFlow()

    /** Null hides the quote card (offline, error or not fetched yet). */
    private val _quote = MutableStateFlow<Quote?>(null)
    val quote: StateFlow<Quote?> = _quote.asStateFlow()

    init {
        ProviderId.entries.forEach { provider ->
            viewModelScope.launch {
                keys.hasKey(provider).collect { has ->
                    val masked = if (has) keys.get(provider)?.let { mask(it) } else null
                    editKey(provider) { it.copy(hasKey = has, maskedKey = masked, editing = it.editing && has) }
                }
            }
        }
        refreshQuote()
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsRepo.update(transform) }
    }

    fun refreshQuote() {
        viewModelScope.launch { _quote.value = quotes.randomQuote() }
    }

    fun onInputChange(provider: ProviderId, value: String) =
        editKey(provider) { it.copy(input = value, result = null) }

    fun toggleShowInput(provider: ProviderId) =
        editKey(provider) { it.copy(showInput = !it.showInput) }

    fun startChange(provider: ProviderId) =
        editKey(provider) { it.copy(editing = true, input = "", result = null) }

    fun cancelEdit(provider: ProviderId) =
        editKey(provider) { it.copy(editing = false, input = "", result = null) }

    fun showNote(provider: ProviderId, text: String, isError: Boolean = true) =
        editKey(provider) { it.copy(result = text, resultIsError = isError) }

    fun remove(provider: ProviderId) {
        viewModelScope.launch {
            keys.clear(provider)
            editKey(provider) { it.copy(editing = false, input = "", result = "Key removed.", resultIsError = false) }
        }
    }

    /** Checks the typed key with the provider, then stores it only if it works. [onSaved] runs on success. */
    fun save(provider: ProviderId, onSaved: () -> Unit = {}) {
        val current = _keyStates.value.getValue(provider)
        val key = current.input.trim()
        if (key.isEmpty()) {
            showNote(provider, "Paste your key first.")
            return
        }
        if (current.checking) return
        viewModelScope.launch {
            editKey(provider) { it.copy(checking = true, result = null) }
            val outcome = validator.validate(provider, key)
            if (outcome.isSuccess) {
                keys.set(provider, key)
                editKey(provider) {
                    it.copy(
                        checking = false, editing = false, input = "", showInput = false,
                        result = "Key works", resultIsError = false,
                    )
                }
                onSaved()
            } else {
                val message = (outcome.exceptionOrNull() as? ProviderError)
                    ?.message ?: "Could not check the key. Check your internet connection and try again."
                editKey(provider) { it.copy(checking = false, result = message, resultIsError = true) }
            }
        }
    }

    private fun editKey(provider: ProviderId, transform: (ApiKeyState) -> ApiKeyState) {
        _keyStates.update { states -> states + (provider to transform(states.getValue(provider))) }
    }
}
