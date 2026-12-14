package com.zaitxcode.opencut.ui.editor

import com.zaitxcode.opencut.core.model.Material
import com.zaitxcode.opencut.core.model.MaterialKind
import com.zaitxcode.opencut.core.model.Segment
import com.zaitxcode.opencut.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimelineMediaTest {
    @Test
    fun repeatedVideoUsesEachSegmentsSourceMidpoint() {
        val video = Material("asset", MaterialKind.VIDEO, "file:///clip.mp4")
        val first = Segment("first", video.id, source = TimeRange(0L, 2_000_000L))
        val second = Segment("second", video.id, source = TimeRange(4_000_000L, 2_000_000L))

        assertEquals(1_000_000L, timelineMediaKey(video, first)?.sampleUs)
        assertEquals(5_000_000L, timelineMediaKey(video, second)?.sampleUs)
        assertNotEquals(timelineMediaKey(video, first), timelineMediaKey(video, second))
    }

    @Test
    fun audioCutsShareOneEnvelopeAndUnlinkedMediaHasNoSamples() {
        val audio = Material("asset", MaterialKind.AUDIO, "file:///song.m4a", durationUs = 5_000_000L)
        val first = Segment("first", audio.id, source = TimeRange(0L, 2_000_000L))
        val second = Segment("second", audio.id, source = TimeRange(3_000_000L, 2_000_000L))

        assertEquals(timelineMediaKey(audio, first), timelineMediaKey(audio, second))
        assertNull(timelineMediaKey(audio.copy(path = ""), first))
    }

    @Test
    fun decodedTimestampsStayWithinWaveformBuckets() {
        assertEquals(0, waveformBucket(-1L, 2_000_000L, 256))
        assertEquals(128, waveformBucket(1_000_000L, 2_000_000L, 256))
        assertEquals(255, waveformBucket(2_100_000L, 2_000_000L, 256))
    }
}
