package io.github.esnihil.qloq.qloq.discovery

import io.github.esnihil.qloq.ai.provider.BuiltInTools
import io.github.esnihil.qloq.ai.provider.Model
import io.github.esnihil.qloq.data.ai.tools.local.LocalToolOption
import io.github.esnihil.qloq.data.datastore.LEARNING_MODE_INJECTION_ID
import io.github.esnihil.qloq.data.model.Assistant

/**
 * Pure helper counting active capabilities for an assistant configuration.
 *
 * Counts:
 * - +1 if Web Search is active (local assistant toggle or model built-in Search tool)
 * - +N for each distinct active [LocalToolOption], excluding [LocalToolOption.TimeInfo]
 *   and excluding [LocalToolOption.PhoneUse] when [phoneUseSupported] is false
 * - +N for each selected MCP server ID
 * - +1 if a workspace is bound
 * - +1 if Learning Mode is enabled in [Assistant.modeInjectionIds]
 */
object ActiveToolsCounter {
    fun count(
        assistant: Assistant,
        chatModel: Model?,
        phoneUseSupported: Boolean,
    ): Int {
        var total = 0

        val webSearchActive = assistant.enableWebSearch ||
            chatModel?.tools?.contains(BuiltInTools.Search) == true
        if (webSearchActive) {
            total += 1
        }

        val activeLocalTools = assistant.localTools
            .asSequence()
            .filter { it != LocalToolOption.TimeInfo }
            .filter { phoneUseSupported || it != LocalToolOption.PhoneUse }
            .distinct()
            .count()
        total += activeLocalTools

        total += assistant.mcpServers.size

        if (assistant.workspaceId != null) {
            total += 1
        }

        if (LEARNING_MODE_INJECTION_ID in assistant.modeInjectionIds) {
            total += 1
        }

        return total
    }

    fun isWebSearchActive(assistant: Assistant, chatModel: Model?): Boolean =
        assistant.enableWebSearch || chatModel?.tools?.contains(BuiltInTools.Search) == true

    fun isLearningModeEnabled(assistant: Assistant): Boolean =
        LEARNING_MODE_INJECTION_ID in assistant.modeInjectionIds
}
