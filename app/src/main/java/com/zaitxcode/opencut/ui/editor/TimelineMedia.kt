package com.zaitxcode.opencut.ui.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.zaitxcode.opencut.core.model.Material
import com.zaitxcode.opencut.core.model.MaterialKind
import com.zaitxcode.opencut.core.model.Segment
import java.io.File
import java.nio.ByteOrder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

private const val THUMBNAIL_EDGE = 144
private const val PEAK_BUCKETS = 256
private const val MEDIA_LOAD_TIMEOUT_MS = 4_000L
internal const val VISIBLE_MEDIA_LIMIT = 24

internal data class TimelineMediaKey(
    val path: String,
    val kind: MaterialKind,
    val sampleUs: Long = 0L,
    val durationUs: Long = 0L,
)

internal fun timelineMediaKey(material: Material?, segment: Segment): TimelineMediaKey? {
    if (material == null || material.path.isBlank()) return null
    return when (material.kind) {
        MaterialKind.VIDEO -> TimelineMediaKey(
            material.path,
            material.kind,
            sampleUs = (segment.source.start + segment.source.duration / 2).coerceAtLeast(0L),
        )

        MaterialKind.IMAGE -> TimelineMediaKey(material.path, material.kind)
        MaterialKind.AUDIO -> TimelineMediaKey(material.path, material.kind, durationUs = material.durationUs)
        else -> null
    }
}

internal sealed interface TimelineMediaSample {
    data class Thumbnail(val image: ImageBitmap) : TimelineMediaSample
    data class Waveform(val peaks: FloatArray, val durationUs: Long) : TimelineMediaSample
}

/** Small per-project cache. The caller reads and writes it on the UI thread. */
internal class TimelineMediaCache : LinkedHashMap<TimelineMediaKey, TimelineMediaSample?>(48, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<TimelineMediaKey, TimelineMediaSample?>?) =
        size > 48
}

internal suspend fun loadTimelineMedia(context: Context, key: TimelineMediaKey): TimelineMediaSample? =
    withContext(Dispatchers.IO) {
        withTimeoutOrNull(MEDIA_LOAD_TIMEOUT_MS) {
            val uri = Uri.parse(key.path).let { if (it.scheme == null) Uri.fromFile(File(key.path)) else it }
            try {
                when (key.kind) {
                    MaterialKind.AUDIO -> readWaveform(context, uri, key.durationUs)
                    MaterialKind.IMAGE -> readImage(context, uri)?.let { TimelineMediaSample.Thumbnail(it.asImageBitmap()) }
                    MaterialKind.VIDEO -> readVideo(context, uri, key.sampleUs)?.let { TimelineMediaSample.Thumbnail(it.asImageBitmap()) }
                    else -> null
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        }
    }

private fun readImage(context: Context, uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val edge = maxOf(bounds.outWidth, bounds.outHeight)
    if (edge <= 0) return null
    var sample = 1
    while (edge / sample > THUMBNAIL_EDGE * 2) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
}

@Suppress("DEPRECATION")
private fun readVideo(context: Context, uri: Uri, sampleUs: Long): Bitmap? {
    if (Build.VERSION.SDK_INT < 27) {
        return uri.path?.takeIf { uri.scheme == "file" }?.let {
            ThumbnailUtils.createVideoThumbnail(it, MediaStore.Video.Thumbnails.MICRO_KIND)
        }
    }
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        retriever.getScaledFrameAtTime(
            sampleUs,
            MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
            THUMBNAIL_EDGE,
            THUMBNAIL_EDGE,
        )
    } finally {
        retriever.release()
    }
}

/** Consumes decoded PCM as it arrives, keeping only the peak envelope. */
private suspend fun readWaveform(context: Context, uri: Uri, knownDurationUs: Long): TimelineMediaSample.Waveform? {
    val extractor = MediaExtractor()
    try {
        extractor.setDataSource(context, uri, emptyMap())
        val track = (0 until extractor.trackCount).firstOrNull {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        } ?: return null
        val format = extractor.getTrackFormat(track)
        val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
            format.getLong(MediaFormat.KEY_DURATION).takeIf { it > 0 } ?: knownDurationUs
        } else knownDurationUs
        if (durationUs <= 0) return null

        extractor.selectTrack(track)
        val codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME) ?: return null)
        try {
            codec.configure(format, null, null, 0)
            codec.start()
            val peaks = FloatArray(PEAK_BUCKETS)
            val output = MediaCodec.BufferInfo()
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var encoding = AudioFormat.ENCODING_PCM_16BIT
            var inputEnded = false
            while (true) {
                currentCoroutineContext().ensureActive()
                if (!inputEnded) {
                    val index = codec.dequeueInputBuffer(5_000)
                    if (index >= 0) {
                        val buffer = codec.getInputBuffer(index) ?: return null
                        val length = extractor.readSampleData(buffer, 0)
                        if (length < 0) {
                            codec.queueInputBuffer(index, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputEnded = true
                        } else {
                            codec.queueInputBuffer(index, 0, length, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val index = codec.dequeueOutputBuffer(output, 5_000)
                if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val decoded = codec.outputFormat
                    channels = decoded.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    sampleRate = decoded.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    encoding = if (decoded.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                        decoded.getInteger(MediaFormat.KEY_PCM_ENCODING)
                    } else AudioFormat.ENCODING_PCM_16BIT
                    continue
                }
                if (index < 0) continue
                if (output.size > 0 && output.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                    val buffer = codec.getOutputBuffer(index) ?: return null
                    val sampleBytes = when (encoding) {
                        AudioFormat.ENCODING_PCM_16BIT -> 2
                        AudioFormat.ENCODING_PCM_FLOAT -> 4
                        else -> return null
                    }
                    if (channels <= 0 || sampleRate <= 0) return null
                    buffer.order(ByteOrder.nativeOrder())
                    buffer.limit(output.offset + output.size)
                    buffer.position(output.offset)
                    val frames = buffer.remaining() / (channels * sampleBytes)
                    repeat(frames) { frame ->
                        var peak = 0f
                        repeat(channels) {
                            val amplitude = if (sampleBytes == 2) abs(buffer.short.toInt()) / 32768f
                                else abs(buffer.float).coerceAtMost(1f)
                            if (amplitude > peak) peak = amplitude
                        }
                        val timeUs = output.presentationTimeUs + frame * 1_000_000L / sampleRate
                        val bucket = waveformBucket(timeUs, durationUs, peaks.size)
                        peaks[bucket] = maxOf(peaks[bucket], peak)
                    }
                }
                codec.releaseOutputBuffer(index, false)
                if (output.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                    return TimelineMediaSample.Waveform(peaks, durationUs)
                }
            }
        } finally {
            codec.release()
        }
    } finally {
        extractor.release()
    }
}

internal fun waveformBucket(timeUs: Long, durationUs: Long, count: Int): Int =
    (timeUs.toDouble() / durationUs * count).toInt().coerceIn(0, count - 1)
