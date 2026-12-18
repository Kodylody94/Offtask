package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioEditLogicTest {

    private val avSource = StudioSourceInfo(
        name = "ep3.mp4",
        durationMs = 30_000L,
        hasVideo = true,
        hasAudio = true,
    )

    private val audioOnlySource = StudioSourceInfo(
        name = "ep3.m4a",
        durationMs = 30_000L,
        hasVideo = false,
        hasAudio = true,
    )

    private val videoOnlySource = StudioSourceInfo(
        name = "silent.mp4",
        durationMs = 30_000L,
        hasVideo = true,
        hasAudio = false,
    )

    @Test
    fun parseSecondsToMs_acceptsValidNumbersAndRejectsInvalidOnes() {
        assertEquals(0L, StudioEditLogic.parseSecondsToMs("0"))
        assertEquals(5_000L, StudioEditLogic.parseSecondsToMs(" 5 "))
        assertEquals(12_345L, StudioEditLogic.parseSecondsToMs("12.345"))
        assertEquals(12_346L, StudioEditLogic.parseSecondsToMs("12.3456"))

        assertNull(StudioEditLogic.parseSecondsToMs(""))
        assertNull(StudioEditLogic.parseSecondsToMs("abc"))
        assertNull(StudioEditLogic.parseSecondsToMs("-1"))
        assertNull(StudioEditLogic.parseSecondsToMs("NaN"))
        assertNull(StudioEditLogic.parseSecondsToMs("Infinity"))
        assertNull(StudioEditLogic.parseSecondsToMs("1e30"))
    }

    @Test
    fun formatSeconds_stripsTrailingZerosCleanly() {
        assertEquals("0", StudioEditLogic.formatSeconds(0L))
        assertEquals("0", StudioEditLogic.formatSeconds(-500L))
        assertEquals("5", StudioEditLogic.formatSeconds(5_000L))
        assertEquals("12.5", StudioEditLogic.formatSeconds(12_500L))
        assertEquals("12.345", StudioEditLogic.formatSeconds(12_345L))
    }

    @Test
    fun safeExportFileName_sanitizesTruncatesAndFallsBack() {
        assertEquals("OFF_TASK_Episode_3", StudioEditLogic.safeExportFileName("OFF TASK: Episode #3!"))
        assertEquals("OFF_TASK", StudioEditLogic.safeExportFileName("   !!!   "))
        assertEquals(80, StudioEditLogic.safeExportFileName("a".repeat(120)).length)
    }

    @Test
    fun keepRanges_parseSerializeAndSortInRecordingOrder() {
        val serialized = StudioEditLogic.serializeKeepRanges(
            listOf(TimeRangeMs(15_000L, 20_000L), TimeRangeMs(0L, 5_000L))
        )
        assertEquals("0:5000;15000:20000", serialized)
        val parsed = StudioEditLogic.parseKeepRanges("15000:20000;bad;0:5000;1:2:3")
        assertEquals(
            listOf(TimeRangeMs(0L, 5_000L), TimeRangeMs(15_000L, 20_000L)),
            parsed
        )
    }

    @Test
    fun canAddKeepRange_blocksOverlapReversedOutOfBoundsAndIncompatibleTracks() {
        val existing = listOf(TimeRangeMs(5_000L, 15_000L))

        // Disjoint and touching boundaries are allowed
        assertTrue(StudioEditLogic.canAddKeepRange(0L, 5_000L, existing, avSource, audioOnly = false))
        assertTrue(StudioEditLogic.canAddKeepRange(15_000L, 20_000L, existing, avSource, audioOnly = false))

        // Overlapping, reversed, equal, and out-of-bounds are rejected
        assertFalse(StudioEditLogic.canAddKeepRange(4_000L, 6_000L, existing, avSource, audioOnly = false))
        assertFalse(StudioEditLogic.canAddKeepRange(10_000L, 12_000L, existing, avSource, audioOnly = false))
        assertFalse(StudioEditLogic.canAddKeepRange(14_000L, 20_000L, existing, avSource, audioOnly = false))
        assertFalse(StudioEditLogic.canAddKeepRange(10_000L, 5_000L, emptyList(), avSource, audioOnly = false))
        assertFalse(StudioEditLogic.canAddKeepRange(5_000L, 5_000L, emptyList(), avSource, audioOnly = false))
        assertFalse(StudioEditLogic.canAddKeepRange(0L, 31_000L, emptyList(), avSource, audioOnly = false))

        // Track capability enforcement
        assertFalse(StudioEditLogic.canAddKeepRange(0L, 5_000L, emptyList(), audioOnlySource, audioOnly = false))
        assertTrue(StudioEditLogic.canAddKeepRange(0L, 5_000L, emptyList(), audioOnlySource, audioOnly = true))
        assertTrue(StudioEditLogic.canAddKeepRange(0L, 5_000L, emptyList(), videoOnlySource, audioOnly = false))
        assertFalse(StudioEditLogic.canAddKeepRange(0L, 5_000L, emptyList(), videoOnlySource, audioOnly = true))
    }

    @Test
    fun resolveAndCanRenderSelection_enforcesOrderNonOverlapAndOutputMode() {
        val keep = listOf(TimeRangeMs(15_000L, 20_000L), TimeRangeMs(0L, 5_000L))
        val resolved = StudioEditLogic.resolveExportRanges(keep, startMs = null, endMs = null, avSource, audioOnly = false)
        assertEquals(listOf(TimeRangeMs(0L, 5_000L), TimeRangeMs(15_000L, 20_000L)), resolved)
        assertTrue(StudioEditLogic.canRenderSelection(resolved, avSource, audioOnly = false))

        // Overlapping ranges cannot render
        val overlapping = listOf(TimeRangeMs(0L, 10_000L), TimeRangeMs(9_000L, 15_000L))
        assertFalse(StudioEditLogic.canRenderSelection(overlapping, avSource, audioOnly = false))

        // Falls back to single trim when keep list is empty
        val single = StudioEditLogic.resolveExportRanges(emptyList(), 5_000L, 15_000L, avSource, audioOnly = true)
        assertEquals(listOf(TimeRangeMs(5_000L, 15_000L)), single)
        assertTrue(StudioEditLogic.canRenderSelection(single, avSource, audioOnly = true))
    }

    @Test
    fun shouldShowRangeError_avoidsFalseAlarmWhenValidKeepSectionsExist() {
        val keep = listOf(TimeRangeMs(0L, 5_000L))
        assertFalse(StudioEditLogic.shouldShowRangeError("", "", singleTrimValid = false, keepRanges = keep))
        assertTrue(StudioEditLogic.shouldShowRangeError("abc", "", singleTrimValid = false, keepRanges = keep))
        assertTrue(StudioEditLogic.shouldShowRangeError("", "", singleTrimValid = false, keepRanges = emptyList()))
        assertFalse(StudioEditLogic.shouldShowRangeError("0", "5", singleTrimValid = true, keepRanges = emptyList()))
    }
}
