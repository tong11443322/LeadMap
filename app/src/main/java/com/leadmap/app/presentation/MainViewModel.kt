package com.leadmap.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leadmap.app.domain.model.ProviderConfig
import com.leadmap.app.domain.repository.LeadRepository
import com.leadmap.app.domain.repository.ProviderSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: ProviderSettingsRepository,
    leadRepository: LeadRepository
) : ViewModel() {

    val config: StateFlow<ProviderConfig> = settingsRepository.configFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProviderConfig()
    )

    val savedLeadsCount: StateFlow<Int> = leadRepository.observeLeadIds()
        .map { it.size }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )
}
