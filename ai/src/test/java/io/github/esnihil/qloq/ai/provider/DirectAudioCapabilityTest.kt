package io.github.esnihil.qloq.ai.provider

import io.github.esnihil.qloq.ai.ui.UIMessagePart
import io.github.esnihil.qloq.ai.util.audioFormatFromMime
import io.github.esnihil.qloq.ai.util.json
import io.github.esnihil.qloq.ai.util.resolveAudioMimeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectAudioCapabilityTest {

    @Test
    fun `google gemini models support direct audio while specialized models are excluded`() {
        val google = ProviderSetting.Google()

        assertTrue(supportsDirectAudioInput(google, Model(modelId = "gemini-2.0-flash")))
        assertTrue(supportsDirectAudioInput(google, Model(modelId = "gemini-2.5-pro")))
        assertTrue(supportsDirectAudioInput(google, Model(modelId = "gemini-3-flash-preview")))
        assertTrue(supportsDirectAudioInput(google, Model(modelId = "gemini-4-pro")))
        assertTrue(
            supportsDirectAudioInput(
                google,
                Model(modelId = "custom-audio", inputModalities = listOf(Modality.TEXT, Modality.AUDIO))
            )
        )

        assertFalse(supportsDirectAudioInput(google, Model(modelId = "gemini-embedding-001")))
        assertFalse(supportsDirectAudioInput(google, Model(modelId = "imagen-3.0-generate-002")))
        assertFalse(supportsDirectAudioInput(google, Model(modelId = "veo-2.0-generate-001")))
        assertFalse(supportsDirectAudioInput(google, Model(modelId = "gemini-2.5-flash-preview-tts")))
        assertFalse(supportsDirectAudioInput(google, Model(modelId = "text-only-custom")))
    }

    @Test
    fun `openai chat completions supports known audio models and rejects response api`() {
        val chatCompletions = ProviderSetting.OpenAI(useResponseApi = false)
        val responsesApi = ProviderSetting.OpenAI(useResponseApi = true)

        assertTrue(supportsDirectAudioInput(chatCompletions, Model(modelId = "gpt-4o-audio-preview")))
        assertTrue(supportsDirectAudioInput(chatCompletions, Model(modelId = "gpt-4o-mini-audio-preview")))
        assertTrue(supportsDirectAudioInput(chatCompletions, Model(modelId = "gpt-audio")))
        assertTrue(supportsDirectAudioInput(chatCompletions, Model(modelId = "google/gemini-2.5-flash")))
        assertTrue(supportsDirectAudioInput(chatCompletions, Model(modelId = "google/gemini-3-pro-preview")))
        assertTrue(supportsDirectAudioInput(chatCompletions, Model(modelId = "mistralai/voxtral-small-24b")))
        assertTrue(supportsDirectAudioInput(chatCompletions, Model(modelId = "qwen/qwen2.5-omni-7b")))
        assertTrue(supportsDirectAudioInput(chatCompletions, Model(modelId = "xiaomi/mimo-v2-omni")))
        assertTrue(
            supportsDirectAudioInput(
                chatCompletions,
                Model(modelId = "custom/audio-model", inputModalities = listOf(Modality.TEXT, Modality.AUDIO))
            )
        )

        // Response API is rejected even for audio-capable models or explicit AUDIO modality
        assertFalse(supportsDirectAudioInput(responsesApi, Model(modelId = "gpt-4o-audio-preview")))
        assertFalse(
            supportsDirectAudioInput(
                responsesApi,
                Model(modelId = "custom/audio-model", inputModalities = listOf(Modality.TEXT, Modality.AUDIO))
            )
        )

        // Ambiguous text-only OpenRouter / OpenAI models stay false
        assertFalse(supportsDirectAudioInput(chatCompletions, Model(modelId = "anthropic/claude-sonnet-4.5")))
        assertFalse(supportsDirectAudioInput(chatCompletions, Model(modelId = "deepseek/deepseek-chat")))
        assertFalse(supportsDirectAudioInput(chatCompletions, Model(modelId = "openai/gpt-4.1")))
        assertFalse(supportsDirectAudioInput(chatCompletions, Model(modelId = "openai/gpt-5")))
        assertFalse(supportsDirectAudioInput(chatCompletions, Model(modelId = "meta-llama/llama-3.3-70b-instruct")))

        // Non-chat / incompatible audio endpoints are excluded
        assertFalse(supportsDirectAudioInput(chatCompletions, Model(modelId = "whisper-1")))
        assertFalse(supportsDirectAudioInput(chatCompletions, Model(modelId = "gpt-4o-transcribe")))
        assertFalse(supportsDirectAudioInput(chatCompletions, Model(modelId = "gpt-4o-realtime-preview")))
        assertFalse(supportsDirectAudioInput(chatCompletions, Model(modelId = "gpt-4o-mini-tts")))
        assertFalse(supportsDirectAudioInput(chatCompletions, Model(modelId = "text-embedding-3-large")))
        assertFalse(supportsDirectAudioInput(chatCompletions, Model(modelId = "imagen-3")))
        assertFalse(supportsDirectAudioInput(chatCompletions, Model(modelId = "veo-2")))
    }

    @Test
    fun `claude grok and chatgpt always return false even with audio modality`() {
        val audioModel = Model(
            modelId = "gemini-2.5-flash",
            inputModalities = listOf(Modality.TEXT, Modality.AUDIO)
        )

        assertFalse(supportsDirectAudioInput(ProviderSetting.Claude(), audioModel))
        assertFalse(supportsDirectAudioInput(ProviderSetting.Grok(), audioModel))
        assertFalse(supportsDirectAudioInput(ProviderSetting.ChatGPT(), audioModel))
    }

    @Test
    fun `resolveAudioMimeType checks explicit mime then data url then extension then default`() {
        assertEquals("audio/flac", resolveAudioMimeType("file:///tmp/a.wav", explicitMime = "audio/flac"))
        assertEquals("audio/wav", resolveAudioMimeType("data:audio/wav;base64,AAAA"))
        assertEquals("audio/wav", resolveAudioMimeType("file:///tmp/clip.wav?foo=1"))
        assertEquals("audio/mp4", resolveAudioMimeType("file:///tmp/clip.m4a"))
        assertEquals("audio/mp4", resolveAudioMimeType("file:///tmp/clip.mp4"))
        assertEquals("audio/ogg", resolveAudioMimeType("file:///tmp/clip.ogg"))
        assertEquals("audio/ogg", resolveAudioMimeType("file:///tmp/clip.oga"))
        assertEquals("audio/webm", resolveAudioMimeType("file:///tmp/clip.webm"))
        assertEquals("audio/flac", resolveAudioMimeType("file:///tmp/clip.flac"))
        assertEquals("audio/mp3", resolveAudioMimeType("file:///tmp/clip.mp3"))
        assertEquals("audio/mp3", resolveAudioMimeType("file:///tmp/clip.unknown"))

        assertEquals("wav", audioFormatFromMime("audio/wav"))
        assertEquals("mp3", audioFormatFromMime("audio/mpeg"))
        assertEquals("mp3", audioFormatFromMime("audio/mp3"))
        assertEquals("mp4", audioFormatFromMime("audio/mp4"))
    }

    @Test
    fun `UIMessagePart Audio deserializes legacy json without mime field`() {
        val decoded = json.decodeFromString<UIMessagePart>("""{"type":"audio","url":"file:///tmp/a.mp3"}""")
        assertTrue(decoded is UIMessagePart.Audio)
        val audio = decoded as UIMessagePart.Audio
        assertEquals("file:///tmp/a.mp3", audio.url)
        assertNull(audio.mime)
    }
}
