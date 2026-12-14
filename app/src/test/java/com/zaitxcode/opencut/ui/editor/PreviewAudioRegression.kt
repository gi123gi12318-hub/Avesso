package com.zaitxcode.opencut.ui.editor

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/** Exercises the production cursor and playback pump. The sink is an explicit hardware test double. */
internal object PreviewAudioRegression {
    private class Cursor(
        private val source: PreviewPcmCursor,
        private val onClose: () -> Unit = {},
    ) : PreviewPcmCursor by source {
        var closed = false
        override fun close() { check(!closed); closed = true; source.close(); onClose() }
    }

    private class Sink(private val channels: Int, private val maxWriteFrames: Int = 7) : PreviewPcmSink {
        val accepted = ArrayList<Short>()
        var closed = false
        var starts = 0
        var head = 0L
        var polls = 0
        var writes = 0
        override fun write(pcm: ShortArray, offset: Int, count: Int): Int {
            check(!closed)
            writes++
            if (writes % 4 == 0) return 0 // nonblocking buffer full
            val n = minOf(count, maxWriteFrames * channels)
            repeat(n) { accepted.add(pcm[offset + it]) }
            return n
        }
        override fun start() { starts++ }
        override fun playedFrames(): Long {
            polls++
            if (starts > 0) head = minOf(head + 3, (accepted.size / channels).toLong())
            return head
        }
        override fun close() { check(!closed); closed = true }
    }

    suspend fun cursorTrim() {
        val pcm = shortArrayOf(0, 0, 400, -400, 0, 0, -17, 23)
        val cursor = MixedPcmCursor(pcm, 8_000, 2, 125)
        val dst = ShortArray(4)
        check(cursor.read(dst, 2) == 2 && dst.contentEquals(shortArrayOf(400, -400, 0, 0)))
        check(cursor.read(dst, 2) == 1 && dst[0] == (-17).toShort() && dst[1] == 23.toShort())
        check(cursor.read(dst, 2) == 0)
        cursor.close()
        check(runCatching { cursor.read(dst, 1) }.isFailure)
        check(previewFrameAt(1_000_001, 44_100) == 44_100L)
    }

    suspend fun exactPcmAndDrain() {
        val pcm = ShortArray(200) { if (it in 36..61) 0 else (it * 11 - 900).toShort() }
        val cursor = Cursor(MixedPcmCursor(pcm, 8_000, 2, 2_500))
        val sink = Sink(2)
        val positions = mutableListOf<Long>()
        val player = PreviewAudioPlayback({ r, c -> check(r == 8_000 && c == 2); sink }, Dispatchers.Default)
        check(player.play(2_500, 12_500, { cursor }) { positions.add(it) })
        check(sink.accepted.toShortArray().contentEquals(pcm.copyOfRange(40, 200)))
        check(sink.starts == 1 && sink.closed && cursor.closed)
        check(sink.head == 80L && sink.writes > 12)
        check(positions.zipWithNext().all { (a, b) -> a < b } && positions.last() == 12_500L)
    }

    suspend fun noAudioAndEmptyRange() {
        val player = PreviewAudioPlayback({ _, _ -> error("sink must not be opened") })
        check(!player.play(0, 1_000, { null }) { error("no audio clock") })
        val cursor = Cursor(MixedPcmCursor(shortArrayOf(), 8_000, 1, 0))
        var end = -1L
        check(player.play(1, 2, { cursor }) { end = it })
        check(end == 2L && cursor.closed)
    }

    suspend fun shortSourceCloses() {
        val cursor = Cursor(MixedPcmCursor(shortArrayOf(100, 0), 8_000, 1, 0))
        val sink = Sink(1)
        val player = PreviewAudioPlayback({ _, _ -> sink })
        val failure = runCatching { player.play(0, 1_000, { cursor }) {} }.exceptionOrNull()
        check(failure is IllegalStateException && failure.message!!.contains("ended before"))
        check(cursor.closed && sink.closed)
    }

    suspend fun sinkCreationFailureCloses() {
        val cursor = Cursor(MixedPcmCursor(ShortArray(8), 8_000, 1, 0))
        val player = PreviewAudioPlayback({ _, _ -> error("device unavailable") })
        check(runCatching { player.play(0, 1_000, { cursor }) {} }.isFailure)
        check(cursor.closed)
    }

    suspend fun writeFailureCloses() {
        val cursor = Cursor(MixedPcmCursor(ShortArray(8), 8_000, 1, 0))
        var released = false
        val sink = object : PreviewPcmSink {
            override fun write(pcm: ShortArray, offset: Int, count: Int): Int = error("write failed")
            override fun start() = error("must not start")
            override fun playedFrames() = 0L
            override fun close() { released = true }
        }
        check(runCatching { PreviewAudioPlayback({ _, _ -> sink }).play(0, 1_000, { cursor }) {} }.isFailure)
        check(cursor.closed && released)
    }

