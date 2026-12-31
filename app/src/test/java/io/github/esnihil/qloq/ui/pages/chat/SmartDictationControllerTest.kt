package io.github.esnihil.qloq.ui.pages.chat

import io.github.esnihil.qloq.ai.provider.Model
import io.github.esnihil.qloq.ai.provider.ProviderSetting
import io.github.esnihil.qloq.ai.ui.UIMessage
import io.github.esnihil.qloq.ai.ui.UIMessagePart
import io.github.esnihil.qloq.asr.ASRProviderSetting
import io.github.esnihil.qloq.asr.ASRStatus
import io.github.esnihil.qloq.data.datastore.Settings
import io.github.esnihil.qloq.data.model.Assistant
import io.github.esnihil.qloq.data.model.Conversation
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class SmartDictationControllerTest {
    private val geminiModel = Model(
        id = Uuid.parse("00000000-0000-0000-0000-000000000001"),
        modelId = "gemini-2.5-flash",
        displayName = "Gemini Flash",
    )
    private val claudeModel = Model(
        id = Uuid.parse("00000000-0000-0000-0000-000000000002"),
        modelId = "claude-sonnet-4",
        displayName = "Claude Sonnet",
    )
    private val deepSeekModel = Model(
        id = Uuid.parse("00000000-0000-0000-0000-000000000003"),
        modelId = "deepseek-chat",
        displayName = "DeepSeek Chat",
    )
    private val googleProvider = ProviderSetting.Google(
        id = Uuid.parse("00000000-0000-0000-0000-000000000101"),
        name = "Google",
        enabled = true,
        models = listOf(geminiModel),
    )
    private val claudeProvider = ProviderSetting.Claude(
        id = Uuid.parse("00000000-0000-0000-0000-000000000102"),
        name = "Claude",
        enabled = true,
        models = listOf(claudeModel),
    )
    private val deepSeekProvider = ProviderSetting.OpenAI(
        id = Uuid.parse("00000000-0000-0000-0000-000000000103"),
        name = "DeepSeek",
        enabled = true,
        models = listOf(deepSeekModel),
    )
    private val cloudAsrProvider = ASRProviderSetting.OpenAIRealtime(
        id = Uuid.parse("00000000-0000-0000-0000-000000000201"),
        name = "OpenAI Realtime",
        apiKey = "sk-test",
    )
    private val defaultAssistant = Assistant(
        id = Uuid.parse("00000000-0000-0000-0000-000000000301"),
        name = "Default",
    )
    private val defaultConversation = Conversation.ofId(
        id = Uuid.parse("00000000-0000-0000-0000-000000000401"),
        assistantId = defaultAssistant.id,
    )

    // --- Routing tests ---

    @Test
    fun `routing returns passthrough when smart dictation is disabled`() {
        val settings = Settings(
            enableSmartDictation = false,
            providers = listOf(googleProvider),
            fastModelId = geminiModel.id,
        )

        val route = decideSmartDictationRoute(settings, defaultConversation, defaultAssistant)

        assertEquals(SmartDictationRoute.Passthrough, route)
    }

    @Test
    fun `routing returns passthrough when no model is configured`() {
        val settings = Settings(
            enableSmartDictation = true,
            providers = emptyList(),
        )

        val route = decideSmartDictationRoute(settings, defaultConversation, defaultAssistant)

        assertEquals(SmartDictationRoute.Passthrough, route)
    }

    @Test
    fun `routing returns direct audio for gemini when system dictation is selected`() {
        val settings = Settings(
            enableSmartDictation = true,
            selectedASRProviderId = null,
            providers = listOf(googleProvider),
            fastModelId = geminiModel.id,
        )

        val route = decideSmartDictationRoute(settings, defaultConversation, defaultAssistant)

        assertTrue(route is SmartDictationRoute.DirectAudio)
        assertEquals(geminiModel.id, (route as SmartDictationRoute.DirectAudio).model.id)
    }

    @Test
    fun `routing returns hybrid polish for text only models`() {
        val claudeSettings = Settings(
            enableSmartDictation = true,
            selectedASRProviderId = null,
            providers = listOf(claudeProvider),
            fastModelId = claudeModel.id,
        )
        val deepSeekSettings = Settings(
            enableSmartDictation = true,
            selectedASRProviderId = null,
            providers = listOf(deepSeekProvider),
            fastModelId = deepSeekModel.id,
        )

        assertTrue(
            decideSmartDictationRoute(
                claudeSettings,
                defaultConversation,
                defaultAssistant
            ) is SmartDictationRoute.HybridPolish
        )
        assertTrue(
            decideSmartDictationRoute(
                deepSeekSettings,
                defaultConversation,
                defaultAssistant
            ) is SmartDictationRoute.HybridPolish
        )
    }

    @Test
    fun `routing respects explicit cloud ASR provider by using hybrid polish`() {
        val settings = Settings(
            enableSmartDictation = true,
            asrProviders = listOf(cloudAsrProvider),
            selectedASRProviderId = cloudAsrProvider.id,
            providers = listOf(googleProvider),
            fastModelId = geminiModel.id,
        )

        val route = decideSmartDictationRoute(settings, defaultConversation, defaultAssistant)

        assertTrue(route is SmartDictationRoute.HybridPolish)
    }

    // --- Model resolution fallback chain tests ---

    @Test
    fun `model resolution prefers smartDictationModelId then fastModelId then active chat model`() {
        val assistant = defaultAssistant.copy(chatModelId = deepSeekModel.id)
        val providers = listOf(googleProvider, claudeProvider, deepSeekProvider)

        val explicitSettings = Settings(
            providers = providers,
            smartDictationModelId = claudeModel.id,
            fastModelId = geminiModel.id,
            chatModelId = deepSeekModel.id,
        )
        assertEquals(
            claudeModel.id,
            resolveSmartDictationTarget(explicitSettings, defaultConversation, assistant)?.second?.id
        )

        val fastFallbackSettings = explicitSettings.copy(smartDictationModelId = null)
        assertEquals(
            geminiModel.id,
            resolveSmartDictationTarget(fastFallbackSettings, defaultConversation, assistant)?.second?.id
        )

        val chatFallbackSettings = fastFallbackSettings.copy(fastModelId = Uuid.random())
        assertEquals(
            deepSeekModel.id,
            resolveSmartDictationTarget(chatFallbackSettings, defaultConversation, assistant)?.second?.id
        )

        val disabledGoogleSettings = explicitSettings.copy(
            providers = listOf(googleProvider.copy(enabled = false), claudeProvider, deepSeekProvider),
            smartDictationModelId = null,
            fastModelId = geminiModel.id,
            chatModelId = deepSeekModel.id,
        )
        assertEquals(
            deepSeekModel.id,
            resolveSmartDictationTarget(disabledGoogleSettings, defaultConversation, assistant)?.second?.id
        )
    }

    // --- Output sanitization tests ---

    @Test
    fun `sanitizeDictationOutput trims and strips outer code fences`() {
        assertEquals("Hello world.", sanitizeDictationOutput("  Hello world.  "))
        assertEquals("Hello world.", sanitizeDictationOutput("```\nHello world.\n```"))
        assertEquals("val x = 1", sanitizeDictationOutput("```kotlin\nval x = 1\n```"))
        assertEquals("Use `foo()` here.", sanitizeDictationOutput("Use `foo()` here."))
    }

    // --- Direct Audio tests ---

    @Test
    fun `direct audio success inserts cleaned text with data url and sets usedVoiceDictation`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var text = "Prefix"
        var usedVoice = false
        val capture = FakeDirectAudioCapture(wavToReturn = byteArrayOf(1, 2, 3, 4))
        val llm = FakeLlmClient { "```\nCleaned speech.\n```" }
        val settings = Settings(
            enableSmartDictation = true,
            selectedASRProviderId = null,
            providers = listOf(googleProvider),
            fastModelId = geminiModel.id,
        )
        val controller = SmartDictationController(
            scope = this,
            getSettings = { settings },
            getConversation = { defaultConversation },
            getAssistant = { defaultAssistant },
            getText = { text },
            setText = { newText, voice ->
                text = newText
                usedVoice = voice
            },
            directAudioCapture = capture,
            llmClient = llm,
            resolveString = { "err_$it" },
            ioDispatcher = dispatcher,
        )

        controller.start(FakeAsrBridge())
        assertEquals(SmartDictationPhase.Recording, controller.state.value.phase)
        assertTrue(controller.state.value.isRecordingDirectAudio)

        controller.stop()
        assertEquals(SmartDictationPhase.Transcribing, controller.state.value.phase)
        advanceUntilIdle()

        assertEquals("Prefix Cleaned speech.", text)
        assertTrue(usedVoice)
        assertEquals(SmartDictationPhase.Idle, controller.state.value.phase)
        val audioPart = llm.lastUserMessage?.parts?.filterIsInstance<UIMessagePart.Audio>()?.singleOrNull()
        assertNotNull(audioPart)
        assertTrue(audioPart!!.url.startsWith("data:audio/wav;base64,"))
        assertEquals("audio/wav", audioPart.mime)
    }

    @Test
    fun `direct audio short recording returns idle without calling llm`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val capture = FakeDirectAudioCapture(wavToReturn = null)
        val llm = FakeLlmClient { "Should not run" }
        val settings = Settings(
            enableSmartDictation = true,
            providers = listOf(googleProvider),
            fastModelId = geminiModel.id,
        )
        val controller = SmartDictationController(
            scope = this,
            getSettings = { settings },
            getConversation = { defaultConversation },
            getAssistant = { defaultAssistant },
            getText = { "" },
            setText = { _, _ -> },
            directAudioCapture = capture,
            llmClient = llm,
            resolveString = { "err_$it" },
            ioDispatcher = dispatcher,
        )

        controller.start(FakeAsrBridge())
        controller.stop()
        advanceUntilIdle()

        assertEquals(SmartDictationPhase.Idle, controller.state.value.phase)
        assertEquals(0, llm.callCount)
    }

    @Test
    fun `direct audio cancel mid record and mid transcribe restore base text`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var text = "Original"
        var usedVoice = false
        val capture = FakeDirectAudioCapture(wavToReturn = byteArrayOf(1, 2, 3))
        val deferred = CompletableDeferred<String>()
        val llm = FakeLlmClient { deferred.await() }
        val settings = Settings(
            enableSmartDictation = true,
            providers = listOf(googleProvider),
            fastModelId = geminiModel.id,
        )
        val controller = SmartDictationController(
            scope = this,
            getSettings = { settings },
            getConversation = { defaultConversation },
            getAssistant = { defaultAssistant },
            getText = { text },
            setText = { newText, voice ->
                text = newText
                usedVoice = voice
            },
            directAudioCapture = capture,
            llmClient = llm,
            resolveString = { "err_$it" },
            ioDispatcher = dispatcher,
        )

        // Cancel mid-record
        controller.start(FakeAsrBridge())
        controller.cancel()
        assertEquals(1, capture.cancelCalls)
        assertEquals("Original", text)
        assertFalse(usedVoice)
        assertEquals(SmartDictationPhase.Idle, controller.state.value.phase)

        // Cancel mid-transcribe
        controller.start(FakeAsrBridge())
        controller.stop()
        assertEquals(SmartDictationPhase.Transcribing, controller.state.value.phase)
        controller.cancel()
        deferred.complete("Ignored")
        advanceUntilIdle()
        assertEquals("Original", text)
        assertEquals(SmartDictationPhase.Idle, controller.state.value.phase)
    }

    @Test
    fun `direct audio error keeps base text and emits error toast`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var text = "Keep me"
        val capture = FakeDirectAudioCapture(wavToReturn = byteArrayOf(1, 2, 3))
        val llm = FakeLlmClient { throw RuntimeException("Network failed") }
        val settings = Settings(
            enableSmartDictation = true,
            providers = listOf(googleProvider),
            fastModelId = geminiModel.id,
        )
        val controller = SmartDictationController(
            scope = this,
            getSettings = { settings },
            getConversation = { defaultConversation },
            getAssistant = { defaultAssistant },
            getText = { text },
            setText = { newText, _ -> text = newText },
            directAudioCapture = capture,
            llmClient = llm,
            resolveString = { "fallback_error" },
            ioDispatcher = dispatcher,
            logWarning = { _, _ -> },
        )

        controller.start(FakeAsrBridge())
        controller.stop()
        advanceUntilIdle()

        assertEquals("Keep me", text)
        assertEquals(SmartDictationPhase.Idle, controller.state.value.phase)
        assertNotNull(controller.state.value.toast)
        assertFalse(controller.state.value.toast!!.isWarning)
    }

    // --- Hybrid ASR + Polish tests ---

    @Test
    fun `hybrid polish replaces raw transcript, supports undo, and clears undo on edit`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var text = "Intro"
        var usedVoice = false
        val asr = FakeAsrBridge()
        val llm = FakeLlmClient { "Polished sentence." }
        val settings = Settings(
            enableSmartDictation = true,
            providers = listOf(claudeProvider),
            fastModelId = claudeModel.id,
        )
        val controller = SmartDictationController(
            scope = this,
            getSettings = { settings },
            getConversation = { defaultConversation },
            getAssistant = { defaultAssistant },
            getText = { text },
            setText = { newText, voice ->
                text = newText
                usedVoice = voice
            },
            directAudioCapture = FakeDirectAudioCapture(null),
            llmClient = llm,
            resolveString = { "warn_$it" },
            ioDispatcher = dispatcher,
        )

        controller.start(asr)
        controller.onAsrStatusChanged(ASRStatus.Listening)
        asr.emitTranscript("um polished sentence")
        assertEquals("Intro um polished sentence", text)
        controller.onAsrStatusChanged(ASRStatus.Stopping)
        controller.onAsrStatusChanged(ASRStatus.Idle)

        assertEquals(SmartDictationPhase.Polishing, controller.state.value.phase)
        advanceUntilIdle()

        assertEquals("Intro Polished sentence.", text)
        assertTrue(usedVoice)
        assertTrue(llm.lastUserMessage?.toText()?.contains("<transcript>\num polished sentence\n</transcript>") == true)
        assertNotNull(controller.state.value.undo)

        // Undo restores raw transcript
        controller.applyUndo()
        assertEquals("Intro um polished sentence", text)
        assertNull(controller.state.value.undo)
    }

    @Test
    fun `hybrid polish stale edit guard does not overwrite user edit`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var text = ""
        val asr = FakeAsrBridge()
        val deferred = CompletableDeferred<String>()
        val llm = FakeLlmClient { deferred.await() }
        val settings = Settings(
            enableSmartDictation = true,
            providers = listOf(claudeProvider),
            fastModelId = claudeModel.id,
        )
        val controller = SmartDictationController(
            scope = this,
            getSettings = { settings },
            getConversation = { defaultConversation },
            getAssistant = { defaultAssistant },
            getText = { text },
            setText = { newText, _ -> text = newText },
            directAudioCapture = FakeDirectAudioCapture(null),
            llmClient = llm,
            resolveString = { "warn_$it" },
            ioDispatcher = dispatcher,
        )

        controller.start(asr)
        controller.onAsrStatusChanged(ASRStatus.Listening)
        asr.emitTranscript("raw words")
        controller.onAsrStatusChanged(ASRStatus.Idle)

        // User edits text while polishing is in flight
        text = "user manually changed this"
        controller.onUserTextChanged(text)
        deferred.complete("Polished words.")
        advanceUntilIdle()

        assertEquals("user manually changed this", text)
        assertNull(controller.state.value.undo)
        assertEquals(SmartDictationPhase.Idle, controller.state.value.phase)
    }

    @Test
    fun `hybrid polish failure keeps raw transcript and emits warning toast`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var text = ""
        val asr = FakeAsrBridge()
        val llm = FakeLlmClient { throw RuntimeException("LLM down") }
        val settings = Settings(
            enableSmartDictation = true,
            providers = listOf(claudeProvider),
            fastModelId = claudeModel.id,
        )
        val controller = SmartDictationController(
            scope = this,
            getSettings = { settings },
            getConversation = { defaultConversation },
            getAssistant = { defaultAssistant },
            getText = { text },
            setText = { newText, _ -> text = newText },
            directAudioCapture = FakeDirectAudioCapture(null),
            llmClient = llm,
            resolveString = { "Couldn't polish" },
            ioDispatcher = dispatcher,
            logWarning = { _, _ -> },
        )

        controller.start(asr)
        controller.onAsrStatusChanged(ASRStatus.Listening)
        asr.emitTranscript("raw words kept")
        controller.onAsrStatusChanged(ASRStatus.Idle)
        advanceUntilIdle()

        assertEquals("raw words kept", text)
        assertEquals(SmartDictationPhase.Idle, controller.state.value.phase)
        assertNotNull(controller.state.value.toast)
        assertTrue(controller.state.value.toast!!.isWarning)
    }

    @Test
    fun `hybrid polish cancel during polishing keeps raw transcript`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var text = ""
        val asr = FakeAsrBridge()
        val deferred = CompletableDeferred<String>()
        val llm = FakeLlmClient { deferred.await() }
        val settings = Settings(
            enableSmartDictation = true,
            providers = listOf(claudeProvider),
            fastModelId = claudeModel.id,
        )
        val controller = SmartDictationController(
            scope = this,
            getSettings = { settings },
            getConversation = { defaultConversation },
            getAssistant = { defaultAssistant },
            getText = { text },
            setText = { newText, _ -> text = newText },
            directAudioCapture = FakeDirectAudioCapture(null),
            llmClient = llm,
            resolveString = { "warn" },
            ioDispatcher = dispatcher,
        )

        controller.start(asr)
        controller.onAsrStatusChanged(ASRStatus.Listening)
        asr.emitTranscript("raw kept on cancel")
        controller.onAsrStatusChanged(ASRStatus.Idle)
        assertEquals(SmartDictationPhase.Polishing, controller.state.value.phase)

        controller.cancel()
        deferred.complete("Ignored polish")
        advanceUntilIdle()

        assertEquals("raw kept on cancel", text)
        assertEquals(SmartDictationPhase.Idle, controller.state.value.phase)
    }

    @Test
    fun `hybrid polish cancel during ASR does not polish and restores base text`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var text = "Base"
        val asr = FakeAsrBridge()
        val llm = FakeLlmClient { "Should not run" }
        val settings = Settings(
            enableSmartDictation = true,
            providers = listOf(claudeProvider),
            fastModelId = claudeModel.id,
        )
        val controller = SmartDictationController(
            scope = this,
            getSettings = { settings },
            getConversation = { defaultConversation },
            getAssistant = { defaultAssistant },
            getText = { text },
            setText = { newText, _ -> text = newText },
            directAudioCapture = FakeDirectAudioCapture(null),
            llmClient = llm,
            resolveString = { "warn" },
            ioDispatcher = dispatcher,
        )

        controller.start(asr)
        controller.onAsrStatusChanged(ASRStatus.Listening)
        asr.emitTranscript("partial")
        controller.cancel()
        controller.onAsrStatusChanged(ASRStatus.Idle)
        advanceUntilIdle()

        assertEquals(1, asr.cancelCalls)
        assertEquals("Base", text)
        assertEquals(0, llm.callCount)
        assertEquals(SmartDictationPhase.Idle, controller.state.value.phase)
    }

    // --- Fakes ---

    private class FakeAsrBridge(
        override val isAvailable: Boolean = true,
    ) : SmartDictationAsrBridge {
        private var callback: ((String) -> Unit)? = null
        var stopCalls = 0
        var cancelCalls = 0

        override fun start(onTranscriptChange: (String) -> Unit) {
            callback = onTranscriptChange
        }

        fun emitTranscript(text: String) {
            callback?.invoke(text)
        }

        override fun stop() {
            stopCalls++
        }

        override fun cancel() {
            cancelCalls++
        }
    }

    private class FakeDirectAudioCapture(
        private val wavToReturn: ByteArray?,
    ) : DirectAudioCapture {
        var cancelCalls = 0

        override fun start(
            onAmplitude: (Float) -> Unit,
            onMaxDurationReached: () -> Unit,
            onError: (Throwable) -> Unit,
        ): Boolean = true

        override fun stop(): ByteArray? = wavToReturn

        override fun cancel() {
            cancelCalls++
        }

        override fun release() {
            cancel()
        }
    }

    private class FakeLlmClient(
        private val handler: suspend () -> String,
    ) : SmartDictationLlmClient {
        var callCount = 0
        var lastUserMessage: UIMessage? = null

        override suspend fun generate(
            provider: ProviderSetting,
            model: Model,
            systemPrompt: String,
            userMessage: UIMessage,
            assistantId: Uuid,
            conversationId: Uuid,
        ): String {
            callCount++
            lastUserMessage = userMessage
            return handler()
        }
    }
}
