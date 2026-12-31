package io.github.esnihil.qloq.ui.pages.chat

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.util.Log
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.ai.core.MessageRole
import io.github.esnihil.qloq.ai.core.ReasoningLevel
import io.github.esnihil.qloq.ai.provider.Model
import io.github.esnihil.qloq.ai.provider.ProviderManager
import io.github.esnihil.qloq.ai.provider.ProviderSetting
import io.github.esnihil.qloq.ai.provider.supportsDirectAudioInput
import io.github.esnihil.qloq.ai.ui.UIMessage
import io.github.esnihil.qloq.ai.ui.UIMessagePart
import io.github.esnihil.qloq.asr.ASRStatus
import io.github.esnihil.qloq.asr.PcmAudioRecorder
import io.github.esnihil.qloq.asr.appendAmplitude
import io.github.esnihil.qloq.data.ai.UsageRecorder
import io.github.esnihil.qloq.data.ai.UsageSource
import io.github.esnihil.qloq.data.ai.UsageTag
import io.github.esnihil.qloq.data.ai.backgroundTextGenerationParams
import io.github.esnihil.qloq.data.ai.prompts.DEFAULT_SMART_DICTATION_PROMPT
import io.github.esnihil.qloq.data.datastore.Settings
import io.github.esnihil.qloq.data.datastore.findModelById
import io.github.esnihil.qloq.data.datastore.findProvider
import io.github.esnihil.qloq.data.model.Assistant
import io.github.esnihil.qloq.data.model.Conversation
import io.github.esnihil.qloq.data.model.getChatModelOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.concurrent.atomic.AtomicLong
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.Uuid

private const val TAG = "SmartDictation"
private const val DIRECT_AUDIO_TIMEOUT_MS = 30_000L
private const val POLISH_TIMEOUT_MS = 20_000L
private const val DIRECT_AUDIO_USER_CUE =
    "Transcribe and clean up the spoken audio strictly following the system instructions."

private val OuterCodeFenceRegex = Regex("^```[^\\n]*\\n([\\s\\S]*?)\\n?```$")

enum class SmartDictationPhase {
    Idle,
    Recording,
    Transcribing,
    Polishing,
}

enum class SmartDictationMode {
    Passthrough,
    DirectAudio,
    HybridPolish,
}

sealed interface SmartDictationRoute {
    data object Passthrough : SmartDictationRoute
    data class DirectAudio(val provider: ProviderSetting, val model: Model) : SmartDictationRoute
    data class HybridPolish(val provider: ProviderSetting, val model: Model) : SmartDictationRoute
}

data class SmartDictationUndo(
    val baseText: String,
    val rawTranscript: String,
    val fullPolishedText: String,
)

data class SmartDictationToast(
    val id: Long,
    val message: String,
    val isWarning: Boolean,
)

data class SmartDictationUiState(
    val phase: SmartDictationPhase = SmartDictationPhase.Idle,
    val mode: SmartDictationMode = SmartDictationMode.Passthrough,
    val amplitudes: List<Float> = emptyList(),
    val undo: SmartDictationUndo? = null,
    val toast: SmartDictationToast? = null,
) {
    val isRecordingDirectAudio: Boolean
        get() = phase == SmartDictationPhase.Recording && mode == SmartDictationMode.DirectAudio

    val isProcessing: Boolean
        get() = phase == SmartDictationPhase.Transcribing || phase == SmartDictationPhase.Polishing

    val isBusy: Boolean
        get() = phase != SmartDictationPhase.Idle
}

interface SmartDictationAsrBridge {
    val isAvailable: Boolean
    fun start(onTranscriptChange: (String) -> Unit)
    fun stop()
    fun cancel()
}

interface DirectAudioCapture {
    fun start(
        onAmplitude: (Float) -> Unit,
        onMaxDurationReached: () -> Unit,
        onError: (Throwable) -> Unit,
    ): Boolean

