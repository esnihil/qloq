package io.github.esnihil.qloq.ui.hooks

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Composable
fun rememberAvatarShape(loading: Boolean): Shape = CircleShape

fun Modifier.avatarLoadingRing(
    loading: Boolean,
    shape: Shape = CircleShape,
): Modifier = if (!loading) {
    this
} else {
    composed {
        val infiniteTransition = rememberInfiniteTransition(label = "avatar_loading_ring")
        val alpha by infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "avatar_loading_ring_alpha",
        )
        border(
            width = 1.5.dp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
            shape = shape,
        )
    }
}
