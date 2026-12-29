package io.github.esnihil.qloq.qloq.design

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import io.github.esnihil.qloq.ui.theme.presets.QloqThemePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QloqTokensTest {
    @Test
    fun `standard dark tokens enforce calm charcoal tonal ladder`() {
        val tokens = qloqDarkTokens(amoled = false)

        assertTrue(tokens.isDark)
        assertEquals(Color(0xFF0E0E10), tokens.canvas)
        assertEquals(Color(0xFF151518), tokens.surfaceLayer1)
        assertEquals(Color(0xFF1F1F23), tokens.surfaceLayer2)
        assertEquals(Color(0xFF29292E), tokens.surfaceLayer3)
        assertEquals(Color(0xFFECECEC), tokens.textPrimary)
        assertEquals(Color(0xFF9A9AA3), tokens.textSecondary)
        assertEquals(Color(0xFF6B6B73), tokens.textMuted)
        assertEquals(Color(0xFFECECEC), tokens.activeAccent)
        assertEquals(Color(0xFF0E0E10), tokens.onActiveAccent)
        assertEquals(Color(0xFF29292E), tokens.activeAccentSubtle)
    }

    @Test
    fun `amoled dark tokens enforce true-black OLED tonal ladder`() {
        val tokens = qloqDarkTokens(amoled = true)

        assertTrue(tokens.isDark)
        assertEquals(Color(0xFF000000), tokens.canvas)
        assertEquals(Color(0xFF121214), tokens.surfaceLayer1)
        assertEquals(Color(0xFF1E1E21), tokens.surfaceLayer2)
        assertEquals(Color(0xFF28282C), tokens.surfaceLayer3)
        assertEquals(Color(0xFFECECEC), tokens.textPrimary)
        assertEquals(Color(0xFF9A9AA3), tokens.textSecondary)
        assertEquals(Color(0xFF6B6B73), tokens.textMuted)
        assertEquals(Color(0xFFECECEC), tokens.activeAccent)
        assertEquals(Color(0xFF000000), tokens.onActiveAccent)
        assertEquals(Color(0xFF28282C), tokens.activeAccentSubtle)
    }

    @Test
    fun `light tokens provide soft neutral tonal counterpart`() {
        val tokens = qloqLightTokens()

        assertFalse(tokens.isDark)
        assertEquals(Color(0xFFFFFFFF), tokens.canvas)
        assertEquals(Color(0xFFF5F5F7), tokens.surfaceLayer1)
        assertEquals(Color(0xFFEBEBF0), tokens.surfaceLayer2)
        assertEquals(Color(0xFFE0E0E6), tokens.surfaceLayer3)
        assertEquals(Color(0xFF111114), tokens.textPrimary)
        assertEquals(Color(0xFF5C5C66), tokens.textSecondary)
        assertEquals(Color(0xFF8E8E98), tokens.textMuted)
        assertEquals(Color(0xFF111114), tokens.activeAccent)
        assertEquals(Color(0xFFFFFFFF), tokens.onActiveAccent)
        assertEquals(Color(0xFFE0E0E6), tokens.activeAccentSubtle)
    }

    @Test
    fun `QloqThemePreset dark scheme preserves tonal separation and accessible control contrast`() {
        val dark = QloqThemePreset.standardDark

        assertEquals(dark.background, dark.surface)
        assertEquals(Color(0xFF0E0E10), dark.background)
        assertEquals(Color(0xFF151518), dark.surfaceContainerLow)
        assertEquals(Color(0xFF1F1F23), dark.surfaceContainer)
        assertEquals(Color(0xFF29292E), dark.surfaceContainerHigh)
        assertEquals(Color(0xFF303036), dark.surfaceContainerHighest)
        assertEquals(Color(0xFF888892), dark.outline)
        assertNotEquals(dark.outline, dark.surfaceContainerHighest)
        assertNotEquals(dark.secondaryContainer, dark.surfaceContainer)
        assertEquals(Color(0xFFECECEC), dark.onBackground)
        assertEquals(Color(0xFFECECEC), dark.onSurface)
        assertEquals(Color(0xFF9A9AA3), dark.onSurfaceVariant)
    }

    @Test
    fun `QloqThemePreset light scheme preserves tonal separation and accessible control contrast`() {
        val light = QloqThemePreset.standardLight

        assertEquals(light.background, light.surface)
        assertEquals(Color(0xFFFFFFFF), light.background)
        assertEquals(Color(0xFFF5F5F7), light.surfaceContainerLow)
        assertEquals(Color(0xFFEBEBF0), light.surfaceContainer)
        assertEquals(Color(0xFFE0E0E6), light.surfaceContainerHigh)
        assertEquals(Color(0xFFD8D8E0), light.surfaceContainerHighest)
        assertEquals(Color(0xFF71717A), light.outline)
        assertNotEquals(light.outline, light.surfaceContainerHighest)
        assertNotEquals(light.secondaryContainer, light.surfaceContainer)
        assertEquals(Color(0xFF111114), light.onBackground)
        assertEquals(Color(0xFF111114), light.onSurface)
        assertEquals(Color(0xFF5C5C66), light.onSurfaceVariant)
    }

    @Test
    fun `non-qloq preset tokens derive from provided color scheme`() {
        val custom = darkColorScheme(
            background = Color(0xFF101218),
            surfaceContainerLow = Color(0xFF151821),
            surfaceContainer = Color(0xFF1A1D26),
            surfaceContainerHigh = Color(0xFF242936),
            primary = Color(0xFF8AB4F8),
            onPrimary = Color(0xFF061529),
        )

        val tokens = qloqTokensFromColorScheme(custom, isDark = true)

        assertTrue(tokens.isDark)
        assertEquals(Color(0xFF101218), tokens.canvas)
        assertEquals(Color(0xFF151821), tokens.surfaceLayer1)
        assertEquals(Color(0xFF1A1D26), tokens.surfaceLayer2)
        assertEquals(Color(0xFF242936), tokens.surfaceLayer3)
        assertEquals(Color(0xFF8AB4F8), tokens.activeAccent)
        assertEquals(Color(0xFF061529), tokens.onActiveAccent)
    }
}
