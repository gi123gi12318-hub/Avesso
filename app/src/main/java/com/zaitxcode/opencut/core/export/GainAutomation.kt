package avesso.audio

import kotlin.math.*

/** Offline ducking adapted from Kadro Motion core/ducking.ts (MIT; see LICENSE-KADRO.txt).
 * Input is the selected voice bus in composition time, after manual gain/mute, before master.
 * No decoding, project mutation, mixing or limiting here. */
data class DuckSettings(val amountDb: Double = -12.0, val sensitivity: Double = 50.0) {
    init { require(amountDb.isFinite() && sensitivity.isFinite()) }
    val low: Double get() = 10.0.pow(amountDb.coerceIn(-40.0, -3.0) / 20.0)
    val threshold: Double get() = 0.42 - sensitivity.coerceIn(0.0, 100.0) / 100 * 0.32
}
data class GainPoint(val seconds: Double, val gain: Double)
class GainEnvelope internal constructor(points: List<GainPoint>, val runs: Int) {
    private val keys = points.toTypedArray()
    fun points(): List<GainPoint> = keys.toList()
    /** Absolute local composition time, in seconds. Endpoint extrapolation, like Kadro. */
    fun gainAt(seconds: Double, enabled: Boolean = true): Double {
        require(seconds.isFinite())
        if (!enabled || keys.isEmpty()) return 1.0
        if (seconds <= keys.first().seconds) return keys.first().gain
        if (seconds >= keys.last().seconds) return keys.last().gain
        var lo = 0; var hi = keys.lastIndex
        while (hi - lo > 1) { val mid = (lo + hi) ushr 1; if (keys[mid].seconds <= seconds) lo = mid else hi = mid }
        val a = keys[lo]; val b = keys[hi]
        return a.gain + (b.gain - a.gain) * ((seconds - a.seconds) / (b.seconds - a.seconds))
    }
    /** Multiplicative layer: manual clip/track/fade automation remains owned by existing evaluator. */
    fun apply(manualGain: Double, seconds: Double, enabled: Boolean = true): Double {
        require(manualGain.isFinite() && manualGain >= 0)
        return manualGain * gainAt(seconds, enabled)
    }
}
object GainAutomation {
    const val STEP_SECONDS = 0.02
    const val ATTACK_SECONDS = 0.25
    const val RELEASE_SECONDS = 0.60
    private const val EPS = 1e-8

    /** One normalized absolute peak per 20 ms window, aligned to music clip local composition time.
     * Last window may be partial. Missing samples must be explicitly resolved by the caller. */
    fun fromPeaks(peaks: FloatArray, durationSeconds: Double, settings: DuckSettings = DuckSettings()): GainEnvelope {
        require(durationSeconds.isFinite() && durationSeconds >= 0)
        val count = ceil(durationSeconds / STEP_SECONDS - EPS).coerceAtLeast(0.0)
        require(count <= Int.MAX_VALUE && peaks.size == count.toInt())
        require(peaks.all { it.isFinite() && it >= 0f })
        val runs = mutableListOf<Pair<Double,Double>>()
        var i = 0
        while (i < peaks.size) {
            if (peaks[i] <= settings.threshold) { i++; continue }
            var j = i; var last = i
            while (j < peaks.size && (j - last) * STEP_SECONDS <= 0.45 + EPS) {
                if (peaks[j] > settings.threshold) last = j
                j++
            }
            val a = i * STEP_SECONDS
            val b = min(durationSeconds, (last + 1) * STEP_SECONDS)
            // Measure actual covered duration, including a possibly partial final window.
            if (b - a >= 0.2 - EPS) {
                val prev = runs.lastOrNull()
                if (prev != null && a - prev.second <= ATTACK_SECONDS + RELEASE_SECONDS + EPS)
                    runs[runs.lastIndex] = prev.first to b
                else runs.add(a to b)
            }
            i = j
        }
        val keys = mutableListOf<GainPoint>()
        fun push(t: Double, v: Double) {
            val previous = keys.lastOrNull()
            if (previous != null && abs(t - previous.seconds) < EPS)
                keys[keys.lastIndex] = GainPoint(previous.seconds, min(v, previous.gain))
            else keys.add(GainPoint(t, v))
        }
        for ((a,b) in runs) {
            push(a - ATTACK_SECONDS, 1.0); push(a, settings.low)
            push(b, settings.low); push(b + RELEASE_SECONDS, 1.0)
        }
        return GainEnvelope(keys, runs.size)
    }
}

/** Streaming peak extraction, not a speech classifier. Input is interleaved float PCM.
 * 20ms windows are based on absolute frame indices, avoiding drift for unusual sample rates. */
class VoicePeaks(private val sampleRate: Int, private val channels: Int) {
    init { require(sampleRate in 8000..192000 && channels in 1..8) }
    private val peaks = ArrayList<Float>()
    private var frames = 0L
    private var window = 0L
    private var peak = 0f
    private fun boundary(w: Long): Long = (w * sampleRate) / 50
    fun append(pcm: FloatArray) {
        require(pcm.size % channels == 0 && pcm.all { it.isFinite() })
        var k = 0
        while (k < pcm.size) {
            repeat(channels) { peak = max(peak, abs(pcm[k++])); }
            frames++
            if (frames == boundary(window + 1)) { peaks.add(peak); peak = 0f; window++ }
        }
    }
    fun durationSeconds(): Double = frames.toDouble() / sampleRate
    fun envelope(settings: DuckSettings = DuckSettings()): GainEnvelope {
        val partial = frames > boundary(window)
        val result = FloatArray(peaks.size + if (partial) 1 else 0)
        for (i in peaks.indices) result[i] = peaks[i]
        if (partial) result[result.lastIndex] = peak
        return GainAutomation.fromPeaks(result, durationSeconds(), settings)
    }
}

/** Meter on the actual existing mixer bus, before monitor volume. No peak clipping or limiter. */
data class ChannelLevel(val peak: Double, val rms: Double, val overFullScaleSamples: Long) {
    val peakDbfs: Double get() = if (peak == 0.0) Double.NEGATIVE_INFINITY else 20 * log10(peak)
    val rmsDbfs: Double get() = if (rms == 0.0) Double.NEGATIVE_INFINITY else 20 * log10(rms)
}
class LevelMeter(private val channels: Int) {
    init { require(channels in 1..8) }
    private val peaks = DoubleArray(channels)
    private val sumSquares = DoubleArray(channels)
    private val overs = LongArray(channels)
    var frames: Long = 0; private set
    fun append(pcm: FloatArray) {
        require(pcm.size % channels == 0 && pcm.all { it.isFinite() })
        for (i in pcm.indices) {
            val c = i % channels; val v = pcm[i].toDouble(); val a = abs(v)
            peaks[c] = max(peaks[c], a); sumSquares[c] += v * v
            if (a > 1.0) overs[c]++
        }
        frames += pcm.size / channels
    }
    fun levels(): List<ChannelLevel> = List(channels) { c ->
        ChannelLevel(peaks[c], if (frames == 0L) 0.0 else sqrt(sumSquares[c] / frames), overs[c])
    }
    fun reset() { peaks.fill(0.0); sumSquares.fill(0.0); overs.fill(0); frames = 0 }
}
