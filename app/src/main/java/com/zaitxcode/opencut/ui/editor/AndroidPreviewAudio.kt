package com.zaitxcode.opencut.ui.editor

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import com.zaitxcode.opencut.core.model.Project

/**
 * AV-008B supplies this from the same PCM evaluator/mixer used before AAC.
 * The snapshot is immutable. Open at floor(startUs * sampleRate / 1e6) in composition
 * time; include leading/intermediate/trailing silence and the already evaluated
 * track/segment mute, source trims, speed (where supported), manual gain and effects.
 * Null means no audio, never a decode failure. Open/read must cooperate with
 * cancellation; open owns cleanup if it fails or is cancelled before returning.
 * Called on a worker, never from the UI thread. No monitor gain belongs in the mix.
 */
fun interface PreviewPcmProvider {
    suspend fun open(project: Project, startUs: Long): PreviewPcmCursor?
}

internal class AndroidPreviewPcmSink(rate: Int, channels: Int) : PreviewPcmSink {
    private val track: AudioTrack
    init {
        val mask = if (channels == 1) AudioFormat.CHANNEL_OUT_MONO else AudioFormat.CHANNEL_OUT_STEREO
        val minimum = AudioTrack.getMinBufferSize(rate, mask, AudioFormat.ENCODING_PCM_16BIT)
        check(minimum > 0) { "Unsupported preview audio format: $rate/$channels ($minimum)" }
        val candidate = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setChannelMask(mask)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(maxOf(minimum, (rate / 25) * channels * 2))
            .build()
        try {
            check(candidate.state == AudioTrack.STATE_INITIALIZED) { "Preview AudioTrack initialization failed" }
            // On API 31+ even a clip shorter than the hardware buffer can begin.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                candidate.setStartThresholdInFrames(1)
            }
        } catch (failure: Throwable) {
            candidate.release()
            throw failure
        }
        track = candidate
    }

    override fun write(pcm: ShortArray, offset: Int, count: Int): Int =
        track.write(pcm, offset, count, AudioTrack.WRITE_NON_BLOCKING).also {
            check(it >= 0) { "Preview AudioTrack write failed: $it" }
        }

    override fun start() = track.play()
    override fun playedFrames(): Long = track.playbackHeadPosition.toLong() and 0xffff_ffffL

    override fun close() {
        // Pause then flush, rather than letting queued old audio play after a seek.
        try {
            runCatching { track.pause() }
            runCatching { track.flush() }
        } finally {
            track.release()
        }
    }
}
