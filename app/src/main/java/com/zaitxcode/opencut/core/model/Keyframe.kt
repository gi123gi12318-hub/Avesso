package com.zaitxcode.opencut.core.model

import kotlinx.serialization.Serializable

/** Discriminator for the animated property families. */
@Serializable
enum class KeyframeKind {
    VIDEO,
    TEXT,
    AUDIO,
    STICKER,
    ADJUST,
    FILTER,
}

/** Preset for the interval that starts at a keyframe. */
@Serializable
enum class MotionEasing(private val x1: Float, private val y1: Float, private val x2: Float, private val y2: Float) {
    LINEAR(0f, 0f, 1f, 1f),
    EASE_IN(0.42f, 0f, 1f, 1f),
    EASE_OUT(0f, 0f, 0.58f, 1f),
    EASE_IN_OUT(0.42f, 0f, 0.58f, 1f),
    IMPACT(0.25f, 0.6f, 0.4f, 1.65f);

    fun progress(time: Float): Float {
        if (time <= 0f || time >= 1f || this == LINEAR) return time.coerceIn(0f, 1f)
        var low = 0f
        var high = 1f
        repeat(18) {
            val mid = (low + high) / 2f
            if (cubic(mid, x1, x2) < time) low = mid else high = mid
        }
        return cubic((low + high) / 2f, y1, y2)
    }

    private fun cubic(t: Float, a: Float, b: Float): Float {
        val s = 1f - t
        return 3f * s * s * t * a + 3f * s * t * t * b + t * t * t
    }
}

/** The six transform controls with independently selectable outgoing presets. */
@Serializable
enum class MotionProperty {
    POSITION_X, POSITION_Y, SCALE_X, SCALE_Y, ROTATION, OPACITY,
}

/**
 * A pose at a keyframe.
 *
 * Keyframes are stored per layer (identified by the segment they belong to) and are
 * interpolated using the outgoing preset between the surrounding keyframes. [timeOffsetUs] is relative
 * to the start of the owning segment, not to the project timeline.
 */
@Serializable
data class Keyframe(
    val id: String,
    val kind: KeyframeKind,
    val timeOffsetUs: Long = 0L,
    val position: Transform = Transform.ORIGIN,
    val scale: Scale = Scale.UNITY,
    val rotation: Float = 0f,
    val alpha: Float = 1f,
    val volume: Float = 1f,
    val textAlpha: Float = 1f,
    val backgroundAlpha: Float = 0f,
    val borderWidth: Float = 0f,
    val textColor: Int = 0xFFFFFFFF.toInt(),
    val backgroundColor: Int = 0x00000000,
    val borderColor: Int = 0x00000000,
    val filterValue: Float = 0f,
    val adjustment: Adjustment = Adjustment(),
    /** Curve speed keyframe graph, used by the curve speed ramp. */
    val curveSpeed: List<CurvePoint> = emptyList(),
    val outgoingEasing: MotionEasing = MotionEasing.LINEAR,
    /** Missing entries inherit outgoingEasing, including old 0.2.1 projects. */
    val propertyEasings: Map<MotionProperty, MotionEasing> = emptyMap(),
) {
    fun easingFor(property: MotionProperty): MotionEasing = propertyEasings[property] ?: outgoingEasing

    /** Interpolates the pose; non-transform fields keep the shared blend factor. */
    fun lerp(
        other: Keyframe,
        t: Float,
        motionProgress: (MotionProperty) -> Float = { t },
    ): Keyframe = copy(
        position = Transform(
            x = position.x + (other.position.x - position.x) * motionProgress(MotionProperty.POSITION_X),
            y = position.y + (other.position.y - position.y) * motionProgress(MotionProperty.POSITION_Y),
        ),
        scale = Scale(
            x = scale.x + (other.scale.x - scale.x) * motionProgress(MotionProperty.SCALE_X),
            y = scale.y + (other.scale.y - scale.y) * motionProgress(MotionProperty.SCALE_Y),
        ),
        rotation = rotation + (other.rotation - rotation) * motionProgress(MotionProperty.ROTATION),
        alpha = (alpha + (other.alpha - alpha) * motionProgress(MotionProperty.OPACITY)).coerceIn(0f, 1f),
        volume = volume + (other.volume - volume) * t,
        textAlpha = textAlpha + (other.textAlpha - textAlpha) * t,
        backgroundAlpha = backgroundAlpha + (other.backgroundAlpha - backgroundAlpha) * t,
        borderWidth = borderWidth + (other.borderWidth - borderWidth) * t,
        filterValue = filterValue + (other.filterValue - filterValue) * t,
        adjustment = adjustment.interpolate(other.adjustment, t),
    )
}

/**
 * Linear interpolation of two colour grading states.
 *
 * The interpolation of a numeric field is always continuous, while the "hsl
 * enabled" flag switches at the midpoint of the range.
 */
fun Adjustment.interpolate(other: Adjustment, t: Float): Adjustment {
    val mix = { a: Float, b: Float -> a + (b - a) * t }
    val hslOn = if (t < 0.5f) hslEnabled else other.hslEnabled
    return Adjustment(
        brightness = mix(brightness, other.brightness),
        contrast = mix(contrast, other.contrast),
        saturation = mix(saturation, other.saturation),
        sharpen = mix(sharpen, other.sharpen),
        highlight = mix(highlight, other.highlight),
        shadow = mix(shadow, other.shadow),
        temperature = mix(temperature, other.temperature),
        tone = mix(tone, other.tone),
        fade = mix(fade, other.fade),
        lightSensation = mix(lightSensation, other.lightSensation),
        vignette = mix(vignette, other.vignette),
        grain = mix(grain, other.grain),
        hslEnabled = hslOn,
        hue = mix(hue, other.hue),
        hslSaturation = mix(hslSaturation, other.hslSaturation),
        hslLightness = mix(hslLightness, other.hslLightness),
    )
}

/**
 * All keyframes of a project, grouped by layer id.
 *
 * Grouping by layer keeps lookups on the render path a single map lookup instead of
 * a scan over every keyframe in the document.
 */
@Serializable
data class KeyframeLibrary(
    val layers: Map<String, List<Keyframe>> = emptyMap(),
) {
    fun forLayer(layerId: String): List<Keyframe> = layers[layerId].orEmpty()

    /**
     * Evaluates the animated state of a layer at [timeUs] (relative to the layer).
     *
     * Returns `null` when the layer has no keyframes, which lets callers fall back
     * to the static values stored on the segment.
     */
    fun evaluate(layerId: String, timeUs: Long): Keyframe? {
        val frames = forLayer(layerId).sortedBy { it.timeOffsetUs }
        if (frames.isEmpty()) return null
        val first = frames.first()
        if (timeUs <= first.timeOffsetUs) return first
        val last = frames.last()
        if (timeUs >= last.timeOffsetUs) return last
        var index = 0
        while (index < frames.size - 1 && frames[index + 1].timeOffsetUs <= timeUs) index++
        val a = frames[index]
        val b = frames[index + 1]
        val span = (b.timeOffsetUs - a.timeOffsetUs).toFloat()
        if (span <= 0f) return b
        val time = (timeUs - a.timeOffsetUs).toFloat() / span
        val shared = a.outgoingEasing.progress(time)
        if (a.propertyEasings.isEmpty()) return a.lerp(b, shared)
        return a.lerp(b, shared) { property ->
            val easing = a.easingFor(property)
            if (easing == a.outgoingEasing) shared else easing.progress(time)
        }
    }
}
