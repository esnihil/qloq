package io.github.esnihil.qloq.qloq.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.ui.theme.GeistSansFontFamily
import kotlinx.coroutines.launch
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Search01

/**
 * Monochrome pull-down-to-search container driven by [NestedScrollConnection].
 *
 * Pulling the inner scrollable list downward past [triggerThreshold] triggers [onSearchTriggered]
 * smoothly on release with haptic feedback and draw-phase translation.
 */
@Composable
fun PullDownToSearchBox(
    onSearchTriggered: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    triggerThreshold: Dp = 64.dp,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latestOnSearch by rememberUpdatedState(onSearchTriggered)
    val latestEnabled by rememberUpdatedState(enabled)

    val thresholdPx = with(density) { triggerThreshold.toPx() }
    val maxPullPx = thresholdPx * 1.65f
    val pullOffset = remember { Animatable(0f) }
    var crossedThreshold by remember { mutableStateOf(false) }

    val connection = remember(thresholdPx, maxPullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!latestEnabled || source != NestedScrollSource.UserInput) return Offset.Zero
                if (available.y < 0f && pullOffset.value > 0f) {
                    val consumedY = maxOf(available.y, -pullOffset.value)
                    val target = (pullOffset.value + consumedY).coerceAtLeast(0f)
                    if (target < thresholdPx) {
                        crossedThreshold = false
                    }
                    scope.launch { pullOffset.snapTo(target) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!latestEnabled || source != NestedScrollSource.UserInput) return Offset.Zero
                if (available.y > 0f) {
                    val next = (pullOffset.value + available.y * 0.52f).coerceIn(0f, maxPullPx)
                    if (next >= thresholdPx && !crossedThreshold) {
                        crossedThreshold = true
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                    } else if (next < thresholdPx) {
                        crossedThreshold = false
                    }
                    scope.launch { pullOffset.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullOffset.value <= 0f) return Velocity.Zero
                val shouldTrigger = latestEnabled && pullOffset.value >= thresholdPx
                crossedThreshold = false
                if (shouldTrigger) {
                    latestOnSearch()
                }
                scope.launch {
                    pullOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    )
                }
                return if (shouldTrigger) available else Velocity.Zero
            }
        }
    }

    val tokens = QloqTheme.tokens
    val progress = (pullOffset.value / thresholdPx).coerceIn(0f, 1f)
    val isReady = pullOffset.value >= thresholdPx

    Box(
        modifier = modifier
            .clipToBounds()
            .nestedScroll(connection),
    ) {
        if (pullOffset.value > 1f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val scale = 0.88f + (0.12f * progress)
                        alpha = progress
                        scaleX = scale
                        scaleY = scale
                        translationY = (pullOffset.value * 0.45f - with(density) { 20.dp.toPx() })
                    }
                    .padding(top = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            color = if (isReady) tokens.surfaceLayer3 else tokens.surfaceLayer2,
                            shape = CircleShape,
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = HugeIcons.Search01,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = if (isReady) tokens.textPrimary else tokens.textSecondary,
                    )
                    Text(
                        text = stringResource(
                            if (isReady) {
                                R.string.chat_page_release_to_search
                            } else {
                                R.string.chat_page_pull_to_search
                            },
                        ),
                        fontFamily = GeistSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        color = if (isReady) tokens.textPrimary else tokens.textSecondary,
                    )
                }
            }
        }

        Box(
            modifier = Modifier.graphicsLayer {
                translationY = pullOffset.value
            },
        ) {
            content()
        }
    }
}
