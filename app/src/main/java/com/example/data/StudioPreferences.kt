package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.EngineMode
import com.example.model.StudioSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "opencode_studio_prefs"
)

class StudioPreferences(private val context: Context) {

    private object Keys {
        val ACTIVE_SKILL_IDS = stringSetPreferencesKey("active_skill_ids")
        val HIGH_MOTION = booleanPreferencesKey("high_motion_enabled")
        val ENGINE_MODE = stringPreferencesKey("engine_mode")
        val IS_OFFLINE_MODE = booleanPreferencesKey("is_offline_mode")
        val API_BASE_URL = stringPreferencesKey("api_base_url")
        val API_MODEL = stringPreferencesKey("api_model")
        val API_KEY = stringPreferencesKey("api_key")
        val OFFLINE_BASE_URL = stringPreferencesKey("offline_base_url")
        val OFFLINE_MODEL_NAME = stringPreferencesKey("offline_model_name")
        val OFFLINE_MODEL_FILE = stringPreferencesKey("offline_model_file")
        val ROUTER_DASHBOARD_URL = stringPreferencesKey("router_dashboard_url")
        val SYSTEM_PREFIX = stringPreferencesKey("system_prefix")
        val STARTERS_SEEDED = booleanPreferencesKey("starter_skills_seeded")
    }

    val activeSkillIds: Flow<Set<String>> = context.studioDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_SKILL_IDS] ?: emptySet()
    }

    val settings: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        val modeName = prefs[Keys.ENGINE_MODE] ?: EngineMode.SHELL.name
        val mode = EngineMode.entries.firstOrNull { it.name == modeName } ?: EngineMode.SHELL
        StudioSettings(
            highMotionEnabled = prefs[Keys.HIGH_MOTION] ?: true,
            engineMode = mode,
            isOfflineMode = prefs[Keys.IS_OFFLINE_MODE] ?: false,
            apiBaseUrl = prefs[Keys.API_BASE_URL] ?: "http://127.0.0.1:4096",
            apiModel = prefs[Keys.API_MODEL] ?: "opencode-default",
            apiKey = prefs[Keys.API_KEY] ?: "",
            offlineBaseUrl = prefs[Keys.OFFLINE_BASE_URL] ?: "http://127.0.0.1:11434/v1",
            offlineModelName = prefs[Keys.OFFLINE_MODEL_NAME] ?: "qwen2.5-coder:3b",
            offlineModelFileName = prefs[Keys.OFFLINE_MODEL_FILE] ?: "",
            routerDashboardUrl = prefs[Keys.ROUTER_DASHBOARD_URL] ?: "http://127.0.0.1:20128",
            systemPrefix = prefs[Keys.SYSTEM_PREFIX]
                ?: "You are OpenCode Pocket Studio assistant. Be concise, accurate, and output runnable code blocks."
        )
    }

    val startersSeeded: Flow<Boolean> = context.studioDataStore.data.map { prefs ->
        prefs[Keys.STARTERS_SEEDED] ?: false
    }

    suspend fun markStartersSeeded(initialActiveIds: Set<String>) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.STARTERS_SEEDED] = true
            val existing = prefs[Keys.ACTIVE_SKILL_IDS] ?: emptySet()
            prefs[Keys.ACTIVE_SKILL_IDS] = existing + initialActiveIds
        }
    }

    suspend fun setSkillActive(skillId: String, active: Boolean) {
        context.studioDataStore.edit { prefs ->
            val current = (prefs[Keys.ACTIVE_SKILL_IDS] ?: emptySet()).toMutableSet()
            if (active) current.add(skillId) else current.remove(skillId)
            prefs[Keys.ACTIVE_SKILL_IDS] = current
        }
    }

    suspend fun removeActiveSkill(skillId: String) {
        context.studioDataStore.edit { prefs ->
            val current = (prefs[Keys.ACTIVE_SKILL_IDS] ?: emptySet()).toMutableSet()
            current.remove(skillId)
            prefs[Keys.ACTIVE_SKILL_IDS] = current
        }
    }

    suspend fun setHighMotion(enabled: Boolean) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.HIGH_MOTION] = enabled
        }
    }

    suspend fun setEngineMode(mode: EngineMode) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.ENGINE_MODE] = mode.name
        }
    }

    suspend fun setOfflineMode(offline: Boolean) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.IS_OFFLINE_MODE] = offline
            if (offline) {
                prefs[Keys.ENGINE_MODE] = EngineMode.API.name
            }
        }
    }

    suspend fun updateOfflineModelConfig(
        baseUrl: String,
        modelName: String,
        modelFileName: String
    ) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.OFFLINE_BASE_URL] = baseUrl.trim()
            prefs[Keys.OFFLINE_MODEL_NAME] = modelName.trim().ifEmpty { "local-model" }
            prefs[Keys.OFFLINE_MODEL_FILE] = modelFileName.trim()
        }
    }

    suspend fun applyRouterApiKey(
        baseUrl: String,
        dashboardUrl: String,
        apiKey: String,
        model: String
    ) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.API_BASE_URL] = baseUrl.trim()
            prefs[Keys.ROUTER_DASHBOARD_URL] = dashboardUrl.trim()
            prefs[Keys.API_KEY] = apiKey.trim()
            if (model.isNotBlank()) prefs[Keys.API_MODEL] = model.trim()
            prefs[Keys.IS_OFFLINE_MODE] = false
            prefs[Keys.ENGINE_MODE] = EngineMode.API.name
        }
    }

    suspend fun updateEndpointSettings(
        mode: EngineMode,
        baseUrl: String,
        model: String,
        apiKey: String,
        systemPrefix: String
    ) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.ENGINE_MODE] = mode.name
            prefs[Keys.API_BASE_URL] = baseUrl.trim()
            prefs[Keys.API_MODEL] = model.trim().ifEmpty { "opencode-default" }
            prefs[Keys.API_KEY] = apiKey.trim()
            prefs[Keys.SYSTEM_PREFIX] = systemPrefix.trim()
        }
    }
}
