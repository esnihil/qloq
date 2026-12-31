package io.github.esnihil.qloq.data.datastore

import io.github.esnihil.qloq.asr.ASRProviderSetting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.uuid.Uuid

class SettingsAsrNormalizationTest {
    private val providerA = ASRProviderSetting.OpenAIRealtime(
        id = Uuid.parse("00000000-0000-0000-0000-000000000101"),
        name = "OpenAI Realtime",
        apiKey = "sk-test",
    )

    @Test
    fun `default settings preserve v1 behavior for meta generation and system dictation`() {
        val defaults = Settings()

        assertTrue(defaults.enableAutoTitle)
        assertTrue(defaults.enableSuggestion)
        assertNull(defaults.selectedASRProviderId)
        assertNull(defaults.getSelectedASRProvider())
    }

    @Test
    fun `null selectedASRProviderId stays null when custom providers exist`() {
        val settings = Settings(
            asrProviders = listOf(providerA),
            selectedASRProviderId = null,
        )

        val normalized = settings.normalized()

        assertNull(normalized.selectedASRProviderId)
        assertNull(normalized.getSelectedASRProvider())
    }

    @Test
    fun `valid selectedASRProviderId is preserved and resolved`() {
        val settings = Settings(
            asrProviders = listOf(providerA),
            selectedASRProviderId = providerA.id,
        )

        val normalized = settings.normalized()

        assertEquals(providerA.id, normalized.selectedASRProviderId)
        assertEquals(providerA, normalized.getSelectedASRProvider())
    }

    @Test
    fun `deleted selectedASRProviderId resets to null system dictation`() {
        val settings = Settings(
            asrProviders = listOf(providerA),
            selectedASRProviderId = Uuid.parse("00000000-0000-0000-0000-000000000999"),
        )

        val normalized = settings.normalized()

        assertNull(normalized.selectedASRProviderId)
        assertNull(normalized.getSelectedASRProvider())
    }

    @Test
    fun `deleted smartDictationModelId resets to null`() {
        val settings = Settings(
            smartDictationModelId = Uuid.parse("00000000-0000-0000-0000-000000000888"),
        )

        val normalized = settings.normalized()

        assertNull(normalized.smartDictationModelId)
    }
}
