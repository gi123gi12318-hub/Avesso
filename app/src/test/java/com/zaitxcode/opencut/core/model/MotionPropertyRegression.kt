package com.zaitxcode.opencut.core.model

import com.zaitxcode.opencut.core.editor.EditorStore
import com.zaitxcode.opencut.core.editor.newProject
import kotlin.math.abs

/** Pure Kotlin assertions shared by JUnit and the SDK-free local probe. */
internal object MotionPropertyRegression {
    private val a = Keyframe("a", KeyframeKind.VIDEO,
        position = Transform(-0.2f, 0.3f), scale = Scale(1f, 2f), rotation = 10f, alpha = 0.2f,
        volume = 0.2f, textAlpha = 0.4f, adjustment = Adjustment(brightness = 0.1f))
    private val b = Keyframe("b", KeyframeKind.VIDEO, timeOffsetUs = 1000,
        position = Transform(0.4f, -0.5f), scale = Scale(3f, 4f), rotation = 90f, alpha = 0.8f,
        volume = 0.8f, textAlpha = 0.9f, adjustment = Adjustment(brightness = 0.7f))

    private fun sample(start: Keyframe, time: Long, end: Keyframe = b): Keyframe =
        checkNotNull(KeyframeLibrary(mapOf("clip" to listOf(end, start))).evaluate("clip", time))

    private fun value(frame: Keyframe, property: MotionProperty): Float = when (property) {
        MotionProperty.POSITION_X -> frame.position.x
        MotionProperty.POSITION_Y -> frame.position.y
        MotionProperty.SCALE_X -> frame.scale.x
        MotionProperty.SCALE_Y -> frame.scale.y
        MotionProperty.ROTATION -> frame.rotation
        MotionProperty.OPACITY -> frame.alpha
    }

    private fun near(actual: Float, expected: Float) {
        check(abs(actual - expected) <= 0.00001f) { "expected $expected, got $actual" }
    }

    fun legacyPresets() {
        for (preset in MotionEasing.entries) {
            val start = a.copy(outgoingEasing = preset)
            for (time in listOf(0L, 100L, 500L, 700L, 1000L)) {
                val evaluated = sample(start, time)
                val t = preset.progress(time / 1000f)
                for (property in MotionProperty.entries) {
                    val from = value(a, property)
                    val target = value(b, property)
                    val expected = from + (target - from) * t
                    near(value(evaluated, property), if (property == MotionProperty.OPACITY) expected.coerceIn(0f, 1f) else expected)
                }
                near(evaluated.volume, a.volume + (b.volume - a.volume) * t)
                near(evaluated.adjustment.brightness, 0.1f + (0.7f - 0.1f) * t)
            }
        }
        check(a.outgoingEasing == MotionEasing.LINEAR && a.propertyEasings.isEmpty())
    }

    fun everyPropertyIsIndependent() {
        val legacy = a.copy(outgoingEasing = MotionEasing.EASE_IN)
        val reference = sample(legacy, 500L)
        for (selected in MotionProperty.entries) {
            val result = sample(legacy.copy(propertyEasings = mapOf(selected to MotionEasing.LINEAR)), 500L)
            for (property in MotionProperty.entries) {
                if (property == selected) {
                    near(value(result, property), (value(a, property) + value(b, property)) / 2f)
                    check(abs(value(result, property) - value(reference, property)) > 0.001f)
                } else check(value(result, property) == value(reference, property))
            }
            check(result.volume == reference.volume && result.adjustment == reference.adjustment && result.textAlpha == reference.textAlpha)
        }
    }