    suspend fun cancelOpenSerializes() = kotlinx.coroutines.coroutineScope {
        val entered = CompletableDeferred<Unit>()
        val cleaned = CompletableDeferred<Unit>()
        val allowCleanup = CompletableDeferred<Unit>()
        val nextOpened = CompletableDeferred<Unit>()
        val player = PreviewAudioPlayback({ _, _ -> error("no sink") }, Dispatchers.Default)
        val old = launch {
            player.play(0, 10_000, {
                entered.complete(Unit)
                try { awaitCancellation() } finally {
                    withContext(NonCancellable) {
                        allowCleanup.await()
                        cleaned.complete(Unit)
                    }
                }
            }) { error("stale clock") }
        }
        withTimeout(2_000) { entered.await() }
        old.cancel()
        try {
            // Several rapid seek/play requests are cancelled while the old decoder closes.
            repeat(4) { i ->
                val intermediate = launch {
                    player.play(1_000L + i, 10_000, { error("superseded generation opened") }) {}
                }
                delay(5)
                intermediate.cancelAndJoin()
            }
            val next = launch {
                check(!player.play(5_000, 10_000, {
                    check(cleaned.isCompleted)
                    nextOpened.complete(Unit)
                    null
                }) {})
            }
            delay(30)
            check(!nextOpened.isCompleted)
            allowCleanup.complete(Unit)
            withTimeout(2_000) { old.join(); next.join() }
            check(nextOpened.isCompleted)
        } finally {
            allowCleanup.complete(Unit)
        }
    }

    suspend fun cancelDuringBackpressure() = kotlinx.coroutines.coroutineScope {
        val blocked = CompletableDeferred<Unit>()
        val oldClosed = CompletableDeferred<Unit>()
        val cursor = Cursor(MixedPcmCursor(ShortArray(8_000), 8_000, 1, 0))
        val sink = object : PreviewPcmSink {
            private var first = true
            override fun write(pcm: ShortArray, offset: Int, count: Int): Int {
                if (first) { first = false; return 1 }
                blocked.complete(Unit)
                return 0
            }
            override fun start() = Unit
            override fun playedFrames() = 0L
            override fun close() { oldClosed.complete(Unit) }
        }
        val player = PreviewAudioPlayback({ _, _ -> sink }, Dispatchers.Default)
        val old = launch { player.play(0, 1_000_000, { cursor }) { error("no frames heard") } }
        withTimeout(2_000) { blocked.await() }
        old.cancel()
        val next = launch {
            check(!player.play(500_000, 1_000_000, {
                check(oldClosed.isCompleted && cursor.closed)
                null
            }) {})
        }
        withTimeout(2_000) { old.join(); next.join() }
    }

    suspend fun cancelDuringRead() = kotlinx.coroutines.coroutineScope {
        val reading = CompletableDeferred<Unit>()
        val sink = Sink(1)
        var released = false
        val cursor = object : PreviewPcmCursor {
            override val sampleRate = 8_000
            override val channels = 1
            override suspend fun read(destination: ShortArray, frameCount: Int): Int {
                reading.complete(Unit)
                awaitCancellation()
            }
            override fun close() { released = true }
        }
        val player = PreviewAudioPlayback({ _, _ -> sink })
        val job = launch { player.play(0, 1_000, { cursor }) { error("no playback") } }
        withTimeout(2_000) { reading.await() }
        withTimeout(2_000) { job.cancelAndJoin() }
        check(released && sink.closed && sink.accepted.isEmpty())
    }
}

fun main() = runBlocking {
    val groups: List<Pair<String, suspend () -> Unit>> = listOf(
        "source cursor: seek, exact frames, EOF" to { PreviewAudioRegression.cursorTrim() },
        "exact PCM, silence, partial writes, clock and drain" to { PreviewAudioRegression.exactPcmAndDrain() },
        "no audio and sub-frame range" to { PreviewAudioRegression.noAudioAndEmptyRange() },
        "early EOF closes cursor and sink" to { PreviewAudioRegression.shortSourceCloses() },
        "sink initialization failure closes cursor" to { PreviewAudioRegression.sinkCreationFailureCloses() },
        "write failure closes both resources" to { PreviewAudioRegression.writeFailureCloses() },
        "cancelled open: new generation waits for cleanup" to { PreviewAudioRegression.cancelOpenSerializes() },
        "cancelled backpressure: queued output closed before new generation" to { PreviewAudioRegression.cancelDuringBackpressure() },
        "cancelled read: no output, both resources closed" to { PreviewAudioRegression.cancelDuringRead() },
    )
    groups.forEach { (name, test) -> withTimeout(5_000) { test() }; println("PASS $name") }
    println("RESULT ${groups.size}/${groups.size} groups passed")
}
