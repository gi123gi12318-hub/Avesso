package com.zaitxcode.opencut.core.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionPropertyEasingTest {
    @Test fun legacyPresets() = MotionPropertyRegression.legacyPresets()
    @Test fun everyPropertyIsIndependent() = MotionPropertyRegression.everyPropertyIsIndependent()
    @Test fun simultaneousOverridesAndBounds() = MotionPropertyRegression.simultaneousOverridesAndBounds()
    @Test fun storeEditsAndHistory() = MotionPropertyRegression.storeEditsAndHistory()
    @Test fun insertedFrameInheritsAndDoesNotModifyNeighbours() = MotionPropertyRegression.insertedFrameInheritsAndDoesNotModifyNeighbours()

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun oldProjectJsonPreservesLegacyPresetAndMissingPresetStaysLinear() {
        val oldJson = """{
            "id":"p","name":"old","createdAt":1,"updatedAt":2,
            "keyframes":{"layers":{"s":[
                {"id":"a","kind":"VIDEO","outgoingEasing":"EASE_IN"},
                {"id":"b","kind":"VIDEO","timeOffsetUs":1000,"rotation":90},
                {"id":"c","kind":"VIDEO","timeOffsetUs":2000,"rotation":180}
            ]}}
        }"""
        val project = json.decodeFromString(Project.serializer(), oldJson)
        val frames = project.keyframes.forLayer("s")
        assertTrue(frames.all { it.propertyEasings.isEmpty() })
        assertEquals(90f * MotionEasing.EASE_IN.progress(0.5f), project.keyframes.evaluate("s", 500)!!.rotation, 0.0001f)
        assertEquals(135f, project.keyframes.evaluate("s", 1500)!!.rotation, 0.0001f)
        assertEquals(project, json.decodeFromString(Project.serializer(), json.encodeToString(Project.serializer(), project)))
    }

    @Test
    fun propertyPresetsSurviveProjectRoundTrip() {
        val first = Keyframe("a", KeyframeKind.VIDEO, outgoingEasing = MotionEasing.EASE_IN,
            propertyEasings = MotionProperty.entries.associateWith { MotionEasing.entries[it.ordinal % MotionEasing.entries.size] })
        val last = Keyframe("b", KeyframeKind.VIDEO, timeOffsetUs = 1000, rotation = 90f, position = Transform(1f, 1f))
        val project = Project("p", "new", createdAt = 1, updatedAt = 2,
            keyframes = KeyframeLibrary(mapOf("s" to listOf(first, last))))
        val encoded = json.encodeToString(Project.serializer(), project)
        val decoded = json.decodeFromString(Project.serializer(), encoded)
        assertEquals(project, decoded)
        assertEquals(project.keyframes.evaluate("s", 500), decoded.keyframes.evaluate("s", 500))
    }
}
