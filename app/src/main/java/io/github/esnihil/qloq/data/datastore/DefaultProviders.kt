package io.github.esnihil.qloq.data.datastore

import io.github.esnihil.qloq.ai.provider.ProviderSetting
import io.github.esnihil.qloq.ai.provider.QuotaQuery
import kotlin.uuid.Uuid

val DEFAULT_AUTO_MODEL_ID = Uuid.parse("b7055fb4-39f9-4042-a88a-0d80ed76cf08")

/** Built-in DeepSeek provider referenced by the Quick Start migration tab. */
val DEEPSEEK_PROVIDER_ID = Uuid.parse("f099ad5b-ef03-446d-8e78-7e36787f780b")

val DEFAULT_PROVIDERS = listOf(
    ProviderSetting.OpenAI(
        id = Uuid.parse("1eeea727-9ee5-4cae-93e6-6fb01a4d051e"),
        name = "OpenAI",
        baseUrl = "https://api.openai.com/v1",
        apiKey = "",
        builtIn = true
    ),
    ProviderSetting.Claude(
        id = Uuid.parse("c9e4e2a1-7b3d-4a8e-9c1f-2b3d4e5f6a70"),
        name = "Anthropic Claude",
        baseUrl = "https://api.anthropic.com/v1",
        apiKey = "",
        enabled = true,
        builtIn = true
    ),
    ProviderSetting.Google(
        id = Uuid.parse("6ab18148-c138-4394-a46f-1cd8c8ceaa6d"),
        name = "Google Gemini",
        apiKey = "",
        enabled = true,
        builtIn = true
    ),
    ProviderSetting.OpenAI(
        id = Uuid.parse("d5734028-d39b-4d41-9841-fd648d65440e"),
        name = "OpenRouter",
        baseUrl = "https://openrouter.ai/api/v1",
        apiKey = "",
        builtIn = true,
        quotaQuery = QuotaQuery(
            enabled = true,
            url = "{{baseUrl}}/credits",
            resultPath = "data.total_credits - data.total_usage",
        )
    ),
    ProviderSetting.OpenAI(
        id = DEEPSEEK_PROVIDER_ID,
        name = "DeepSeek",
        baseUrl = "https://api.deepseek.com/v1",
        apiKey = "",
        builtIn = true,
        quotaQuery = QuotaQuery(
            enabled = true,
            url = "{{baseUrl}}/user/balance",
            resultPath = "balance_infos[0].total_balance"
        )
    ),
    ProviderSetting.OpenAI(
        id = Uuid.parse("ff3cde7e-0f65-43d7-8fb2-6475c99f5990"),
        name = "xAI",
        baseUrl = "https://api.x.ai/v1",
        apiKey = "",
        enabled = true,
        builtIn = true,
        useResponseApi = true,
    ),
    ProviderSetting.OpenAI(
        id = Uuid.parse("c9e4e2a1-7b3d-4a8e-9c1f-2b3d4e5f6a71"),
        name = "Groq",
        baseUrl = "https://api.groq.com/openai/v1",
        apiKey = "",
        enabled = true,
        builtIn = true
    ),
    ProviderSetting.OpenAI(
        id = Uuid.parse("c9e4e2a1-7b3d-4a8e-9c1f-2b3d4e5f6a72"),
        name = "Mistral",
        baseUrl = "https://api.mistral.ai/v1",
        apiKey = "",
        enabled = true,
        builtIn = true
    ),
    ProviderSetting.OpenAI(
        id = Uuid.parse("c9e4e2a1-7b3d-4a8e-9c1f-2b3d4e5f6a73"),
        name = "Ollama",
        baseUrl = "http://localhost:11434/v1",
        apiKey = "",
        enabled = true,
        builtIn = true
    ),
)
