package com.example.data

object EpisodeUtils {
    private val validApiKeyRegex = Regex("^[!-~]+$")

    data class ValidationResult(
        val valid: Boolean,
        val error: String? = null,
    )

    fun isValidApiKey(value: String): Boolean = validApiKeyRegex.matches(value.trim())

    private fun cleanTalkingPoints(episode: Episode): List<String> =
        episode.talkingPoints.map { it.trim() }.filter { it.isNotEmpty() }

    fun validateEpisodeForOutline(episode: Episode): ValidationResult {
        if (episode.title.trim().isEmpty()) {
            return ValidationResult(
                valid = false,
                error = "Please provide an episode title before generating a script outline.",
            )
        }
        if (cleanTalkingPoints(episode).isEmpty()) {
            return ValidationResult(
                valid = false,
                error = "Please add at least one talking point to generate a script outline.",
            )
        }
        return ValidationResult(valid = true)
    }

    fun buildStarterOutline(episode: Episode): String {
        val title = episode.title.trim()
        val thesis = episode.description.trim()
        val hook = episode.sociologyHooks.trim()
        val points = cleanTalkingPoints(episode)

        val lines = mutableListOf(
            title,
            "",
            "1. Cold open",
            hook.ifEmpty { "Open with a familiar situation or a question that makes the topic personal." },
            "",
            "2. Introduce the episode",
            thesis.ifEmpty { "Explain what prompted this conversation and what listeners will take away." },
            "",
            "3. Main conversation",
        )
        points.forEachIndexed { index, point ->
            lines += "   ${index + 1}. $point"
        }
        lines += listOf(
            "   Invite each host to offer a take. Add a real example and leave room for a different perspective.",
            "",
            "4. Clip moment",
            "Pick one surprising takeaway. Give just enough context for the clip to stand on its own.",
            "",
            "5. Wrap-up",
            "Recap the takeaway in one sentence. End with a question listeners can answer from their own experience.",
        )
        return lines.joinToString("\n")
    }

    fun buildScriptOutlinePrompt(episode: Episode): String {
        val cleanTitle = episode.title.trim()
        val cleanDesc = episode.description.trim()
        val cleanHooks = episode.sociologyHooks.trim()
        val cleanPoints = cleanTalkingPoints(episode)

        val lines = mutableListOf(
            "Create a ready-to-record outline for Off Task Podcast, a three-host show about culture, relationships, current events, and strange stories.",
            "",
            "EPISODE TITLE: $cleanTitle",
        )
        if (cleanDesc.isNotEmpty()) {
            lines += "EPISODE THESIS / DESCRIPTION: $cleanDesc"
        }
        if (cleanHooks.isNotEmpty()) {
            lines += "DISCUSSION HOOK: $cleanHooks"
        }
        lines += "KEY TALKING POINTS:"
        cleanPoints.forEachIndexed { index, pt ->
            lines += "${index + 1}. $pt"
        }
        lines += listOf(
            "",
            "Structure the script outline clearly with the following sections:",
            "1. Cold Open Hook (0:00 - 1:30): A provocative question or real-world observation to grab listeners immediately.",
            "2. Introduce the topic (1:30 - 4:00): Explain what prompted the conversation and why it matters.",
            "3. Main conversation: Give all three hosts room for distinct takes, with concrete prompts, examples, and transitions.",
            "4. \"Off Task\" Hot Take & Clip Moment: A punchy 45-second vertical video clip moment designed for TikTok/Reels discovery.",
            "5. Outro & Listener Call-to-Action: A thought-provoking closing question to drive comments and community discussion.",
        )
        return lines.joinToString("\n")
    }

    fun formatEpisodeExportNotes(episode: Episode): String {
        val cleanedPoints = cleanTalkingPoints(episode)
        val pointsList = if (cleanedPoints.isNotEmpty()) {
            cleanedPoints.joinToString("\n") { "- $it" }
        } else {
            "- (No talking points added yet)"
        }

        val sections = mutableListOf(
            "OFF TASK PODCAST · RECORDING NOTES",
            "",
            "EPISODE: ${episode.title}",
            "STATUS: ${episode.status.name}",
            "DESCRIPTION: ${episode.description.ifBlank { "N/A" }}",
            "",
            "TALKING POINTS:",
            pointsList,
            "",
            "DISCUSSION HOOK:",
            episode.sociologyHooks.ifBlank { "N/A" },
        )

        val outline = episode.scriptOutline.trim()
        if (outline.isNotEmpty()) {
            sections += listOf("", "SCRIPT OUTLINE:", outline)
        }
        return sections.joinToString("\n").trim()
    }
}
