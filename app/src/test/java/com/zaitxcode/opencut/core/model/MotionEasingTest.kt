package com.zaitxcode.opencut.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionEasingTest {
    @Test
    fun oldKeyframesStayLinearAndAnOutgoingPresetChangesTheSameEvaluator() {
        val start = Keyframe("start", KeyframeKind.VIDEO)
        val end = Keyframe("end", KeyframeKind.VIDEO, timeOffsetUs = 1000, rotation = 90f)
        fun sample(keyframe: Keyframe) = KeyframeLibrary(mapOf("clip" to listOf(keyframe, end)))
        assertEquals(45f, sample(start).evaluate("clip", 500)!!.rotation, 0.0001f)
        val accelerated = sample(start.copy(outgoingEasing = MotionEasing.EASE_IN))
        assertTrue(accelerated.evaluate("clip", 500)!!.rotation < 45f)
        assertEquals(90f, accelerated.evaluate("clip", 1000)!!.rotation, 0.0001f)
    }

    @Test
    fun impactCanOvershootAndStillHitsTheEnds() {
        assertEquals(0f, MotionEasing.IMPACT.progress(0f), 0f)
        assertTrue(MotionEasing.IMPACT.progress(0.7f) > 1f)
        assertEquals(1f, MotionEasing.IMPACT.progress(1f), 0f)
    }
}