    fun stop(): ByteArray?
    fun cancel()
    fun release()
}

interface SmartDictationLlmClient {
    suspend fun generate(
        provider: ProviderSetting,
        model: Model,
        systemPrompt: String,
        userMessage: UIMessage,
        assistantId: Uuid,
        conversationId: Uuid,
    ): String
}

class AndroidDirectAudioCapture(
    context: Context,
    scope: CoroutineScope? = null,
) : DirectAudioCapture {
    private val appContext = context.applicationContext
    private val recorder = PcmAudioRecorder(appContext, scope = scope)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
        )
        .setAcceptsDelayedFocusGain(false)
        .build()

    override fun start(
        onAmplitude: (Float) -> Unit,
        onMaxDurationReached: () -> Unit,
        onError: (Throwable) -> Unit,
    ): Boolean {
        val focusResult = audioManager.requestAudioFocus(audioFocusRequest)
        if (focusResult != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            onError(IllegalStateException("Audio focus denied"))
            return false
        }
        val started = recorder.start(
            onAmplitude = onAmplitude,
            onMaxDurationReached = onMaxDurationReached,
            onError = onError,
        )
        if (!started) {
            audioManager.abandonAudioFocusRequest(audioFocusRequest)
        }
        return started
    }

    override fun stop(): ByteArray? = try {
        recorder.stop()
    } finally {
        audioManager.abandonAudioFocusRequest(audioFocusRequest)
    }

    override fun cancel() {
        try {
            recorder.cancel()
        } finally {
            audioManager.abandonAudioFocusRequest(audioFocusRequest)
        }
    }

    override fun release() {
        try {
            recorder.release()
        } finally {
            audioManager.abandonAudioFocusRequest(audioFocusRequest)
        }
    }
}

class ProviderSmartDictationLlmClient(
    private val providerManager: ProviderManager,
    private val usageRecorder: UsageRecorder,
) : SmartDictationLlmClient {
    override suspend fun generate(
        provider: ProviderSetting,
        model: Model,
        systemPrompt: String,
        userMessage: UIMessage,
        assistantId: Uuid,
        conversationId: Uuid,
    ): String {
        val wrapped = usageRecorder.wrap(
            providerManager.getProviderByType(provider),
            UsageTag(
                source = UsageSource.SMART_DICTATION,
                assistantId = assistantId,
                conversationId = conversationId,
            ),
        )
        val params = backgroundTextGenerationParams(
            model = model.copy(tools = emptySet()),
            sessionId = Uuid.random(),
            reasoningLevel = ReasoningLevel.OFF,
        ).copy(tools = emptyList())
        val result = wrapped.generateText(
            providerSetting = provider,
            messages = listOf(
                UIMessage.system(systemPrompt),
                userMessage,
            ),
            params = params,
        )
        return result.message.toText()
    }
}

/**
 * Resolves the LLM `(ProviderSetting, Model)` for Smart Dictation in order:
 * 1. `settings.smartDictationModelId`
 * 2. `settings.fastModelId`
 * 3. Active conversation / assistant chat model (`getChatModelOf` -> `assistant.chatModelId` -> `settings.chatModelId`)
 */
internal fun resolveSmartDictationTarget(
    settings: Settings,
    conversation: Conversation,
    assistant: Assistant,
): Pair<ProviderSetting, Model>? {
    val candidates = listOfNotNull(
        settings.smartDictationModelId,
        settings.fastModelId,
        settings.getChatModelOf(conversation)?.id,
        assistant.chatModelId,
        settings.chatModelId,
    ).distinct()

    for (modelId in candidates) {
        val model = settings.findModelById(modelId) ?: continue
        val owningProvider = model.findProvider(settings.providers, checkOverwrite = false) ?: continue
        if (!owningProvider.enabled) continue
        val effectiveProvider = model.findProvider(settings.providers, checkOverwrite = true) ?: continue
        if (!effectiveProvider.enabled) continue
        return effectiveProvider to model
    }
    return null
}

