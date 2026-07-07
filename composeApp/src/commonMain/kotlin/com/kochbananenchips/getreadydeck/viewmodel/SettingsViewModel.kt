package com.kochbananenchips.getreadydeck.viewmodel

import com.kochbananenchips.getreadydeck.repository.AppSettings
import com.kochbananenchips.getreadydeck.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SettingsState(
    val geminiApiKey: String = "",
    val isSaved: Boolean = false
)

class SettingsViewModel(
    private val repository: SettingsRepository
) {
    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        loadSettings()
    }

    fun loadSettings() {
        val settings = repository.getSettings()
        _state.update { 
            it.copy(
                geminiApiKey = settings.geminiApiKey,
                isSaved = false
            )
        }
    }

    fun updateApiKey(apiKey: String) {
        _state.update { it.copy(geminiApiKey = apiKey, isSaved = false) }
    }

    fun saveSettings() {
        val current = _state.value
        repository.saveSettings(AppSettings(geminiApiKey = current.geminiApiKey.trim()))
        _state.update { it.copy(isSaved = true) }
    }

    fun resetSavedStatus() {
        _state.update { it.copy(isSaved = false) }
    }
}
