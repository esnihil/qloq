package io.github.esnihil.qloq.asr

import kotlinx.coroutines.flow.StateFlow

interface ASRController {
    val state: StateFlow<ASRState>
    fun start(onTranscriptChange: (String) -> Unit)
    fun stop()

    /** Abort recording, discard buffered audio, and reset to [ASRStatus.Idle] without invoking `onTranscriptChange`. */
    fun cancel() {
        stop()
    }

    /** Stop microphone capture while keeping the connection open for the final transcript. */
    fun pauseCapture() {}
    fun dispose()
}
