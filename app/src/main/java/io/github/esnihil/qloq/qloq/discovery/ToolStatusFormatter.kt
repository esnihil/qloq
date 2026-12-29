package io.github.esnihil.qloq.qloq.discovery

/**
 * Formats crisp, human-readable active and completed status copy for inline tool pills.
 *
 * When [customSummary] is non-blank (e.g. a search query or shell command), it is preserved
 * so rich contextual information is never lost. Otherwise, a canonical label is returned
 * with unregistered/MCP tools falling back to `Querying MCP…` / `Queried MCP`.
 */
object ToolStatusFormatter {
    fun format(
        toolName: String,
        loading: Boolean,
        customSummary: String? = null,
    ): String {
        val trimmedSummary = customSummary?.trim()
        if (!trimmedSummary.isNullOrEmpty()) {
            return trimmedSummary
        }

        val (active, completed) = when (toolName) {
            "calendar_query" -> "Checking Calendar…" to "Checked Calendar"
            "calendar_create" -> "Updating Calendar…" to "Updated Calendar"
            "get_screen_time" -> "Checking Screen Time…" to "Checked Screen Time"
            "eval_javascript" -> "Running JavaScript…" to "Ran JavaScript"
            "chart_display" -> "Plotting Chart…" to "Plotted Chart"
            "phone_use" -> "Executing Gesture…" to "Executed Gesture"
            "search_web" -> "Searching Web…" to "Searched Web"
            "scrape_web" -> "Reading Web Page…" to "Read Web Page"
            "clipboard_tool" -> "Accessing Clipboard…" to "Accessed Clipboard"
            "get_time_info" -> "Checking Time…" to "Checked Time"
            "text_to_speech" -> "Speaking Text…" to "Spoke Text"
            "use_skill" -> "Using Skill…" to "Used Skill"
            "recent_chats" -> "Checking Recent Chats…" to "Checked Recent Chats"
            "conversation_search" -> "Searching Chats…" to "Searched Chats"
            "workspace_read_file" -> "Reading File…" to "Read File"
            "workspace_write_file" -> "Writing File…" to "Wrote File"
            "workspace_edit_file" -> "Editing File…" to "Edited File"
            "workspace_shell" -> "Running Command…" to "Ran Command"
            else -> "Querying MCP…" to "Queried MCP"
        }

        return if (loading) active else completed
    }

    /**
     * Produces a compact single-block excerpt for inline collapsible tool log panels.
     */
    fun formatExcerpt(raw: String, maxChars: Int = 280): String {
        val normalized = raw.trim()
        if (normalized.length <= maxChars) return normalized
        return normalized.take(maxChars).trimEnd() + "…"
    }
}
