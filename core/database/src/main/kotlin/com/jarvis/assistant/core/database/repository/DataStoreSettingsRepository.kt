package com.jarvis.assistant.core.database.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.jarvis.assistant.core.domain.interfaces.SettingsRepository
import com.jarvis.assistant.core.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jarvisDataStore: DataStore<Preferences> by preferencesDataStore(name = "jarvis_settings")

class DataStoreSettingsRepository(
    private val context: Context,
    private val hasOnlineApiKeyFlow: () -> Boolean
) : SettingsRepository {

    private object Keys {
        val BRAIN_MODE = stringPreferencesKey("brain_mode")
        val ASSISTANT_NAME = stringPreferencesKey("assistant_name")
        val LANGUAGE = stringPreferencesKey("language_pref")
        val FORMALITY = stringPreferencesKey("formality_level")
        val SPOKEN_RESPONSES = booleanPreferencesKey("spoken_responses")
        val ONLINE_PROVIDER = stringPreferencesKey("online_provider")
        val ONLINE_BASE_URL = stringPreferencesKey("online_base_url")
        val ONLINE_MODEL_ID = stringPreferencesKey("online_model_id")
        val SELECTED_OFFLINE_MODEL_ID = stringPreferencesKey("selected_offline_model_id")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    override fun observeBrainMode(): Flow<BrainMode> = context.jarvisDataStore.data.map { prefs ->
        runCatching {
            BrainMode.valueOf(prefs[Keys.BRAIN_MODE] ?: BrainMode.AUTO.name)
        }.getOrDefault(BrainMode.AUTO)
    }

    override fun observePersonality(): Flow<PersonalityProfile> = context.jarvisDataStore.data.map { prefs ->
        PersonalityProfile(
            assistantName = prefs[Keys.ASSISTANT_NAME] ?: "J.A.R.V.I.S.",
            language = runCatching {
                LanguagePreference.valueOf(prefs[Keys.LANGUAGE] ?: LanguagePreference.AUTO.name)
            }.getOrDefault(LanguagePreference.AUTO),
            formality = runCatching {
                FormalityLevel.valueOf(prefs[Keys.FORMALITY] ?: FormalityLevel.BALANCED_FRIENDLY.name)
            }.getOrDefault(FormalityLevel.BALANCED_FRIENDLY),
            spokenResponsesEnabled = prefs[Keys.SPOKEN_RESPONSES] ?: false
        )
    }

    override fun observeOnlineConfig(): Flow<OnlineProviderConfig> = context.jarvisDataStore.data.map { prefs ->
        val provider = runCatching {
            OnlineProviderType.valueOf(prefs[Keys.ONLINE_PROVIDER] ?: OnlineProviderType.GEMINI.name)
        }.getOrDefault(OnlineProviderType.GEMINI)
        OnlineProviderConfig(
            providerType = provider,
            baseUrl = prefs[Keys.ONLINE_BASE_URL]?.takeIf { it.isNotBlank() } ?: provider.defaultBaseUrl,
            modelId = prefs[Keys.ONLINE_MODEL_ID]?.takeIf { it.isNotBlank() } ?: provider.defaultModel,
            hasApiKey = hasOnlineApiKeyFlow()
        )
    }

    override fun observeSelectedOfflineModelId(): Flow<String?> =
        context.jarvisDataStore.data.map { it[Keys.SELECTED_OFFLINE_MODEL_ID] }

    override fun observeMemoryEnabled(): Flow<Boolean> =
        context.jarvisDataStore.data.map { it[Keys.MEMORY_ENABLED] ?: true }

    override fun observeOnboardingCompleted(): Flow<Boolean> =
        context.jarvisDataStore.data.map { it[Keys.ONBOARDING_COMPLETED] ?: false }

    override suspend fun setBrainMode(mode: BrainMode) {
        context.jarvisDataStore.edit { it[Keys.BRAIN_MODE] = mode.name }
    }

    override suspend fun setPersonality(profile: PersonalityProfile) {
        context.jarvisDataStore.edit {
            it[Keys.ASSISTANT_NAME] = profile.assistantName.ifBlank { "J.A.R.V.I.S." }
            it[Keys.LANGUAGE] = profile.language.name
            it[Keys.FORMALITY] = profile.formality.name
            it[Keys.SPOKEN_RESPONSES] = profile.spokenResponsesEnabled
        }
    }

    override suspend fun setOnlineConfig(config: OnlineProviderConfig) {
        context.jarvisDataStore.edit {
            it[Keys.ONLINE_PROVIDER] = config.providerType.name
            it[Keys.ONLINE_BASE_URL] = config.baseUrl.ifBlank { config.providerType.defaultBaseUrl }
            it[Keys.ONLINE_MODEL_ID] = config.modelId.ifBlank { config.providerType.defaultModel }
        }
    }

    override suspend fun setSelectedOfflineModelId(modelId: String?) {
        context.jarvisDataStore.edit {
            if (modelId == null) it.remove(Keys.SELECTED_OFFLINE_MODEL_ID)
            else it[Keys.SELECTED_OFFLINE_MODEL_ID] = modelId
        }
    }

    override suspend fun setMemoryEnabled(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.MEMORY_ENABLED] = enabled }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.jarvisDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }
}