    fun simultaneousOverridesAndBounds() {
        val start = a.copy(propertyEasings = mapOf(
            MotionProperty.POSITION_X to MotionEasing.EASE_IN,
            MotionProperty.POSITION_Y to MotionEasing.EASE_OUT,
            MotionProperty.SCALE_X to MotionEasing.EASE_IN_OUT,
            MotionProperty.SCALE_Y to MotionEasing.LINEAR,
            MotionProperty.ROTATION to MotionEasing.IMPACT,
            MotionProperty.OPACITY to MotionEasing.IMPACT,
        ), alpha = 0f)
        val end = b.copy(alpha = 1f, propertyEasings = mapOf(MotionProperty.ROTATION to MotionEasing.EASE_IN))
        val r = sample(start, 700L, end)
        for (property in MotionProperty.entries) {
            val from = value(start, property)
            val expected = from + (value(end, property) - from) * start.easingFor(property).progress(0.7f)
            near(value(r, property), if (property == MotionProperty.OPACITY) expected.coerceIn(0f, 1f) else expected)
        }
        check(r.rotation > end.rotation && r.alpha == 1f)
        check(sample(start, -1L, end) == start && sample(start, 0L, end) == start)
        check(sample(start, 1000L, end) == end && sample(start, 1001L, end) == end)
        val third = end.copy(id = "c", timeOffsetUs = 2000, rotation = 180f)
        val library = KeyframeLibrary(mapOf("clip" to listOf(third, start, end)))
        near(checkNotNull(library.evaluate("clip", 1500)).rotation, 90f + 90f * MotionEasing.EASE_IN.progress(0.5f))
        check(library.evaluate("missing", 500L) == null)
    }

    fun storeEditsAndHistory() {
        val store = EditorStore(newProject("test"))
        val id = store.addMedia(Material("m", MaterialKind.VIDEO, durationUs = 3000L))
        val clip = checkNotNull(store.project.segment(id)).second.clip
        val draft = mutableMapOf(MotionProperty.POSITION_X to MotionEasing.EASE_OUT)
        store.seek(0L)
        store.saveTransformKeyframe(id, clip, MotionEasing.EASE_IN, draft)
        val first = store.project.keyframes.forLayer(id).single()
        draft[MotionProperty.ROTATION] = MotionEasing.IMPACT
        check(first.propertyEasings.size == 1)
        store.saveTransformKeyframe(id, clip.copy(rotation = 20f), MotionEasing.EASE_IN, draft)
        val edited = store.project.keyframes.forLayer(id).single()
        check(edited.id == first.id && edited.propertyEasings == draft)
        store.undo()
        check(store.project.keyframes.forLayer(id).single() == first)
        store.redo()
        check(store.project.keyframes.forLayer(id).single() == edited)
        store.saveTransformKeyframe(id, clip, MotionEasing.EASE_IN)
        check(store.project.keyframes.forLayer(id).single().propertyEasings == draft)
        store.addKeyframe(id, KeyframeKind.VIDEO)
        val replaced = store.project.keyframes.forLayer(id).single()
        check(replaced.propertyEasings == draft && replaced.outgoingEasing == MotionEasing.EASE_IN)
        store.saveTransformKeyframe(id, clip, MotionEasing.EASE_IN, emptyMap())
        check(store.project.keyframes.forLayer(id).single().propertyEasings.isEmpty())
        store.undo()
        check(store.project.keyframes.forLayer(id).single() == replaced)
    }

    fun insertedFrameInheritsAndDoesNotModifyNeighbours() {
        val store = EditorStore(newProject("test"))
        val id = store.addMedia(Material("m", MaterialKind.VIDEO, durationUs = 3000L))
        val clip = checkNotNull(store.project.segment(id)).second.clip
        val map = mapOf(MotionProperty.ROTATION to MotionEasing.EASE_OUT)
        store.seek(0L)
        store.saveTransformKeyframe(id, clip, MotionEasing.LINEAR, map)
        store.seek(2000L)
        store.saveTransformKeyframe(id, clip.copy(rotation = 100f), MotionEasing.LINEAR, emptyMap())
        val before = store.project.keyframes.forLayer(id)
        store.seek(1000L)
        val pose = checkNotNull(store.project.keyframes.evaluate(id, 1000L))
        store.saveTransformKeyframe(id, clip.copy(rotation = pose.rotation), pose.outgoingEasing)
        val after = store.project.keyframes.forLayer(id)
        check(after.size == 3 && after.first() == before.first() && after.last() == before.last())
        check(after[1].propertyEasings == map && after[1].rotation == pose.rotation)
    }
}
