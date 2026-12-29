package io.github.esnihil.qloq.qloq.discovery

import io.github.esnihil.qloq.ai.provider.BuiltInTools
import io.github.esnihil.qloq.ai.provider.Model
import io.github.esnihil.qloq.data.ai.tools.local.LocalToolOption
import io.github.esnihil.qloq.data.datastore.LEARNING_MODE_INJECTION_ID
import io.github.esnihil.qloq.data.model.Assistant
import kotlin.uuid.Uuid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveToolsCounterTest {
    @Test
    fun `time info alone counts as zero`() {
        val assistant = Assistant(localTools = listOf(LocalToolOption.TimeInfo))

        val count = ActiveToolsCounter.count(
            assistant = assistant,
            chatModel = null,
            phoneUseSupported = true,
        )

        assertEquals(0, count)
    }

    @Test
    fun `web search counts once whether local or built-in or both`() {
        val searchModel = Model(
            modelId = "gpt-5",
            displayName = "GPT-5",
            tools = setOf(BuiltInTools.Search),
        )
        val localOnly = Assistant(enableWebSearch = true, localTools = emptyList())
        val builtInOnly = Assistant(enableWebSearch = false, localTools = emptyList())
        val both = Assistant(enableWebSearch = true, localTools = emptyList())

        assertEquals(1, ActiveToolsCounter.count(localOnly, chatModel = null, phoneUseSupported = true))
        assertEquals(1, ActiveToolsCounter.count(builtInOnly, chatModel = searchModel, phoneUseSupported = true))
        assertEquals(1, ActiveToolsCounter.count(both, chatModel = searchModel, phoneUseSupported = true))
        assertTrue(ActiveToolsCounter.isWebSearchActive(localOnly, null))
        assertTrue(ActiveToolsCounter.isWebSearchActive(builtInOnly, searchModel))
        assertFalse(ActiveToolsCounter.isWebSearchActive(builtInOnly, null))
    }

    @Test
    fun `local tools mcp workspace and learning mode all increment accurately`() {
        val assistant = Assistant(
            enableWebSearch = true,
            localTools = listOf(
                LocalToolOption.TimeInfo,
                LocalToolOption.Calendar,
                LocalToolOption.ScreenTime,
                LocalToolOption.Clipboard,
                LocalToolOption.JavascriptEngine,
                LocalToolOption.ChartDisplay,
                LocalToolOption.PhoneUse,
                LocalToolOption.Calendar, // duplicate ignored
            ),
            mcpServers = setOf(Uuid.random(), Uuid.random()),
            workspaceId = Uuid.random(),
            modeInjectionIds = setOf(LEARNING_MODE_INJECTION_ID),
        )

        // 1 (search) + 6 (local tools excl. TimeInfo, deduped) + 2 (MCP) + 1 (workspace) + 1 (learning mode) = 11
        val count = ActiveToolsCounter.count(
            assistant = assistant,
            chatModel = null,
            phoneUseSupported = true,
        )

        assertEquals(11, count)
        assertTrue(ActiveToolsCounter.isLearningModeEnabled(assistant))
    }

    @Test
    fun `phone use is excluded from count when unsupported`() {
        val assistant = Assistant(
            localTools = listOf(
                LocalToolOption.TimeInfo,
                LocalToolOption.PhoneUse,
                LocalToolOption.Calendar,
            )
        )

        assertEquals(2, ActiveToolsCounter.count(assistant, chatModel = null, phoneUseSupported = true))
        assertEquals(1, ActiveToolsCounter.count(assistant, chatModel = null, phoneUseSupported = false))
    }

    @Test
    fun `unrelated mode injection does not increment learning mode count`() {
        val assistant = Assistant(
            localTools = emptyList(),
            modeInjectionIds = setOf(Uuid.random()),
        )

        assertEquals(0, ActiveToolsCounter.count(assistant, chatModel = null, phoneUseSupported = true))
        assertFalse(ActiveToolsCounter.isLearningModeEnabled(assistant))
    }
}
