package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AppTab
import com.example.data.Episode
import com.example.data.EpisodeStatus
import com.example.data.EpisodeUtils
import com.example.data.OutlineApiClient
import com.example.data.OutlineError
import com.example.data.OutlineMethod
import com.example.data.OutlineRequestException
import com.example.data.PersistedPlannerData
import com.example.data.Phase
import com.example.data.PlanData
import com.example.data.PlannerRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlannerUiState(
    val activeTab: AppTab = AppTab.HOME,
    val plan: List<Phase> = PlanData.INITIAL_PLAN,
    val episodes: List<Episode> = PlanData.INITIAL_EPISODES,
    val selectedEpisodeId: String? = null,
    val episodeSearch: String = "",
    val episodeStatusFilter: EpisodeStatus? = null,
    val isDarkMode: Boolean = false,
    val outlineMethod: OutlineMethod = OutlineMethod.TEMPLATE,
    val geminiApiKey: String = "",
    val openAiApiKey: String = "",
    val generatingEpisodeId: String? = null,
    val outlineErrors: Map<String, OutlineError> = emptyMap(),
    val toastMessage: String? = null,
) {
    val selectedEpisode: Episode?
        get() = episodes.firstOrNull { it.id == selectedEpisodeId }

    val nextEpisode: Episode?
        get() = episodes.firstOrNull { it.status == EpisodeStatus.READY }
            ?: episodes.firstOrNull { it.status == EpisodeStatus.DRAFT }

    val totalTasks: Int
        get() = plan.sumOf { it.tasks.size }

    val completedTasks: Int
        get() = plan.sumOf { phase -> phase.tasks.count { it.completed } }

    val progressPercent: Int
        get() = if (totalTasks == 0) 0 else ((completedTasks * 100.0) / totalTasks).toInt()

    val visibleEpisodes: List<Episode>
        get() {
            val query = episodeSearch.trim().lowercase()
            return episodes.filter { ep ->
                (episodeStatusFilter == null || ep.status == episodeStatusFilter) &&
                    "${ep.title} ${ep.description}".lowercase().contains(query)
            }
        }

    fun effectiveApiKey(method: OutlineMethod): String = when (method) {
        OutlineMethod.TEMPLATE -> ""
        OutlineMethod.GEMINI -> geminiApiKey
        OutlineMethod.OPENAI -> openAiApiKey.ifBlank { BuildConfig.OPENAI_API_KEY }
    }

    fun hasSavedUserKey(method: OutlineMethod): Boolean = when (method) {
        OutlineMethod.TEMPLATE -> false
        OutlineMethod.GEMINI -> geminiApiKey.isNotBlank()
        OutlineMethod.OPENAI -> openAiApiKey.isNotBlank()
    }

    fun isSelectedProviderMissingKey(): Boolean =
        outlineMethod != OutlineMethod.TEMPLATE && effectiveApiKey(outlineMethod).isBlank()
}

private data class EphemeralUiState(
    val activeTab: AppTab = AppTab.HOME,
    val selectedEpisodeId: String? = null,
    val episodeSearch: String = "",
    val episodeStatusFilter: EpisodeStatus? = null,
    val generatingEpisodeId: String? = null,
    val outlineErrors: Map<String, OutlineError> = emptyMap(),
    val toastMessage: String? = null,
)

class PlannerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PlannerRepository(application)
    private val ephemeral = MutableStateFlow(EphemeralUiState())
    private var toastJob: Job? = null

    val uiState: StateFlow<PlannerUiState> = combine(
        repository.persistedData,
        ephemeral,
    ) { persisted: PersistedPlannerData, local: EphemeralUiState ->
        PlannerUiState(
            activeTab = local.activeTab,
            plan = persisted.plan,
            episodes = persisted.episodes,
            selectedEpisodeId = local.selectedEpisodeId,
            episodeSearch = local.episodeSearch,
            episodeStatusFilter = local.episodeStatusFilter,
            isDarkMode = persisted.isDarkMode,
            outlineMethod = persisted.outlineMethod,
            geminiApiKey = persisted.geminiApiKey,
            openAiApiKey = persisted.openAiApiKey,
            generatingEpisodeId = local.generatingEpisodeId,
            outlineErrors = local.outlineErrors,
            toastMessage = local.toastMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlannerUiState(),
    )

    fun selectTab(tab: AppTab) {
        ephemeral.update { it.copy(activeTab = tab, selectedEpisodeId = null) }
    }

    fun openEpisode(episodeId: String) {
        ephemeral.update { it.copy(activeTab = AppTab.EPISODES, selectedEpisodeId = episodeId) }
    }

    fun closeEpisode() {
        ephemeral.update { it.copy(selectedEpisodeId = null) }
    }

    fun setEpisodeSearch(query: String) {
        ephemeral.update { it.copy(episodeSearch = query) }
    }

    fun setEpisodeStatusFilter(status: EpisodeStatus?) {
        ephemeral.update { it.copy(episodeStatusFilter = status) }
    }

    fun clearEpisodeFilters() {
        ephemeral.update { it.copy(episodeSearch = "", episodeStatusFilter = null) }
    }

    fun toggleDarkMode() {
        val next = !uiState.value.isDarkMode
        viewModelScope.launch {
            repository.setDarkMode(next)
        }
    }

    fun setOutlineMethod(method: OutlineMethod) {
        viewModelScope.launch {
            repository.setOutlineMethod(method)
        }
    }

    fun saveApiKey(method: OutlineMethod, rawKey: String): Boolean {
        val clean = rawKey.trim()
        if (!EpisodeUtils.isValidApiKey(clean)) {
            showToast("Paste an API key without spaces.")
            return false
        }
        viewModelScope.launch {
            repository.setApiKey(method, clean)
        }
        showToast("${method.label} API key saved on this device.")
        return true
    }

    fun removeApiKey(method: OutlineMethod) {
        viewModelScope.launch {
            repository.setApiKey(method, "")
        }
        showToast("${method.label} API key removed.")
    }

    fun toggleTask(phaseId: String, taskId: String) {
        val updated = uiState.value.plan.map { phase ->
            if (phase.id == phaseId) {
                phase.copy(
                    tasks = phase.tasks.map { task ->
                        if (task.id == taskId) task.copy(completed = !task.completed) else task
                    },
                )
            } else {
                phase
            }
        }
        viewModelScope.launch {
            repository.savePlan(updated)
        }
    }

    fun addEpisode() {
        val newEpisode = Episode(
            id = "e${System.currentTimeMillis()}",
            title = "",
            description = "",
            talkingPoints = listOf(""),
            sociologyHooks = "",
            status = EpisodeStatus.DRAFT,
            scriptOutline = "",
        )
        val updated = listOf(newEpisode) + uiState.value.episodes
        viewModelScope.launch {
            repository.saveEpisodes(updated)
        }
        ephemeral.update {
            it.copy(
                activeTab = AppTab.EPISODES,
                selectedEpisodeId = newEpisode.id,
                episodeSearch = "",
                episodeStatusFilter = null,
            )
        }
        showToast("New episode outline created")
    }

    fun updateEpisode(episodeId: String, transform: (Episode) -> Episode) {
        val updated = uiState.value.episodes.map { ep ->
            if (ep.id == episodeId) transform(ep) else ep
        }
        clearOutlineError(episodeId)
        viewModelScope.launch {
            repository.saveEpisodes(updated)
        }
    }

    fun deleteEpisode(episodeId: String) {
        val updated = uiState.value.episodes.filterNot { it.id == episodeId }
        ephemeral.update { state ->
            state.copy(
                selectedEpisodeId = if (state.selectedEpisodeId == episodeId) null else state.selectedEpisodeId,
                outlineErrors = state.outlineErrors - episodeId,
            )
        }
        viewModelScope.launch {
            repository.saveEpisodes(updated)
        }
        showToast("Episode outline deleted")
    }

    fun clearOutlineError(episodeId: String) {
        ephemeral.update { state ->
            if (episodeId !in state.outlineErrors) state
            else state.copy(outlineErrors = state.outlineErrors - episodeId)
        }
    }

    fun generateScriptOutline(
        episode: Episode,
        methodOverride: OutlineMethod? = null,
    ) {
        val state = uiState.value
        val method = methodOverride ?: state.outlineMethod
        val validation = EpisodeUtils.validateEpisodeForOutline(episode)

        if (!validation.valid) {
            ephemeral.update {
                it.copy(
                    outlineErrors = it.outlineErrors + (
                        episode.id to OutlineError(
                            message = validation.error ?: "Invalid episode details.",
                        )
                    ),
                )
            }
            return
        }

        if (method == OutlineMethod.TEMPLATE) {
            updateEpisode(episode.id) { it.copy(scriptOutline = EpisodeUtils.buildStarterOutline(episode)) }
            showToast("Starter outline added.")
            return
        }

        val apiKey = state.effectiveApiKey(method)
        if (apiKey.isBlank()) {
            ephemeral.update {
                it.copy(
                    outlineErrors = it.outlineErrors + (
                        episode.id to OutlineError(
                            message = "Add a ${method.label} API key to generate an outline.",
                        )
                    ),
                )
            }
            return
        }

        ephemeral.update {
            it.copy(
                generatingEpisodeId = episode.id,
                outlineErrors = it.outlineErrors - episode.id,
            )
        }

        viewModelScope.launch {
            try {
                val prompt = EpisodeUtils.buildScriptOutlinePrompt(episode)
                val scriptOutline = OutlineApiClient.requestScriptOutline(method, apiKey, prompt)
                updateEpisode(episode.id) { it.copy(scriptOutline = scriptOutline) }
                showToast("Script outline generated with ${method.label}.")
            } catch (e: OutlineRequestException) {
                ephemeral.update {
                    it.copy(
                        outlineErrors = it.outlineErrors + (
                            episode.id to OutlineError(
                                message = e.message ?: "Unable to reach the script outline service.",
                                usageLimited = e.status == 429,
                            )
                        ),
                    )
                }
            } catch (e: Exception) {
                ephemeral.update {
                    it.copy(
                        outlineErrors = it.outlineErrors + (
                            episode.id to OutlineError(
                                message = e.message ?: "Unable to reach the script outline service.",
                            )
                        ),
                    )
                }
            } finally {
                ephemeral.update { it.copy(generatingEpisodeId = null) }
            }
        }
    }

    fun resetAllProgress() {
        viewModelScope.launch {
            repository.resetProgress()
        }
        ephemeral.update {
            it.copy(
                selectedEpisodeId = null,
                episodeSearch = "",
                episodeStatusFilter = null,
                outlineErrors = emptyMap(),
            )
        }
        showToast("Progress reset to defaults.")
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        ephemeral.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(3_000)
            ephemeral.update { state ->
                if (state.toastMessage == message) state.copy(toastMessage = null) else state
            }
        }
    }
}
