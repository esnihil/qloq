package io.github.esnihil.qloq.ai.provider.providers.openai

import kotlinx.coroutines.flow.Flow
import io.github.esnihil.qloq.ai.provider.ProviderSetting
import io.github.esnihil.qloq.ai.provider.TextGenerationResult
import io.github.esnihil.qloq.ai.provider.TextGenerationParams
import io.github.esnihil.qloq.ai.ui.StreamChunk
import io.github.esnihil.qloq.ai.ui.UIMessage

interface OpenAIImpl {
    suspend fun generateText(
        providerSetting: ProviderSetting.OpenAI,
        messages: List<UIMessage>,
        params: TextGenerationParams,
    ): TextGenerationResult

    suspend fun streamText(
        providerSetting: ProviderSetting.OpenAI,
        messages: List<UIMessage>,
        params: TextGenerationParams,
    ): Flow<StreamChunk>
}
