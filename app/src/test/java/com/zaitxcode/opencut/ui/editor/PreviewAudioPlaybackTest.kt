package com.zaitxcode.opencut.ui.editor

import kotlinx.coroutines.runBlocking
import org.junit.Test

class PreviewAudioPlaybackTest {
    @Test fun cursorTrim() = runBlocking { PreviewAudioRegression.cursorTrim() }
    @Test fun exactPcmAndDrain() = runBlocking { PreviewAudioRegression.exactPcmAndDrain() }
    @Test fun noAudioAndEmptyRange() = runBlocking { PreviewAudioRegression.noAudioAndEmptyRange() }
    @Test fun shortSourceCloses() = runBlocking { PreviewAudioRegression.shortSourceCloses() }
    @Test fun sinkCreationFailureCloses() = runBlocking { PreviewAudioRegression.sinkCreationFailureCloses() }
    @Test fun writeFailureCloses() = runBlocking { PreviewAudioRegression.writeFailureCloses() }
    @Test fun cancelOpenSerializes() = runBlocking { PreviewAudioRegression.cancelOpenSerializes() }
    @Test fun cancelDuringBackpressure() = runBlocking { PreviewAudioRegression.cancelDuringBackpressure() }
    @Test fun cancelDuringRead() = runBlocking { PreviewAudioRegression.cancelDuringRead() }
}
