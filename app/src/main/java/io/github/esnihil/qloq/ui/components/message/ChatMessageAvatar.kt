package io.github.esnihil.qloq.ui.components.message

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.esnihil.qloq.ai.core.MessageRole
import io.github.esnihil.qloq.ai.provider.Model
import io.github.esnihil.qloq.ai.ui.UIMessage
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.data.datastore.findProvider
import io.github.esnihil.qloq.data.model.Assistant
import io.github.esnihil.qloq.data.model.Avatar
import io.github.esnihil.qloq.ui.components.ui.AutoAIIcon
import io.github.esnihil.qloq.ui.components.ui.resolveModelIconName
import io.github.esnihil.qloq.ui.context.LocalSettings

private val UPPERCASE_MODEL_TOKENS = setOf("gpt", "ai", "llm", "vl", "tts", "asr", "oss", "xl")
private val PARAM_SIZE_REGEX = Regex("""^a?\d+(?:\.\d+)?[bmkt]$""")

internal fun cleanModelDisplayName(model: Model?): String {
    val raw = model?.displayName?.ifBlank { model.modelId } ?: model?.modelId ?: return ""
    val withoutOrg = raw.substringAfterLast('/')
    val withoutTag = withoutOrg.substringBefore(':').trim()
    if (withoutTag.isBlank()) return raw

    val hasSpaces = withoutTag.any { it.isWhitespace() }
    val hasUppercase = withoutTag.any { it.isUpperCase() }
    val separatorCount = withoutTag.count { it == '-' || it == '_' }
    if (hasSpaces || (hasUppercase && separatorCount < 2)) {
        return withoutTag
    }

    return withoutTag
        .split('-', '_')
        .filter { it.isNotBlank() }
        .joinToString(" ") { formatModelSlugToken(it) }
        .ifBlank { withoutTag }
}

private fun formatModelSlugToken(token: String): String {
    val lower = token.lowercase()
    return when {
        lower in UPPERCASE_MODEL_TOKENS -> lower.uppercase()
        PARAM_SIZE_REGEX.matches(lower) -> lower.uppercase()
        token.any { it.isUpperCase() } -> token
        else -> lower.replaceFirstChar { it.titlecase() }
    }
}

@Composable
fun ChatMessageUserAvatar(
    message: UIMessage,
    avatar: Avatar,
    nickname: String,
    modifier: Modifier = Modifier,
) {
    // Intentionally hidden in the minimal editorial stream
}

@Composable
fun ChatMessageAssistantAvatar(
    message: UIMessage,
    loading: Boolean,
    model: Model?,
    assistant: Assistant?,
    modifier: Modifier = Modifier,
) {
    if (message.role != MessageRole.ASSISTANT) return

    val settings = LocalSettings.current
    val displaySetting = settings.displaySetting
    val useAssistantAvatar = assistant?.useAssistantAvatar == true
    val headerLabel = when {
        useAssistantAvatar -> assistant.name.ifEmpty { stringResource(R.string.assistant_page_default_assistant) }
        model != null -> cleanModelDisplayName(model)
        else -> ""
    }
    val providerName = remember(model, settings.providers) {
        model?.findProvider(settings.providers)?.name
    }
    val iconName = remember(model, providerName, useAssistantAvatar, assistant?.name) {
        when {
            model != null -> resolveModelIconName(model = model, providerName = providerName)
            useAssistantAvatar && assistant.name.isNotBlank() -> assistant.name
            else -> null
        }
    }
    val showIcon = displaySetting.showModelIcon && iconName != null
    val showLabel = displaySetting.showModelName && headerLabel.isNotBlank()
    if (!showIcon && !showLabel && !loading) return

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        if (showIcon) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                AutoAIIcon(
                    name = iconName,
                    modifier = Modifier.size(16.dp),
                    color = Color.Transparent,
                    iconPadding = 0.dp,
                )
            }
        }
        if (showLabel) {
            Text(
                text = headerLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (loading) {
            val infiniteTransition = rememberInfiniteTransition(label = "assistant_streaming_dot")
            val dotAlpha by infiniteTransition.animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 700, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "assistant_streaming_dot_alpha",
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = dotAlpha),
                        shape = CircleShape,
                    ),
            )
        }
    }
}
