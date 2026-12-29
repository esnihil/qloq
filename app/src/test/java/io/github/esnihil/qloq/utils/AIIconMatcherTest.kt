package io.github.esnihil.qloq.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AIIconMatcherTest {

    @Test
    fun `thinking machines models match thinking machines icon`() {
        listOf(
            "Inkling-2-Mini",
            "thinkingmachines/inkling-2",
            "Thinking Machines",
        ).forEach { name ->
            assertEquals(name, "thinkingmachines.svg", computeAIIconByName(name))
        }
    }

    @Test
    fun `curated global provider and tool icons match expected assets`() {
        val cases = mapOf(
            "openai" to "openai.svg",
            "gpt-5" to "openai.svg",
            "claude-sonnet-4" to "claude-color.svg",
            "anthropic" to "anthropic.svg",
            "gemini-2.5-pro" to "gemini-color.svg",
            "openrouter" to "openrouter.svg",
            "deepseek-r1" to "deepseek-color.svg",
            "qwen3" to "qwen-color.svg",
            "groq" to "groq.svg",
            "elevenlabs" to "elevenlabs.svg",
            "tavily" to "tavily.png",
        )
        cases.forEach { (name, expectedIcon) ->
            assertEquals(name, expectedIcon, computeAIIconByName(name))
        }
    }

    @Test
    fun `removed provider and relay names return null`() {
        listOf(
            "302ai",
            "AiHubMix",
            "juhenext",
            "naapi",
            "ppio",
            "siliconflow",
            "sta1n",
            "tokenpony",
            "xiaolihai",
            "metaso",
            "Ling-1T",
            "Ring-1T",
            "百灵",
            "longcat",
            "aliyun",
            "bytedance",
            "doubao",
            "hunyuan",
            "internlm",
            "sensenova",
            "stepfun",
            "xiaomimimo",
            "tavern",
        ).forEach { name ->
            assertNull(name, computeAIIconByName(name))
        }
    }

    @Test
    fun `qloq and auto models match qloq mark token`() {
        listOf("qloq", "Qloq-Pro", "auto").forEach { name ->
            assertEquals(name, QLOQ_MARK_ICON, computeAIIconByName(name))
        }
    }
}
