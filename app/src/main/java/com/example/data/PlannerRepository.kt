package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.plannerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "off_task_planner_store",
)

data class PersistedPlannerData(
    val plan: List<Phase> = PlanData.INITIAL_PLAN,
    val episodes: List<Episode> = PlanData.INITIAL_EPISODES,
    val isDarkMode: Boolean = false,
    val outlineMethod: OutlineMethod = OutlineMethod.TEMPLATE,
    val geminiApiKey: String = "",
    val openAiApiKey: String = "",
)

class PlannerRepository(context: Context) {
    private val dataStore = context.applicationContext.plannerDataStore
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val PLAN = stringPreferencesKey("off_task_plan")
        val EPISODES = stringPreferencesKey("off_task_episodes")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val OUTLINE_METHOD = stringPreferencesKey("off_task_outline_method")
        val GEMINI_API_KEY = stringPreferencesKey("outline_api_key_gemini")
        val OPENAI_API_KEY = stringPreferencesKey("outline_api_key_openai")
    }

    val persistedData: Flow<PersistedPlannerData> = dataStore.data.map { prefs ->
        val plan = prefs[Keys.PLAN]?.let { raw ->
            runCatching { json.decodeFromString<List<Phase>>(raw) }.getOrNull()
        } ?: PlanData.INITIAL_PLAN

        val episodes = prefs[Keys.EPISODES]?.let { raw ->
            runCatching { json.decodeFromString<List<Episode>>(raw) }.getOrNull()
        } ?: PlanData.INITIAL_EPISODES

        PersistedPlannerData(
            plan = PlanData.updateStarterRoadmap(plan),
            episodes = PlanData.updateStarterEpisodes(episodes),
            isDarkMode = prefs[Keys.DARK_MODE] ?: false,
            outlineMethod = OutlineMethod.fromId(prefs[Keys.OUTLINE_METHOD]),
            geminiApiKey = prefs[Keys.GEMINI_API_KEY].orEmpty(),
            openAiApiKey = prefs[Keys.OPENAI_API_KEY].orEmpty(),
        )
    }

    suspend fun savePlan(plan: List<Phase>) {
        dataStore.edit { prefs ->
            prefs[Keys.PLAN] = json.encodeToString(plan)
        }
    }

    suspend fun saveEpisodes(episodes: List<Episode>) {
        dataStore.edit { prefs ->
            prefs[Keys.EPISODES] = json.encodeToString(episodes)
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }

    suspend fun setOutlineMethod(method: OutlineMethod) {
        dataStore.edit { prefs ->
            prefs[Keys.OUTLINE_METHOD] = method.id
        }
    }

    suspend fun setApiKey(method: OutlineMethod, key: String) {
        val prefKey = when (method) {
            OutlineMethod.GEMINI -> Keys.GEMINI_API_KEY
            OutlineMethod.OPENAI -> Keys.OPENAI_API_KEY
            OutlineMethod.TEMPLATE -> return
        }
        val clean = key.trim()
        dataStore.edit { prefs ->
            if (clean.isEmpty()) {
                prefs.remove(prefKey)
            } else {
                prefs[prefKey] = clean
            }
        }
    }

    suspend fun resetProgress() {
        dataStore.edit { prefs ->
            prefs[Keys.PLAN] = json.encodeToString(PlanData.INITIAL_PLAN)
            prefs[Keys.EPISODES] = json.encodeToString(PlanData.INITIAL_EPISODES)
        }
    }
}
