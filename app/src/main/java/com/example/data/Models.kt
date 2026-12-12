package com.example.data

import kotlinx.serialization.Serializable

@Serializable
data class RoadmapTask(
    val id: String,
    val text: String,
    val description: String,
    val completed: Boolean = false,
    val resourceName: String? = null,
    val resourceUrl: String? = null,
)

@Serializable
data class Phase(
    val id: String,
    val title: String,
    val description: String,
    val tasks: List<RoadmapTask>,
)

@Serializable
enum class EpisodeStatus(val label: String) {
    DRAFT("Draft"),
    READY("Ready to record"),
    RECORDED("Recorded"),
}

@Serializable
data class Episode(
    val id: String,
    val title: String,
    val description: String,
    val talkingPoints: List<String>,
    val sociologyHooks: String,
    val status: EpisodeStatus = EpisodeStatus.DRAFT,
    val scriptOutline: String = "",
)

data class ResourceItem(
    val name: String,
    val category: String,
    val description: String,
    val url: String,
)

enum class OutlineMethod(val id: String, val label: String) {
    TEMPLATE("template", "Off Task template"),
    GEMINI("gemini", "Gemini Pro"),
    OPENAI("openai", "ChatGPT (OpenAI)");

    companion object {
        fun fromId(id: String?): OutlineMethod =
            entries.firstOrNull { it.id == id } ?: TEMPLATE
    }
}

data class OutlineError(
    val message: String,
    val usageLimited: Boolean = false,
)

enum class AppTab(val route: String) {
    HOME("home"),
    ROADMAP("roadmap"),
    EPISODES("episodes"),
    STUDIO("studio"),
    GROWTH("growth"),
    SYSTEM("system"),
}
