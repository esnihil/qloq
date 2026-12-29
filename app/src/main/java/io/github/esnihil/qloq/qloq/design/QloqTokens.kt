package io.github.esnihil.qloq.qloq.design

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.esnihil.qloq.ui.theme.GeistSansFontFamily
import io.github.esnihil.qloq.ui.theme.InstrumentSerifFontFamily
import io.github.esnihil.qloq.ui.theme.QloqWordmarkStyle

@Immutable
data class QloqTokens(
    /**
     * Layer 0: Main chat canvas / scaffold background.
     */
    val canvas: Color,
    /**
     * Layer 1: Push drawer surface, bottom sheets, primary settings cards.
     */
    val surfaceLayer1: Color,
    /**
     * Layer 2: Composer container, interactive pills, search bar, active nav row, icon buttons.
     */
    val surfaceLayer2: Color,
    /**
     * Layer 3: Raised/emphasized tonal controls (e.g. New Chat button, pressed states, modals).
     */
    val surfaceLayer3: Color,
    /**
     * Primary text and icon ink. Uses soft off-white in dark mode to avoid OLED halation.
     */
    val textPrimary: Color,
    /**
     * Secondary text and icon ink.
     */
    val textSecondary: Color,
    /**
     * Tertiary text, placeholders, and timestamps.
     */
    val textMuted: Color,
    /**
     * High-contrast restrained accent reserved strictly for compact primary icons/circles
     * (e.g. 38-40 dp Send/Stop circle, live dictation indicator). Never used for full-width banners.
     */
    val activeAccent: Color,
    val onActiveAccent: Color,
    val activeAccentSubtle: Color,
    /**
     * Editorial serif style strictly for the Qloq wordmark.
     */
    val wordmark: TextStyle,
    /**
     * Editorial serif role for greeting titles and brand display moments.
     */
    val editorialTitle: TextStyle,
    /**
     * Primary sans-serif reading style paired with editorial headings.
     */
    val body: TextStyle,
    val isDark: Boolean,
)

private val DefaultEditorialTitleStyle = TextStyle(
    fontFamily = InstrumentSerifFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 32.sp,
    lineHeight = 38.sp,
    letterSpacing = (-0.015).em,
)

private val DefaultBodyStyle = TextStyle(
    fontFamily = GeistSansFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 22.sp,
)

fun qloqDarkTokens(amoled: Boolean = false): QloqTokens = if (amoled) {
    QloqTokens(
        canvas = Color(0xFF000000),
        surfaceLayer1 = Color(0xFF121214),
        surfaceLayer2 = Color(0xFF1E1E21),
        surfaceLayer3 = Color(0xFF28282C),
        textPrimary = Color(0xFFECECEC),
        textSecondary = Color(0xFF9A9AA3),
        textMuted = Color(0xFF6B6B73),
        activeAccent = Color(0xFFECECEC),
        onActiveAccent = Color(0xFF000000),
        activeAccentSubtle = Color(0xFF28282C),
        wordmark = QloqWordmarkStyle,
        editorialTitle = DefaultEditorialTitleStyle,
        body = DefaultBodyStyle,
        isDark = true,
    )
} else {
    QloqTokens(
        canvas = Color(0xFF0E0E10),
        surfaceLayer1 = Color(0xFF151518),
        surfaceLayer2 = Color(0xFF1F1F23),
        surfaceLayer3 = Color(0xFF29292E),
        textPrimary = Color(0xFFECECEC),
        textSecondary = Color(0xFF9A9AA3),
        textMuted = Color(0xFF6B6B73),
        activeAccent = Color(0xFFECECEC),
        onActiveAccent = Color(0xFF0E0E10),
        activeAccentSubtle = Color(0xFF29292E),
        wordmark = QloqWordmarkStyle,
        editorialTitle = DefaultEditorialTitleStyle,
        body = DefaultBodyStyle,
        isDark = true,
    )
}

fun qloqLightTokens(): QloqTokens = QloqTokens(
    canvas = Color(0xFFFFFFFF),
    surfaceLayer1 = Color(0xFFF5F5F7),
    surfaceLayer2 = Color(0xFFEBEBF0),
    surfaceLayer3 = Color(0xFFE0E0E6),
    textPrimary = Color(0xFF111114),
    textSecondary = Color(0xFF5C5C66),
    textMuted = Color(0xFF8E8E98),
    activeAccent = Color(0xFF111114),
    onActiveAccent = Color(0xFFFFFFFF),
    activeAccentSubtle = Color(0xFFE0E0E6),
    wordmark = QloqWordmarkStyle,
    editorialTitle = DefaultEditorialTitleStyle,
    body = DefaultBodyStyle,
    isDark = false,
)

fun qloqTokensFromColorScheme(
    colorScheme: ColorScheme,
    isDark: Boolean,
): QloqTokens = QloqTokens(
    canvas = colorScheme.background,
    surfaceLayer1 = colorScheme.surfaceContainerLow,
    surfaceLayer2 = colorScheme.surfaceContainer,
    surfaceLayer3 = colorScheme.surfaceContainerHigh,
    textPrimary = colorScheme.onBackground,
    textSecondary = colorScheme.onSurfaceVariant,
    textMuted = colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
    activeAccent = colorScheme.primary,
    onActiveAccent = colorScheme.onPrimary,
    activeAccentSubtle = colorScheme.surfaceContainerHigh,
    wordmark = QloqWordmarkStyle,
    editorialTitle = DefaultEditorialTitleStyle,
    body = DefaultBodyStyle,
    isDark = isDark,
)

val LocalQloqTokens = compositionLocalOf { qloqLightTokens() }

object QloqTheme {
    val tokens: QloqTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalQloqTokens.current
}