/**
 * Selects the dictation routing strategy before audio capture begins.
 */
internal fun decideSmartDictationRoute(
    settings: Settings,
    conversation: Conversation,
    assistant: Assistant,
): SmartDictationRoute {
    if (!settings.enableSmartDictation) return SmartDictationRoute.Passthrough
    val (provider, model) = resolveSmartDictationTarget(settings, conversation, assistant)
        ?: return SmartDictationRoute.Passthrough
    return if (settings.selectedASRProviderId == null && supportsDirectAudioInput(provider, model)) {
        SmartDictationRoute.DirectAudio(provider, model)
    } else {
        SmartDictationRoute.HybridPolish(provider, model)
    }
}

internal fun joinDictationText(baseText: String, addition: String): String {
    val spacer = if (baseText.isBlank() || addition.isBlank()) "" else " "
    return baseText + spacer + addition
}

internal fun sanitizeDictationOutput(raw: String): String {
    val trimmed = raw.trim()
    val match = OuterCodeFenceRegex.matchEntire(trimmed)
    return (match?.groupValues?.get(1) ?: trimmed).trim()
}

internal fun buildPolishUserPrompt(rawTranscript: String): String =
    "Clean up the following raw speech-to-text transcript. Output only the cleaned text:\n\n" +
        "<transcript>\n$rawTranscript\n</transcript>"

/**
 * Conversation-scoped coordinator for hybrid Smart Dictation (Direct Audio transcription,
 * Hybrid ASR -> LLM polish, and standard ASR passthrough).
 */
