package com.leadmap.app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leadmap.app.domain.model.ConnectionTestResult
import com.leadmap.app.domain.model.ProviderConfig
import com.leadmap.app.domain.model.ProviderType
import com.leadmap.app.domain.repository.PlaceSearchRepository
import com.leadmap.app.domain.repository.ProviderSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProviderSettingsUiState(
    val config: ProviderConfig = ProviderConfig(),
    val apiKeyDrafts: Map<ProviderType, String> = emptyMap(),
    val testingProvider: ProviderType? = null,
    val testResults: Map<ProviderType, ConnectionTestResult> = emptyMap()
)

sealed interface ProviderSettingsEvent {
    data class ShowMessage(val message: String) : ProviderSettingsEvent
}

@HiltViewModel
class ProviderSettingsViewModel @Inject constructor(
    private val settingsRepository: ProviderSettingsRepository,
    private val searchRepository: PlaceSearchRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProviderSettingsUiState())
    val uiState: StateFlow<ProviderSettingsUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ProviderSettingsEvent>()
    val events: SharedFlow<ProviderSettingsEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            settingsRepository.configFlow.collect { config ->
                _uiState.update { current ->
                    val mergedDrafts = current.apiKeyDrafts.toMutableMap()
                    ProviderType.entries.forEach { p ->
                        if (!mergedDrafts.containsKey(p)) {
                            mergedDrafts[p] = config.keyFor(p)
                        }
                    }
                    current.copy(config = config, apiKeyDrafts = mergedDrafts)
                }
            }
        }
    }

    fun onSelectProvider(provider: ProviderType) {
        viewModelScope.launch {
            settingsRepository.setActiveProvider(provider)
            _events.emit(
                ProviderSettingsEvent.ShowMessage("เปิดใช้งาน ${provider.displayName} เรียบร้อย")
            )
        }
    }

    fun onApiKeyDraftChanged(provider: ProviderType, value: String) {
        _uiState.update { current ->
            current.copy(
                apiKeyDrafts = current.apiKeyDrafts.toMutableMap().apply { put(provider, value) }
            )
        }
    }

    fun onSaveApiKey(provider: ProviderType) {
        val key = _uiState.value.apiKeyDrafts[provider].orEmpty().trim()
        viewModelScope.launch {
            settingsRepository.setApiKey(provider, key)
            _events.emit(
                ProviderSettingsEvent.ShowMessage("บันทึก API Key ของ ${provider.shortName} สำเร็จ")
            )
        }
    }

    fun onTestConnection(provider: ProviderType) {
        val draftKey = _uiState.value.apiKeyDrafts[provider].orEmpty().trim()
        viewModelScope.launch {
            _uiState.update { it.copy(testingProvider = provider) }
            val result = searchRepository.testProviderConnection(provider, apiKeyOverride = draftKey)
            _uiState.update { current ->
                current.copy(
                    testingProvider = null,
                    testResults = current.testResults.toMutableMap().apply { put(provider, result) }
                )
            }
            _events.emit(ProviderSettingsEvent.ShowMessage(result.message))
        }
    }

    fun onToggleDemoFallback(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setUseDemoFallback(enabled)
        }
    }

    fun onSelectDarkThemeOverride(dark: Boolean?) {
        viewModelScope.launch {
            settingsRepository.setDarkThemeOverride(dark)
        }
    }

    fun onToggleDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDynamicColorEnabled(enabled)
        }
    }
}
