package com.zaitxcode.opencut.core.export

import avesso.audio.GainEnvelope

/** Optional, transient automation keyed by segment ID; no project schema changes. */
data class AudioGain(val envelope: GainEnvelope, val enabled: Boolean = true)

internal object PcmGain {
    fun stereo(input: ShortArray, channels: Int): ShortArray {
        require(channels in 1..2 && input.size % channels == 0)
        return if (channels == 2) input else ShortArray(input.size * 2) { input[it / 2] }
    }
    fun mix(mixed: ShortArray, pcm: ShortArray, rate: Int, startUs: Long,
            sourceUs: Long, sourceDurationUs: Long, durationUs: Long,
            volume: Float, automation: AudioGain?) {
        require(rate > 0 && mixed.size % 2 == 0 && pcm.size % 2 == 0)
        fun frames(us: Long) = (us.coerceAtLeast(0) / 1_000_000.0 * rate).toLong()
        val start = frames(startUs)
        val source = frames(sourceUs)
        val count = minOf(frames(durationUs), frames(sourceDurationUs), pcm.size / 2L - source, mixed.size / 2L - start)
        val manual = (volume * 0.8f).coerceIn(0f, 4f)
        for (i in 0L until count) {
            val gain = if (automation == null || !automation.enabled) manual else
                (manual * automation.envelope.gainAt(i.toDouble() / rate)).toFloat()
            for (c in 0..1) {
                val target = ((start + i) * 2 + c).toInt()
                val sample = (pcm[((source + i) * 2 + c).toInt()] * gain).toInt().coerceIn(-32768, 32767)
                mixed[target] = (mixed[target] + sample).coerceIn(-32768, 32767).toShort()
            }
        }
    }
}

/** Explicit export-only selection; null selection is the original bypass. */
data class DuckSelection(val voiceId: String, val musicId: String) {
    init { require(voiceId.isNotBlank() && musicId.isNotBlank() && voiceId != musicId) }
}

internal data class PcmWindow(val startUs: Long, val sourceUs: Long,
    val sourceDurationUs: Long, val durationUs: Long, val volume: Float)

/** Extract peaks on the same frame grid and with the same manual gain as PcmGain.mix. */
internal fun duckGain(voice: ShortArray?, v: PcmWindow?, m: PcmWindow,
    rate: Int, totalFrames: Int): AudioGain? {
    if (voice == null || v == null || v.volume <= 0f) return null
    fun frames(us: Long) = (us.coerceAtLeast(0) / 1_000_000.0 * rate).toLong()
    val ms = frames(m.startUs)
    val vs = frames(v.startUs)
    val src = frames(v.sourceUs)
    val count = minOf(frames(m.durationUs), frames(m.sourceDurationUs), totalFrames.toLong() - ms)
    if (count <= 0) return null
    val end = minOf(vs + frames(v.durationUs), vs + frames(v.sourceDurationUs), vs + voice.size / 2L - src, ms + count)
    val start = maxOf(ms, vs)
    if (end <= start) return null
    val peaks = FloatArray(kotlin.math.ceil(count.toDouble() / rate * 50 - 1e-8).toInt())
    val manual = (v.volume * 0.8f).coerceIn(0f, 4f)
    for (frame in start until end) {
        val index = ((src + frame - vs) * 2).toInt()
        val bucket = (((frame - ms + 1) * 50 - 1) / rate).toInt()
        for (c in 0..1) {
            val sample = (voice[index+c] * manual).toInt().coerceIn(-32768,32767)
            peaks[bucket] = maxOf(peaks[bucket], kotlin.math.abs(sample) / 32768f)
        }
    }
    val envelope = avesso.audio.GainAutomation.fromPeaks(peaks, count.toDouble()/rate,
        avesso.audio.DuckSettings(sensitivity = 65.0))
    return if (envelope.runs == 0) null else AudioGain(envelope)
}
