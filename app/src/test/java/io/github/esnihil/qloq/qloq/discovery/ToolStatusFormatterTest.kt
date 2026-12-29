package io.github.esnihil.qloq.qloq.discovery

import org.junit.Assert.assertEquals
import org.junit.Test

class ToolStatusFormatterTest {
    @Test
    fun `formats active and completed labels for core capabilities`() {
        assertEquals("Checking Calendar…", ToolStatusFormatter.format("calendar_query", loading = true))
        assertEquals("Checked Calendar", ToolStatusFormatter.format("calendar_query", loading = false))

        assertEquals("Updating Calendar…", ToolStatusFormatter.format("calendar_create", loading = true))
        assertEquals("Updated Calendar", ToolStatusFormatter.format("calendar_create", loading = false))

        assertEquals("Checking Screen Time…", ToolStatusFormatter.format("get_screen_time", loading = true))
        assertEquals("Checked Screen Time", ToolStatusFormatter.format("get_screen_time", loading = false))

        assertEquals("Running JavaScript…", ToolStatusFormatter.format("eval_javascript", loading = true))
        assertEquals("Ran JavaScript", ToolStatusFormatter.format("eval_javascript", loading = false))

        assertEquals("Plotting Chart…", ToolStatusFormatter.format("chart_display", loading = true))
        assertEquals("Plotted Chart", ToolStatusFormatter.format("chart_display", loading = false))

        assertEquals("Executing Gesture…", ToolStatusFormatter.format("phone_use", loading = true))
        assertEquals("Executed Gesture", ToolStatusFormatter.format("phone_use", loading = false))

        assertEquals("Searching Web…", ToolStatusFormatter.format("search_web", loading = true))
        assertEquals("Searched Web", ToolStatusFormatter.format("search_web", loading = false))
    }

    @Test
    fun `formats unregistered and mcp tools with fallback label`() {
        assertEquals("Querying MCP…", ToolStatusFormatter.format("custom_mcp_fetch", loading = true))
        assertEquals("Queried MCP", ToolStatusFormatter.format("custom_mcp_fetch", loading = false))
    }

    @Test
    fun `preserves non-blank custom summary`() {
        assertEquals(
            "Search: kotlin compose",
            ToolStatusFormatter.format(
                toolName = "search_web",
                loading = true,
                customSummary = "  Search: kotlin compose  ",
            ),
        )
        assertEquals(
            "Searching Web…",
            ToolStatusFormatter.format(
                toolName = "search_web",
                loading = true,
                customSummary = "   ",
            ),
        )
    }

    @Test
    fun `formatExcerpt trims and truncates long payloads`() {
        assertEquals("short", ToolStatusFormatter.formatExcerpt("  short  ", maxChars = 10))
        assertEquals("abcdef…", ToolStatusFormatter.formatExcerpt("abcdefghijk", maxChars = 6))
    }
}
