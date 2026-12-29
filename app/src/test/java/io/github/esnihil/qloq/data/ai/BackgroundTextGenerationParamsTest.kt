package io.github.esnihil.qloq.data.ai

import kotlinx.serialization.json.JsonPrimitive
import io.github.esnihil.qloq.ai.core.ReasoningLevel
import io.github.esnihil.qloq.ai.provider.CustomBody
import io.github.esnihil.qloq.ai.provider.CustomHeader
import io.github.esnihil.qloq.ai.provider.Model
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.uuid.Uuid

class BackgroundTextGenerationParamsTest {
    @Test
    fun `background generation params include model custom request configuration`() {
        val headers = listOf(CustomHeader(name = "X-Gateway-Token", value = "test-token"))
        val bodies = listOf(CustomBody(key = "gateway_mode", value = JsonPrimitive("strict")))
        val model = Model(
            modelId = "custom-chat-model",
            customHeaders = headers,
            customBodies = bodies,
        )

        val conversationId = Uuid.random()
        val params = backgroundTextGenerationParams(model, conversationId)

        assertEquals(model, params.model)
        assertEquals(ReasoningLevel.AUTO, params.reasoningLevel)
        assertEquals(headers, params.customHeaders)
        assertEquals(bodies, params.customBody)
        assertEquals(conversationId.toString(), params.sessionId)
    }
}
