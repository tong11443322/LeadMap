package com.leadmap.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.leadmap.app.domain.model.ProviderConfig
import com.leadmap.app.domain.model.ProviderType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.providerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "leadmap_provider_prefs"
)

@Singleton
class ProviderPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ACTIVE_PROVIDER = stringPreferencesKey("active_provider")
        val USE_DEMO_FALLBACK = booleanPreferencesKey("use_demo_fallback")
        val DARK_THEME_MODE = stringPreferencesKey("dark_theme_mode") // "SYSTEM", "LIGHT", "DARK"
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")

        fun apiKeyFor(provider: ProviderType) = stringPreferencesKey("api_key_${provider.name.lowercase()}")
    }

    val configFlow: Flow<ProviderConfig> = context.providerDataStore.data.map { prefs ->
        val provider = prefs[Keys.ACTIVE_PROVIDER]?.let { name ->
            runCatching { ProviderType.valueOf(name) }.getOrNull()
        } ?: ProviderType.OSM

        val apiKeys = ProviderType.entries.associateWith { p ->
            prefs[Keys.apiKeyFor(p)].orEmpty()
        }

        val darkOverride = when (prefs[Keys.DARK_THEME_MODE]) {
            "DARK" -> true
            "LIGHT" -> false
            else -> null
        }

        ProviderConfig(
            activeProvider = provider,
            apiKeys = apiKeys,
            useDemoFallbackWhenUnavailable = prefs[Keys.USE_DEMO_FALLBACK] ?: true,
            darkThemeOverride = darkOverride,
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: true
        )
    }

    suspend fun getConfig(): ProviderConfig = configFlow.first()

    suspend fun setActiveProvider(provider: ProviderType) {
        context.providerDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_PROVIDER] = provider.name
        }
    }

    suspend fun setApiKey(provider: ProviderType, apiKey: String) {
        context.providerDataStore.edit { prefs ->
            prefs[Keys.apiKeyFor(provider)] = apiKey.trim()
        }
    }

    suspend fun setUseDemoFallback(enabled: Boolean) {
        context.providerDataStore.edit { prefs ->
            prefs[Keys.USE_DEMO_FALLBACK] = enabled
        }
    }

    suspend fun setDarkThemeOverride(dark: Boolean?) {
        context.providerDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME_MODE] = when (dark) {
                true -> "DARK"
                false -> "LIGHT"
                null -> "SYSTEM"
            }
        }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        context.providerDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR] = enabled
        }
    }
}
