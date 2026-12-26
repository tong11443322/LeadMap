package com.leadmap.app.data.repository

import com.leadmap.app.data.local.ProviderPreferencesDataStore
import com.leadmap.app.domain.model.ProviderConfig
import com.leadmap.app.domain.model.ProviderType
import com.leadmap.app.domain.repository.ProviderSettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProviderSettingsRepositoryImpl @Inject constructor(
    private val dataStore: ProviderPreferencesDataStore
) : ProviderSettingsRepository {
    override val configFlow: Flow<ProviderConfig> = dataStore.configFlow
    override suspend fun getConfig(): ProviderConfig = dataStore.getConfig()
    override suspend fun setActiveProvider(provider: ProviderType) = dataStore.setActiveProvider(provider)
    override suspend fun setApiKey(provider: ProviderType, apiKey: String) = dataStore.setApiKey(provider, apiKey)
    override suspend fun setUseDemoFallback(enabled: Boolean) = dataStore.setUseDemoFallback(enabled)
    override suspend fun setDarkThemeOverride(dark: Boolean?) = dataStore.setDarkThemeOverride(dark)
    override suspend fun setDynamicColorEnabled(enabled: Boolean) = dataStore.setDynamicColorEnabled(enabled)
}
