package com.zaitxcode.opencut.ui.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewFrameStepTest {
    @Test
    fun followsExportTimestampsAtThirtyFramesPerSecond() {
        assertEquals(33_333L, stepPreviewFrame(0L, 1_000_000L, 30f, forward = true))
        assertEquals(66_666L, stepPreviewFrame(33_333L, 1_000_000L, 30f, forward = true))
        assertEquals(100_000L, stepPreviewFrame(66_666L, 1_000_000L, 30f, forward = true))
        assertEquals(66_666L, stepPreviewFrame(100_000L, 1_000_000L, 30f, forward = false))
        assertEquals(33_333L, stepPreviewFrame(66_666L, 1_000_000L, 30f, forward = false))
    }

    @Test
    fun stepsFromArbitrarySeekPositionToNearestFrameInDirection() {
        assertEquals(40_000L, stepPreviewFrame(59_000L, 1_000_000L, 25f, forward = false))
        assertEquals(80_000L, stepPreviewFrame(59_000L, 1_000_000L, 25f, forward = true))
    }

    @Test
    fun staysWithinTheRenderableDuration() {
        assertEquals(0L, stepPreviewFrame(0L, 1_000_000L, 30f, forward = false))
        assertEquals(966_666L, stepPreviewFrame(966_666L, 1_000_000L, 30f, forward = true))
        assertEquals(966_666L, stepPreviewFrame(1_000_000L, 1_000_000L, 30f, forward = false))
        assertEquals(0L, stepPreviewFrame(0L, 0L, 30f, forward = true))
    }
}
