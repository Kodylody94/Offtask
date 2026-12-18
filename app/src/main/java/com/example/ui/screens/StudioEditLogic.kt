package com.example.ui.screens

import java.util.Locale
import kotlin.math.round

data class StudioSourceInfo(
    val name: String,
    val durationMs: Long,
    val hasVideo: Boolean,
    val hasAudio: Boolean,
)

data class TimeRangeMs(
    val startMs: Long,
    val endMs: Long,
) {
    val durationMs: Long get() = endMs - startMs
}

object StudioEditLogic {
    private const val MAX_SECONDS = (Long.MAX_VALUE / 1000L).toDouble()

    fun parseSecondsToMs(text: String): Long? {
        val n = text.trim().toDoubleOrNull() ?: return null
        if (!n.isFinite() || n < 0.0 || n > MAX_SECONDS) return null
        return round(n * 1000.0).toLong()
    }

    fun formatSeconds(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        return String.format(Locale.US, "%.3f", safe / 1000.0)
            .trimEnd('0')
            .trimEnd('.')
            .ifEmpty { "0" }
    }

    fun safeExportFileName(title: String): String =
        title
            .replace(Regex("[^a-zA-Z0-9_-]+"), "_")
            .trim('_')
            .take(80)
            .ifBlank { "OFF_TASK" }

    fun parseKeepRanges(serialized: String): List<TimeRangeMs> =
        serialized
            .split(";")
            .mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size != 2) return@mapNotNull null
                val start = parts[0].toLongOrNull() ?: return@mapNotNull null
                val end = parts[1].toLongOrNull() ?: return@mapNotNull null
                TimeRangeMs(start, end)
            }
            .sortedBy { it.startMs }

    fun serializeKeepRanges(ranges: List<TimeRangeMs>): String =
        ranges
            .sortedBy { it.startMs }
            .joinToString(";") { "${it.startMs}:${it.endMs}" }

    fun supportsOutputMode(source: StudioSourceInfo, audioOnly: Boolean): Boolean =
        if (audioOnly) source.hasAudio else source.hasVideo

    fun isSingleTrimValid(
        startMs: Long?,
        endMs: Long?,
        source: StudioSourceInfo?,
        audioOnly: Boolean,
    ): Boolean {
        val info = source ?: return false
        if (startMs == null || endMs == null) return false
        return startMs >= 0L &&
            startMs < endMs &&
            endMs <= info.durationMs &&
            supportsOutputMode(info, audioOnly)
    }

    fun canAddKeepRange(
        startMs: Long?,
        endMs: Long?,
        existing: List<TimeRangeMs>,
        source: StudioSourceInfo?,
        audioOnly: Boolean,
    ): Boolean {
        if (!isSingleTrimValid(startMs, endMs, source, audioOnly)) return false
        val start = startMs!!
        val end = endMs!!
        return existing.none { range -> start < range.endMs && end > range.startMs }
    }

    fun resolveExportRanges(
        keepRanges: List<TimeRangeMs>,
        startMs: Long?,
        endMs: Long?,
        source: StudioSourceInfo?,
        audioOnly: Boolean,
    ): List<TimeRangeMs> =
        when {
            keepRanges.isNotEmpty() -> keepRanges.sortedBy { it.startMs }
            isSingleTrimValid(startMs, endMs, source, audioOnly) -> listOf(TimeRangeMs(startMs!!, endMs!!))
            else -> emptyList()
        }

    fun canRenderSelection(
        ranges: List<TimeRangeMs>,
        source: StudioSourceInfo?,
        audioOnly: Boolean,
    ): Boolean {
        val info = source ?: return false
        if (ranges.isEmpty() || !supportsOutputMode(info, audioOnly)) return false
        val sorted = ranges.sortedBy { it.startMs }
        return sorted.all { it.startMs >= 0L && it.startMs < it.endMs && it.endMs <= info.durationMs } &&
            sorted.zipWithNext().all { (first, second) -> first.endMs <= second.startMs }
    }

    fun shouldShowRangeError(
        startText: String,
        endText: String,
        singleTrimValid: Boolean,
        keepRanges: List<TimeRangeMs>,
    ): Boolean {
        if (singleTrimValid) return false
        if (keepRanges.isEmpty()) return true
        return startText.isNotBlank() || endText.isNotBlank()
    }
}
