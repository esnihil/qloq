package io.github.esnihil.qloq.ui.hooks

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph

private val AvatarMorphPolygons by lazy {
    listOf(
        MaterialShapes.Circle,
        MaterialShapes.Cookie4Sided,
        MaterialShapes.Cookie6Sided,
        MaterialShapes.Cookie9Sided,
    )
}

private val AvatarMorphs by lazy {
    List(AvatarMorphPolygons.size) { index ->
        Morph(
            start = AvatarMorphPolygons[index],
            end = AvatarMorphPolygons[(index + 1) % AvatarMorphPolygons.size],
        )
    }
}

@Composable
fun rememberAvatarShape(loading: Boolean): Shape {
    if (!loading) return CircleShape
    val infiniteTransition = rememberInfiniteTransition(label = "avatar_shape_morph")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = AvatarMorphs.size.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "avatar_shape_morph_progress",
    )
    val clamped = progress.coerceIn(0f, AvatarMorphs.size.toFloat())
    val index = clamped.toInt() % AvatarMorphs.size
    val localProgress = clamped - clamped.toInt()
    return MorphPolygonShape(AvatarMorphs[index], localProgress)
}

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