class SmartDictationController(
    private val scope: CoroutineScope,
    private val getSettings: () -> Settings,
    private val getConversation: () -> Conversation,
    private val getAssistant: () -> Assistant,
    private val getText: () -> String,
    private val setText: (text: String, usedVoiceDictation: Boolean) -> Unit,
    private val directAudioCapture: DirectAudioCapture,
    private val llmClient: SmartDictationLlmClient,
    private val resolveString: (Int) -> String,
    private val getUsedVoiceDictation: () -> Boolean = { false },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val transcribeTimeoutMs: Long = DIRECT_AUDIO_TIMEOUT_MS,
    private val polishTimeoutMs: Long = POLISH_TIMEOUT_MS,
    private val logWarning: (String, Throwable?) -> Unit = { message, error ->
        Log.w(TAG, message, error)
    },
) {
    private val _state = MutableStateFlow(SmartDictationUiState())
    val state: StateFlow<SmartDictationUiState> = _state.asStateFlow()

    private val sessionCounter = AtomicLong(0L)
    private val toastCounter = AtomicLong(0L)

    @Volatile private var activeSessionId = 0L
    private var activeRoute: SmartDictationRoute = SmartDictationRoute.Passthrough
    private var activeAsr: SmartDictationAsrBridge? = null
    private var activeJob: Job? = null
    private var baseText: String = ""
    private var baseUsedVoiceDictation: Boolean = false
    private var lastRawTranscript: String = ""
    private var awaitingAsrFinish: Boolean = false
    private var asrSawActiveStatus: Boolean = false

    fun start(asr: SmartDictationAsrBridge) {
        if (_state.value.isBusy) return
        clearUndo()

        val settings = getSettings()
        val conversation = getConversation()
        val assistant = getAssistant()
        val route = decideSmartDictationRoute(settings, conversation, assistant)

        when (route) {
            is SmartDictationRoute.DirectAudio -> startDirectAudio(route)
            is SmartDictationRoute.HybridPolish -> startAsr(asr, route)
            SmartDictationRoute.Passthrough -> startAsr(asr, SmartDictationRoute.Passthrough)
        }
    }

    private fun startDirectAudio(route: SmartDictationRoute.DirectAudio) {
        val mySessionId = sessionCounter.incrementAndGet()
        activeSessionId = mySessionId
        activeRoute = route
        activeAsr = null
        baseText = getText()
        baseUsedVoiceDictation = getUsedVoiceDictation()
        lastRawTranscript = ""
        awaitingAsrFinish = false
        asrSawActiveStatus = false

        var errorEmitted = false
        val started = directAudioCapture.start(
            onAmplitude = { amplitude ->
                if (activeSessionId == mySessionId && _state.value.isRecordingDirectAudio) {
                    _state.update { it.copy(amplitudes = it.amplitudes.appendAmplitude(amplitude)) }
                }
            },
            onMaxDurationReached = {
                scope.launch {
                    if (activeSessionId == mySessionId && _state.value.isRecordingDirectAudio) {
                        finishDirectAudio(mySessionId, route)
                    }
                }
            },
            onError = { error ->
                errorEmitted = true
                logWarning("Direct audio capture error", error)
                if (activeSessionId == mySessionId) {
                    directAudioCapture.cancel()
                    resetToIdle()
                    emitToast(
                        message = error.message?.takeIf { it.isNotBlank() }
                            ?: resolveString(R.string.smart_dictation_error_recorder),
                        isWarning = false,
                    )
                }
            },
        )

        if (!started) {
            if (activeSessionId == mySessionId) {
                resetToIdle()
                if (!errorEmitted) {
                    emitToast(resolveString(R.string.smart_dictation_error_recorder), isWarning = false)
                }
            }
            return
        }

        _state.update {
            it.copy(
                phase = SmartDictationPhase.Recording,
                mode = SmartDictationMode.DirectAudio,
                amplitudes = emptyList(),
            )
        }
    }

    private fun startAsr(asr: SmartDictationAsrBridge, route: SmartDictationRoute) {
        if (!asr.isAvailable) {
            emitToast(resolveString(R.string.voice_dictation_unavailable), isWarning = true)
            return
        }

        val mySessionId = sessionCounter.incrementAndGet()
        activeSessionId = mySessionId
        activeRoute = route
        activeAsr = asr
        baseText = getText()
        baseUsedVoiceDictation = getUsedVoiceDictation()
        lastRawTranscript = ""
        awaitingAsrFinish = route is SmartDictationRoute.HybridPolish
        asrSawActiveStatus = false

        _state.update {
            it.copy(
                phase = SmartDictationPhase.Idle,
                mode = if (route is SmartDictationRoute.HybridPolish) {
                    SmartDictationMode.HybridPolish
                } else {
                    SmartDictationMode.Passthrough
                },
                amplitudes = emptyList(),
            )
        }

        asr.start { transcript ->
            if (activeSessionId != mySessionId) return@start
            lastRawTranscript = transcript
            val fullText = joinDictationText(baseText, transcript)
            val usedVoice = baseUsedVoiceDictation || transcript.isNotBlank()
            setText(fullText, usedVoice)
        }
    }

    fun stop() {
        val current = _state.value
        if (current.isRecordingDirectAudio) {
            finishDirectAudio(activeSessionId, activeRoute as? SmartDictationRoute.DirectAudio ?: return)
        } else {
            activeAsr?.stop()
        }
    }

    fun cancel() {
        val current = _state.value
        val cancelledSessionId = sessionCounter.incrementAndGet()
        activeSessionId = cancelledSessionId

        activeJob?.cancel()
        activeJob = null
        awaitingAsrFinish = false
        asrSawActiveStatus = false

        when {
            current.isRecordingDirectAudio -> {
                directAudioCapture.cancel()
                setText(baseText, baseUsedVoiceDictation)
                resetToIdle()
            }

            current.phase == SmartDictationPhase.Transcribing -> {
                setText(baseText, baseUsedVoiceDictation)
                resetToIdle()
            }

            current.phase == SmartDictationPhase.Polishing -> {
                // Keep the already-captured raw transcript intact when polishing is cancelled.
                resetToIdle()
            }

            else -> {
                // Active ASR recording (HybridPolish or Passthrough)
                val asr = activeAsr
                activeAsr = null
                if (asr != null) {
                    asr.cancel()
                    setText(baseText, baseUsedVoiceDictation)
                }
                resetToIdle()
            }
        }
    }

    fun onAsrStatusChanged(status: ASRStatus) {
        if (!awaitingAsrFinish) return
        val mySessionId = activeSessionId
        when (status) {
            ASRStatus.Listening,
            ASRStatus.Stopping,
            -> asrSawActiveStatus = true

            ASRStatus.Idle -> {
                if (asrSawActiveStatus) {
                    awaitingAsrFinish = false
                    asrSawActiveStatus = false
                    val route = activeRoute as? SmartDictationRoute.HybridPolish
                    activeAsr = null
                    if (route != null) {
                        startPolishing(mySessionId, route, baseText, lastRawTranscript)
                    } else {
                        resetToIdle()
                    }
                }
            }

            ASRStatus.Error -> {
                awaitingAsrFinish = false
                asrSawActiveStatus = false
                activeAsr = null
                resetToIdle()
            }

            ASRStatus.Connecting -> Unit
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun finishDirectAudio(
        mySessionId: Long,
        route: SmartDictationRoute.DirectAudio,
    ) {
        val wavBytes = directAudioCapture.stop()
        if (activeSessionId != mySessionId) return

        if (wavBytes == null || wavBytes.isEmpty()) {
            resetToIdle()
            return
        }

        val capturedBaseText = baseText
        val settings = getSettings()
        val systemPrompt = settings.smartDictationPrompt.ifBlank { DEFAULT_SMART_DICTATION_PROMPT }
        val conversation = getConversation()
        val assistant = getAssistant()

        _state.update {
            it.copy(
                phase = SmartDictationPhase.Transcribing,
                mode = SmartDictationMode.DirectAudio,
                amplitudes = emptyList(),
            )
        }

        activeJob?.cancel()
        activeJob = scope.launch {
            try {
                val rawResponse = withContext(ioDispatcher) {
                    val dataUrl = "data:audio/wav;base64,${Base64.encode(wavBytes)}"
                    val userMessage = UIMessage(
                        role = MessageRole.USER,
                        parts = listOf(
                            UIMessagePart.Audio(url = dataUrl, mime = "audio/wav"),
                            UIMessagePart.Text(DIRECT_AUDIO_USER_CUE),
                        ),
                    )
                    withTimeout(transcribeTimeoutMs.milliseconds) {
                        llmClient.generate(
                            provider = route.provider,
                            model = route.model,
                            systemPrompt = systemPrompt,
                            userMessage = userMessage,
                            assistantId = assistant.id,
                            conversationId = conversation.id,
                        )
                    }
                }

                if (activeSessionId != mySessionId) return@launch
                val cleaned = sanitizeDictationOutput(rawResponse)
                if (cleaned.isNotBlank()) {
                    setText(joinDictationText(capturedBaseText, cleaned), true)
                }
                resetToIdle()
            } catch (e: TimeoutCancellationException) {
                logWarning("Direct audio transcription timed out", e)
                if (activeSessionId == mySessionId) {
                    resetToIdle()
                    emitToast(resolveString(R.string.smart_dictation_error_transcribe), isWarning = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logWarning("Direct audio transcription failed", e)
                if (activeSessionId == mySessionId) {
                    resetToIdle()
                    emitToast(
                        message = e.message?.takeIf { it.isNotBlank() }
                            ?: resolveString(R.string.smart_dictation_error_transcribe),
                        isWarning = false,
                    )
                }
            }
        }
    }

    private fun startPolishing(
        mySessionId: Long,
        route: SmartDictationRoute.HybridPolish,
        capturedBaseText: String,
        rawTranscriptInput: String,
    ) {
        val rawTranscript = rawTranscriptInput.trim()
        if (rawTranscript.isBlank()) {
            resetToIdle()
            return
        }

        val expectedTextBeforePolish = joinDictationText(capturedBaseText, rawTranscriptInput)
        val settings = getSettings()
        val systemPrompt = settings.smartDictationPrompt.ifBlank { DEFAULT_SMART_DICTATION_PROMPT }
        val conversation = getConversation()
        val assistant = getAssistant()

        _state.update {
            it.copy(
                phase = SmartDictationPhase.Polishing,
                mode = SmartDictationMode.HybridPolish,
                amplitudes = emptyList(),
            )
        }

        activeJob?.cancel()
        activeJob = scope.launch {
            try {
                val rawResponse = withContext(ioDispatcher) {
                    withTimeout(polishTimeoutMs.milliseconds) {
                        llmClient.generate(
                            provider = route.provider,
                            model = route.model,
                            systemPrompt = systemPrompt,
                            userMessage = UIMessage.user(buildPolishUserPrompt(rawTranscript)),
                            assistantId = assistant.id,
                            conversationId = conversation.id,
                        )
                    }
                }

                if (activeSessionId != mySessionId) return@launch
                val polished = sanitizeDictationOutput(rawResponse)
                val currentText = getText()
                if (currentText == expectedTextBeforePolish && polished.isNotBlank() && polished != rawTranscript) {
                    val fullPolished = joinDictationText(capturedBaseText, polished)
                    setText(fullPolished, true)
                    _state.update {
                        it.copy(
                            phase = SmartDictationPhase.Idle,
                            mode = SmartDictationMode.Passthrough,
                            amplitudes = emptyList(),
                            undo = SmartDictationUndo(
                                baseText = capturedBaseText,
                                rawTranscript = rawTranscript,
                                fullPolishedText = fullPolished,
                            ),
                        )
                    }
                    return@launch
                }
                resetToIdle()
            } catch (e: TimeoutCancellationException) {
                logWarning("Dictation polish timed out", e)
                if (activeSessionId == mySessionId) {
                    resetToIdle()
                    emitToast(resolveString(R.string.smart_dictation_warning_polish), isWarning = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logWarning("Dictation polish failed", e)
                if (activeSessionId == mySessionId) {
                    resetToIdle()
                    emitToast(resolveString(R.string.smart_dictation_warning_polish), isWarning = true)
                }
            }
        }
    }

    fun applyUndo() {
        val undo = _state.value.undo ?: return
        setText(joinDictationText(undo.baseText, undo.rawTranscript), true)
        clearUndo()
    }

    fun dismissUndo() {
        clearUndo()
    }

    fun onUserTextChanged(currentText: String) {
        val undo = _state.value.undo ?: return
        if (currentText != undo.fullPolishedText) {
            clearUndo()
        }
    }

    fun onMessageSent() {
        clearUndo()
    }

    fun consumeToast(toastId: Long) {
        _state.update { state ->
            if (state.toast?.id == toastId) state.copy(toast = null) else state
        }
    }

    fun release() {
        activeSessionId = sessionCounter.incrementAndGet()
        activeJob?.cancel()
        activeJob = null
        awaitingAsrFinish = false
        asrSawActiveStatus = false
        activeAsr?.cancel()
        activeAsr = null
        directAudioCapture.release()
        _state.update {
            SmartDictationUiState()
        }
    }

    private fun clearUndo() {
        _state.update { state ->
            if (state.undo != null) state.copy(undo = null) else state
        }
    }

    private fun resetToIdle() {
        activeJob = null
        _state.update {
            it.copy(
                phase = SmartDictationPhase.Idle,
                mode = SmartDictationMode.Passthrough,
                amplitudes = emptyList(),
            )
        }
    }

    private fun emitToast(message: String, isWarning: Boolean) {
        _state.update {
            it.copy(
                toast = SmartDictationToast(
                    id = toastCounter.incrementAndGet(),
                    message = message,
                    isWarning = isWarning,
                ),
            )
        }
    }
}
