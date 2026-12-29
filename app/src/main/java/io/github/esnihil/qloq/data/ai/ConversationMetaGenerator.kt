package io.github.esnihil.qloq.data.ai

import android.content.Context
import io.github.esnihil.qloq.ai.provider.Model
import io.github.esnihil.qloq.ai.provider.ProviderManager
import io.github.esnihil.qloq.ai.provider.ProviderSetting
import io.github.esnihil.qloq.ai.ui.UIMessage
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.data.datastore.Settings
import io.github.esnihil.qloq.data.datastore.findModelById
import io.github.esnihil.qloq.data.datastore.findProvider
import io.github.esnihil.qloq.data.model.Conversation
import io.github.esnihil.qloq.utils.applyPlaceholders
import java.util.Locale

/** 用快速模型生成会话的标题和聊天建议，只负责请求模型，写回会话由调用方处理 */
class ConversationMetaGenerator(
    private val context: Context,
    private val providerManager: ProviderManager,
    private val usageRecorder: UsageRecorder,
) {
    /**
     * Generates a conversation title using the configured fast model.
     *
     * When [Settings.enableAutoTitle] is false and [force] is false, returns an empty string
     * immediately without making any LLM API call (Token Saver).
     * Throws if the fast model or its provider cannot be resolved when generation runs.
     */
    suspend fun generateTitle(
        settings: Settings,
        conversation: Conversation,
        force: Boolean = false,
    ): String {
        if (!force && !settings.enableAutoTitle) return ""
        val model = settings.findModelById(settings.fastModelId)
            ?: throw IllegalStateException(context.getString(R.string.error_fast_model_not_found))
        val provider = model.findProvider(settings.providers)
            ?: throw IllegalStateException(context.getString(R.string.error_fast_model_provider_not_found))
        return generate(
            settings,
            model,
            provider,
            conversation,
            settings.titlePrompt,
            recentMessages = 4,
            UsageSource.TITLE
        )
            .trim()
    }

    /**
     * Generates follow-up suggestions using the configured fast model.
     *
     * Returns null immediately without making any LLM API call when [Settings.enableSuggestion]
     * is false (Token Saver) or when no fast model is configured.
     */
    suspend fun generateSuggestions(settings: Settings, conversation: Conversation): List<String>? {
        if (!settings.enableSuggestion) return null
        val model = settings.findModelById(settings.fastModelId) ?: return null
        val provider = model.findProvider(settings.providers) ?: return null
        return generate(
            settings,
            model,
            provider,
            conversation,
            settings.suggestionPrompt,
            recentMessages = 8,
            UsageSource.SUGGESTION,
        )
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(10)
    }

    private suspend fun generate(
        settings: Settings,
        model: Model,
        provider: ProviderSetting,
        conversation: Conversation,
        prompt: String,
        recentMessages: Int,
        source: UsageSource,
    ): String {
        val result = usageRecorder.wrap(
            providerManager.getProviderByType(provider),
            UsageTag(source, conversation.assistantId, conversation.id),
        ).generateText(
            providerSetting = provider,
            messages = listOf(
                UIMessage.user(
                    prompt.applyPlaceholders(
                        "locale" to Locale.getDefault().displayName,
                        "content" to conversation.currentMessages
                            .takeLast(recentMessages).joinToString("\n\n") { it.summaryAsText(maxLength = 500) },
                    )
                ),
            ),
            params = backgroundTextGenerationParams(model, conversation.id, settings.fastModelReasoningLevel),
        )
        return result.message.toText()
    }
}
