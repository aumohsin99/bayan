package io.github.aumohsin99.bayan.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aumohsin99.bayan.domain.ApiKeyStore
import io.github.aumohsin99.bayan.domain.KeyValidator
import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.ProviderId
import io.github.aumohsin99.bayan.security.mask
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the Groq key section shows. The full key is never kept in this state once saved. */
data class GroqKeyState(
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

class SettingsViewModel(
    private val keys: ApiKeyStore,
    private val validator: KeyValidator,
) : ViewModel() {

    private val _groq = MutableStateFlow(GroqKeyState())
    val groq: StateFlow<GroqKeyState> = _groq.asStateFlow()

    init {
        viewModelScope.launch {
            keys.hasKey(ProviderId.Groq).collect { has ->
                val masked = if (has) keys.get(ProviderId.Groq)?.let { mask(it) } else null
                _groq.update { it.copy(hasKey = has, maskedKey = masked, editing = it.editing && has) }
            }
        }
    }

    fun onInputChange(value: String) = _groq.update { it.copy(input = value, result = null) }

    fun toggleShowInput() = _groq.update { it.copy(showInput = !it.showInput) }

    fun startChange() = _groq.update { it.copy(editing = true, input = "", result = null) }

    fun cancelEdit() = _groq.update { it.copy(editing = false, input = "", result = null) }

    fun showNote(text: String, isError: Boolean = true) =
        _groq.update { it.copy(result = text, resultIsError = isError) }

    fun remove() {
        viewModelScope.launch {
            keys.clear(ProviderId.Groq)
            _groq.update { it.copy(editing = false, input = "", result = "Key removed.", resultIsError = false) }
        }
    }

    /** Checks the typed key with Groq, then stores it only if it works. [onSaved] runs on success. */
    fun save(onSaved: () -> Unit = {}) {
        val key = _groq.value.input.trim()
        if (key.isEmpty()) {
            showNote("Paste your key first.")
            return
        }
        if (_groq.value.checking) return
        viewModelScope.launch {
            _groq.update { it.copy(checking = true, result = null) }
            val outcome = validator.validate(ProviderId.Groq, key)
            if (outcome.isSuccess) {
                keys.set(ProviderId.Groq, key)
                _groq.update {
                    it.copy(
                        checking = false, editing = false, input = "", showInput = false,
                        result = "Key works", resultIsError = false,
                    )
                }
                onSaved()
            } else {
                val message = (outcome.exceptionOrNull() as? ProviderError)
                    ?.message ?: "Could not check the key. Check your internet connection and try again."
                _groq.update { it.copy(checking = false, result = message, resultIsError = true) }
            }
        }
    }
}
