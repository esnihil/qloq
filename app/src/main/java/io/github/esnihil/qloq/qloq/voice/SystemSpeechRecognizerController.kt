package io.github.esnihil.qloq.qloq.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.asr.ASRController
import io.github.esnihil.qloq.asr.ASRState
import io.github.esnihil.qloq.asr.ASRStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

private const val MAX_AMPLITUDE_SAMPLES = 24
private const val RMS_MIN_DB = -2f
private const val RMS_MAX_DB = 10f

/**
 * Zero-setup default voice dictation controller backed by Android's built-in [SpeechRecognizer].
 *
 * Streams live normalized RMS amplitude samples into [ASRState.amplitudes] for the monochrome
 * waveform and delivers partial/final transcripts via the callback passed to [start].
 */
class SystemSpeechRecognizerController(
    private val context: Context,
) : ASRController {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val recognitionAvailable: Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    private val _state = MutableStateFlow(
        ASRState(isAvailable = recognitionAvailable),
    )
    override val state: StateFlow<ASRState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var transcriptCallback: ((String) -> Unit)? = null
    private var disposed = false

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            if (disposed) return
            _state.update {
                it.copy(
                    status = ASRStatus.Listening,
                    transcript = "",
                    errorMessage = null,
                    amplitudes = emptyList(),
                )
            }
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) {
            if (disposed) return
            val normalized = ((rmsdB - RMS_MIN_DB) / (RMS_MAX_DB - RMS_MIN_DB)).coerceIn(0f, 1f)
            _state.update { current ->
                if (!current.isRecording) {
                    current
                } else {
                    val updated = (current.amplitudes + normalized).takeLast(MAX_AMPLITUDE_SAMPLES)
                    current.copy(amplitudes = updated)
                }
            }
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            if (disposed) return
            _state.update { current ->
                if (current.status == ASRStatus.Listening) {
                    current.copy(status = ASRStatus.Stopping)
                } else {
                    current
                }
            }
        }

        override fun onError(error: Int) {
            if (disposed) return
            when (error) {
                SpeechRecognizer.ERROR_CLIENT,
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                -> {
                    _state.update {
                        it.copy(
                            status = ASRStatus.Idle,
                            errorMessage = null,
                            amplitudes = emptyList(),
                        )
                    }
                    transcriptCallback = null
                }

                else -> {
                    val message = context.getString(errorMessageRes(error))
                    _state.update {
                        it.copy(
                            status = ASRStatus.Error,
                            errorMessage = message,
                            amplitudes = emptyList(),
                        )
                    }
                    transcriptCallback = null
                }
            }
        }

        override fun onResults(results: Bundle?) {
            if (disposed) return
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            if (text.isNotBlank()) {
                transcriptCallback?.invoke(text)
            }
            _state.update {
                it.copy(
                    status = ASRStatus.Idle,
                    transcript = text,
                    errorMessage = null,
                    amplitudes = emptyList(),
                )
            }
            transcriptCallback = null
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (disposed) return
            val text = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            if (text.isNotBlank()) {
                _state.update { it.copy(transcript = text) }
                transcriptCallback?.invoke(text)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    override fun start(onTranscriptChange: (String) -> Unit) {
        runOnMain {
            if (disposed) return@runOnMain
            if (!recognitionAvailable) {
                _state.update {
                    it.copy(
                        status = ASRStatus.Error,
                        isAvailable = false,
                        errorMessage = context.getString(R.string.voice_dictation_unavailable),
                    )
                }
                return@runOnMain
            }

            transcriptCallback = onTranscriptChange
            _state.update {
                it.copy(
                    status = ASRStatus.Connecting,
                    transcript = "",
                    errorMessage = null,
                    amplitudes = emptyList(),
                )
            }

            val recognizer = ensureRecognizer()
            if (recognizer == null) {
                _state.update {
                    it.copy(
                        status = ASRStatus.Error,
                        isAvailable = false,
                        errorMessage = context.getString(R.string.voice_dictation_unavailable),
                    )
                }
                transcriptCallback = null
                return@runOnMain
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
            }

            try {
                recognizer.startListening(intent)
            } catch (_: Throwable) {
                _state.update {
                    it.copy(
                        status = ASRStatus.Error,
                        errorMessage = context.getString(R.string.voice_dictation_unavailable),
                        amplitudes = emptyList(),
                    )
                }
                transcriptCallback = null
            }
        }
    }

    override fun stop() {
        runOnMain {
            if (disposed) return@runOnMain
            val recognizer = speechRecognizer
            if (recognizer == null) {
                _state.update {
                    it.copy(status = ASRStatus.Idle, amplitudes = emptyList())
                }
                transcriptCallback = null
                return@runOnMain
            }
            _state.update { current ->
                if (current.isRecording) current.copy(status = ASRStatus.Stopping) else current
            }
            try {
                recognizer.stopListening()
            } catch (_: Throwable) {
                _state.update {
                    it.copy(status = ASRStatus.Idle, amplitudes = emptyList())
                }
                transcriptCallback = null
            }
        }
    }

    override fun cancel() {
        runOnMain {
            transcriptCallback = null
            try {
                speechRecognizer?.cancel()
            } catch (_: Throwable) {
                // Ignore recognizer cancel failures during teardown
            }
            _state.update {
                it.copy(
                    status = ASRStatus.Idle,
                    transcript = "",
                    errorMessage = null,
                    amplitudes = emptyList(),
                )
            }
        }
    }

    override fun dispose() {
        runOnMain {
            disposed = true
            transcriptCallback = null
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            } catch (_: Throwable) {
                // Ignore recognizer destroy failures
            }
            speechRecognizer = null
        }
    }

    private fun ensureRecognizer(): SpeechRecognizer? {
        speechRecognizer?.let { return it }
        return try {
            SpeechRecognizer.createSpeechRecognizer(context).also {
                it.setRecognitionListener(listener)
                speechRecognizer = it
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun errorMessageRes(error: Int): Int = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> R.string.voice_dictation_error_audio
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> R.string.voice_dictation_permission_required
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
        -> R.string.voice_dictation_error_network
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> R.string.voice_dictation_error_busy
        else -> R.string.voice_dictation_error_generic
    }
}
