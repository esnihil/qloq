package io.github.esnihil.qloq.ui.pages.chat

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val DefaultChatBottomFeatherHeight: Dp = 28.dp

internal enum class ChatFadeEdge {
    TOP,
    BOTTOM,
}

/**
 * Lightweight solid canvas fade scrim for the default solid-background chat.
 *
 * - [ChatFadeEdge.TOP]: single smooth gradient spanning the top bar height (`0f..size.height`)
 *   with zero solid shelf below the floating capsules.
 * - [ChatFadeEdge.BOTTOM]: tight eased fade across the gap and rounded top edge of the composer,
 *   staying solid `1.00f` behind the composer body and bottom inset.
 *
 * Computes live pixel heights inside [drawBehind] on every draw frame so composer and IME height
 * changes stay aligned without stale remembered geometry or offscreen compositing overhead.
 */
internal fun Modifier.chatEdgeFadeScrim(
    edge: ChatFadeEdge,
    color: Color,
    featherHeight: Dp = DefaultChatBottomFeatherHeight,
    solidInset: Dp = 0.dp,
    alpha: Float = 1f,
): Modifier = drawBehind {
    val clampedAlpha = alpha.coerceIn(0f, 1f)
    if (clampedAlpha <= 0.001f || size.height <= 0f) return@drawBehind

    when (edge) {
        ChatFadeEdge.TOP -> {
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to color.copy(alpha = 0.92f * clampedAlpha),
                    0.32f to color.copy(alpha = 0.78f * clampedAlpha),
                    0.62f to color.copy(alpha = 0.50f * clampedAlpha),
                    0.84f to color.copy(alpha = 0.18f * clampedAlpha),
                    1.00f to Color.Transparent,
                    startY = 0f,
                    endY = size.height,
                ),
                topLeft = Offset.Zero,
                size = size,
            )
        }

        ChatFadeEdge.BOTTOM -> {
            val solidPx = solidInset.toPx().coerceIn(0f, size.height)
            val featherPx = featherHeight.toPx().coerceAtLeast(0f)
            val fadeEndY = (size.height - solidPx).coerceAtLeast(0f)
            val fadeStartY = (fadeEndY - featherPx).coerceAtLeast(0f)
            if (fadeEndY > fadeStartY) {
                drawRect(
                    brush = Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.20f to color.copy(alpha = 0.12f * clampedAlpha),
                        0.40f to color.copy(alpha = 0.38f * clampedAlpha),
                        0.60f to color.copy(alpha = 0.72f * clampedAlpha),
                        0.80f to color.copy(alpha = 0.94f * clampedAlpha),
                        1.00f to color.copy(alpha = 1.00f * clampedAlpha),
                        startY = fadeStartY,
                        endY = fadeEndY,
                    ),
                    topLeft = Offset(0f, fadeStartY),
                    size = Size(size.width, fadeEndY - fadeStartY),
                )
            }
            if (solidPx > 0f) {
                drawRect(
                    color = color.copy(alpha = 1.00f * clampedAlpha),
                    topLeft = Offset(0f, fadeEndY),
                    size = Size(size.width, size.height - fadeEndY),
                )
            }
        }
    }
}

/**
 * Offscreen `DstIn` alpha fade mask for chats with custom wallpapers or mesh gradients so
 * scrolling messages dissolve cleanly into the backdrop without painting solid bars over it.
 */
internal fun Modifier.chatListFadingEdges(
    topInset: Dp,
    bottomInset: Dp,
    featherHeight: Dp = DefaultChatBottomFeatherHeight,
    topFadeAlpha: Float,
): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        if (size.height <= 0f) return@drawWithContent

        val featherPx = featherHeight.toPx().coerceAtLeast(0f)
        val clampedTopAlpha = topFadeAlpha.coerceIn(0f, 1f)

        if (clampedTopAlpha > 0.001f) {
            val topFadeEndY = topInset.toPx().coerceIn(0f, size.height)
            if (topFadeEndY > 0f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        0.00f to Color.Black.copy(alpha = 1f - 0.92f * clampedTopAlpha),
                        0.32f to Color.Black.copy(alpha = 1f - 0.78f * clampedTopAlpha),
                        0.62f to Color.Black.copy(alpha = 1f - 0.50f * clampedTopAlpha),
                        0.84f to Color.Black.copy(alpha = 1f - 0.18f * clampedTopAlpha),
                        1.00f to Color.Black,
                        startY = 0f,
                        endY = topFadeEndY,
                    ),
                    topLeft = Offset.Zero,
                    size = Size(size.width, topFadeEndY),
                    blendMode = BlendMode.DstIn,
                )
            }
        }

        val bottomSolidPx = bottomInset.toPx().coerceIn(0f, size.height)
        val bottomFadeEndY = (size.height - bottomSolidPx).coerceAtLeast(0f)
        val bottomFadeStartY = (bottomFadeEndY - featherPx).coerceAtLeast(0f)
        if (bottomFadeEndY > bottomFadeStartY) {
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to Color.Black,
                    0.20f to Color.Black.copy(alpha = 1f - 0.12f),
                    0.40f to Color.Black.copy(alpha = 1f - 0.38f),
                    0.60f to Color.Black.copy(alpha = 1f - 0.72f),
                    0.80f to Color.Black.copy(alpha = 1f - 0.94f),
                    1.00f to Color.Transparent,
                    startY = bottomFadeStartY,
                    endY = bottomFadeEndY,
                ),
                topLeft = Offset(0f, bottomFadeStartY),
                size = Size(size.width, bottomFadeEndY - bottomFadeStartY),
                blendMode = BlendMode.DstIn,
            )
        }
        if (bottomSolidPx > 0f) {
            drawRect(
                color = Color.Transparent,
                topLeft = Offset(0f, bottomFadeEndY),
                size = Size(size.width, size.height - bottomFadeEndY),
                blendMode = BlendMode.DstIn,
            )
        }
    }
