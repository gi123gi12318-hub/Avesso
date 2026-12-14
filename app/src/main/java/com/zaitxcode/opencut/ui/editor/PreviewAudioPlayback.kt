package com.zaitxcode.opencut.ui.editor

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** A cursor into the shared mix, not a decoder or a second mixer. Frames are interleaved PCM16. */
interface PreviewPcmCursor : AutoCloseable {
    val sampleRate: Int
    val channels: Int
    /** Read at most frameCount frames; 0 means EOF, never temporary starvation. */
    suspend fun read(destination: ShortArray, frameCount: Int): Int
    override fun close()
}

/** Adapter for a mixer that already returns the complete PCM. No gain, resampling or clipping here. */
class MixedPcmCursor(
    private val pcm: ShortArray,
    override val sampleRate: Int,
    override val channels: Int,
    startUs: Long,
) : PreviewPcmCursor {
    init {
        require(sampleRate in 8_000..192_000 && channels in 1..2)
        require(startUs >= 0 && pcm.size % channels == 0)
    }
    private var offset = (previewFrameAt(startUs, sampleRate)
        .coerceAtMost((pcm.size / channels).toLong()) * channels).toInt()
    private var closed = false

    override suspend fun read(destination: ShortArray, frameCount: Int): Int {
        check(!closed)
        require(frameCount in 0..(destination.size / channels))
        val count = minOf(frameCount, (pcm.size - offset) / channels)
        pcm.copyInto(destination, 0, offset, offset + count * channels)
        offset += count * channels
        return count
    }

    override fun close() { closed = true }
}

internal fun previewFrameAt(timeUs: Long, sampleRate: Int): Long {
    require(timeUs >= 0 && sampleRate in 8_000..192_000)
    // Avoid overflowing timeUs * sampleRate before division.
    return timeUs / 1_000_000 * sampleRate + timeUs % 1_000_000 * sampleRate / 1_000_000
}

internal interface PreviewPcmSink : AutoCloseable {
    /** Nonblocking write; return accepted shorts, 0 when full; throw on failure. */
    fun write(pcm: ShortArray, offset: Int, count: Int): Int
    fun start()
    /** Frames actually consumed by the sink, relative to this session. */
    fun playedFrames(): Long
    /** Stop, discard queued sound and release. Do not drain on cancellation. */
    override fun close()
}

/**
 * Owns at most one cursor/sink even across rapid cancel/restart. All resource calls run
 * on the worker dispatcher. The caller owns cancellation and the playhead state.
 */
internal class PreviewAudioPlayback(
    private val makeSink: (Int, Int) -> PreviewPcmSink,
    private val worker: CoroutineDispatcher = Dispatchers.IO,
) {
    private val session = Mutex()

    /** False only when the shared provider explicitly has no audio. */
    suspend fun play(
        startUs: Long,
        endUs: Long,
        open: suspend () -> PreviewPcmCursor?,
        onPosition: suspend (Long) -> Unit,
    ): Boolean = withContext(worker) {
        require(startUs in 0..endUs)
        session.withLock {
            currentCoroutineContext().ensureActive()
            val cursor = open() ?: return@withLock false
            try {
                currentCoroutineContext().ensureActive()
                val rate = cursor.sampleRate
                val channels = cursor.channels
                require(rate in 8_000..192_000 && channels in 1..2)
                val totalFrames = previewFrameAt(endUs, rate) - previewFrameAt(startUs, rate)
                // Android playback head is an unsigned 32-bit counter for each new sink.
                require(totalFrames in 0..0xffff_ffffL)
                if (totalFrames == 0L) {
                    onPosition(endUs)
                    return@withLock true
                }
                val sink = makeSink(rate, channels)
                try {
                    val buffer = ShortArray((rate / 50) * channels)
                    var written = 0L
                    var played = 0L
                    var started = false
                    var lastProgress = System.nanoTime()
                    suspend fun position() {
                        currentCoroutineContext().ensureActive()
                        val next = sink.playedFrames().coerceIn(played, written)
                        if (next != played) {
                            played = next
                            lastProgress = System.nanoTime()
                            val time = if (played == totalFrames) endUs
                                else startUs + played * 1_000_000L / rate
                            onPosition(time.coerceAtMost(endUs))
                        }
                        check(System.nanoTime() - lastProgress < 3_000_000_000L) {
                            "Preview audio output stalled"
                        }
                    }
                    while (written < totalFrames) {
                        currentCoroutineContext().ensureActive()
                        val requested = minOf(buffer.size / channels.toLong(), totalFrames - written).toInt()
                        val got = cursor.read(buffer, requested)
                        currentCoroutineContext().ensureActive()
                        check(got in 1..requested) { "Shared PCM ended before composition end or returned invalid frames" }
                        var offset = 0
                        val shorts = got * channels
                        while (offset < shorts) {
                            currentCoroutineContext().ensureActive()
                            val n = sink.write(buffer, offset, shorts - offset)
                            check(n in 0..(shorts - offset) && n % channels == 0) { "Invalid PCM sink write" }
                            offset += n
                            written += n / channels
                            if (!started && n > 0) {
                                sink.start()
                                started = true
                                lastProgress = System.nanoTime()
                            }
                            position()
                            if (n == 0) delay(5)
                        }
                    }
                    while (played < written) {
                        position()
                        if (played < written) delay(5)
                    }
                    true
                } finally {
                    sink.close()
                }
            } finally {
                cursor.close()
            }
        }
    }
}
