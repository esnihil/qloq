package io.github.esnihil.qloq.ui.components.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.svg.css
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.ai.provider.Model
import io.github.esnihil.qloq.ui.hooks.avatarLoadingRing
import io.github.esnihil.qloq.ui.hooks.rememberAvatarShape
import io.github.esnihil.qloq.ui.theme.LocalDarkMode
import io.github.esnihil.qloq.utils.QLOQ_MARK_ICON
import io.github.esnihil.qloq.utils.computeAIIconByName
import io.github.esnihil.qloq.utils.toCssHex

@Composable
private fun AIIcon(
    path: String,
    name: String,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    color: Color = MaterialTheme.colorScheme.secondaryContainer,
    iconPadding: Dp = 4.dp,
) {
    val contentColor = LocalContentColor.current
    val context = LocalContext.current
    val model = remember(path, contentColor, context) {
        ImageRequest.Builder(context)
            .data("file:///android_asset/icons/$path")
            .css(
                """
                svg {
                  fill: ${contentColor.toCssHex()};
                }
            """.trimIndent()
            )
            .build()
    }
    val hasContainer = color != Color.Transparent || loading
    val shape = if (hasContainer) rememberAvatarShape(loading) else RectangleShape
    Surface(
        modifier = modifier
            .size(24.dp)
            .avatarLoadingRing(loading, shape),
        shape = shape,
        color = color,
    ) {
        AsyncImage(
            model = model,
            contentDescription = name,
            modifier = Modifier.padding(iconPadding)
        )
    }
}

@Composable
private fun QloqAIIcon(
    name: String,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    color: Color = MaterialTheme.colorScheme.secondaryContainer,
    iconPadding: Dp = 4.dp,
) {
    val logoRes = if (LocalDarkMode.current) {
        R.drawable.ic_qloq_mark_dark
    } else {
        R.drawable.ic_qloq_mark_light
    }
    val hasContainer = color != Color.Transparent || loading
    val shape = if (hasContainer) rememberAvatarShape(loading) else RectangleShape
    Surface(
        modifier = modifier
            .size(24.dp)
            .avatarLoadingRing(loading, shape),
        shape = shape,
        color = color,
    ) {
        Image(
            painter = painterResource(logoRes),
            contentDescription = name,
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(LocalContentColor.current),
            modifier = Modifier.padding(iconPadding),
        )
    }
}

internal fun resolveModelIconName(model: Model, providerName: String? = null): String {
    val candidates = listOfNotNull(
        model.modelId.takeIf { it.isNotBlank() },
        model.displayName.takeIf { it.isNotBlank() },
        providerName?.takeIf { it.isNotBlank() },
    )
    return candidates.firstOrNull { computeAIIconByName(it) != null }
        ?: model.modelId.ifBlank { model.displayName.ifBlank { providerName.orEmpty() } }
}

@Composable
fun AutoAIIcon(
    name: String,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    color: Color = MaterialTheme.colorScheme.secondaryContainer,
    iconPadding: Dp = 4.dp,
) {
    val path = remember(name) { computeAIIconByName(name) } ?: run {
        TextAvatar(text = name, modifier = modifier, loading = loading, color = color)
        return
    }
    if (path == QLOQ_MARK_ICON) {
        QloqAIIcon(
            name = name,
            modifier = modifier,
            loading = loading,
            color = color,
            iconPadding = iconPadding,
        )
        return
    }
    AIIcon(
        path = path,
        name = name,
        modifier = modifier,
        loading = loading,
        color = color,
        iconPadding = iconPadding,
    )
}

@Preview
@Composable
private fun PreviewAutoAIIcon() {
    Column {
        AutoAIIcon("Test")
    }
}
