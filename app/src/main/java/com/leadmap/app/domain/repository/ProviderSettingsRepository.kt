package com.leadmap.app.domain.repository

import com.leadmap.app.domain.model.ProviderConfig
import com.leadmap.app.domain.model.ProviderType
import kotlinx.coroutines.flow.Flow

interface ProviderSettingsRepository {
    val configFlow: Flow<ProviderConfig>
    suspend fun getConfig(): ProviderConfig
    suspend fun setActiveProvider(provider: ProviderType)
    suspend fun setApiKey(provider: ProviderType, apiKey: String)
    suspend fun setUseDemoFallback(enabled: Boolean)
    suspend fun setDarkThemeOverride(dark: Boolean?)
    suspend fun setDynamicColorEnabled(enabled: Boolean)
}
