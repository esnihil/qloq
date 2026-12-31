package io.github.esnihil.qloq.ui.hooks

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

private val NearBottomThreshold = 24.dp

@Composable
fun ImeLazyListAutoScroller(
    lazyListState: LazyListState,
    // 键盘高度变化 delta 时要不要跟着滚；不滚时高度照样记下，下次按新的差值算
    canScroll: (delta: Int) -> Boolean = { true },
) {
    val ime = WindowInsets.ime
    val navigationBars = WindowInsets.navigationBars
    val localDensity = LocalDensity.current
    val currentDensity by rememberUpdatedState(localDensity)
    val currentCanScroll by rememberUpdatedState(canScroll)

    var lastEffectiveImeHeight by remember(lazyListState) { mutableIntStateOf(0) }
    var wasNearBottomBeforeIme by remember(lazyListState) { mutableStateOf(false) }
    var followCurrentImeSession by remember(lazyListState) { mutableStateOf(false) }

    LaunchedEffect(lazyListState) {
        snapshotFlow {
            val effectiveImeHeight = (ime.getBottom(currentDensity) - navigationBars.getBottom(currentDensity))
                .coerceAtLeast(0)
            if (lastEffectiveImeHeight != 0 || effectiveImeHeight != 0) {
                return@snapshotFlow null
            }
            val layoutInfo = lazyListState.layoutInfo
            val totalItemsCount = layoutInfo.totalItemsCount
            if (totalItemsCount == 0) {
                false
            } else if (!lazyListState.canScrollForward) {
                true
            } else {
                val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()
                if (lastVisible == null || lastVisible.index != totalItemsCount - 1) {
                    false
                } else {
                    val viewportBottom = layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding
                    val thresholdPx = with(currentDensity) { NearBottomThreshold.roundToPx() }
                    (lastVisible.offset + lastVisible.size) - viewportBottom <= thresholdPx
                }
            }
        }.collect { isNearBottom ->
            if (isNearBottom != null && lastEffectiveImeHeight == 0) {
                wasNearBottomBeforeIme = isNearBottom
            }
        }
    }

    LaunchedEffect(lazyListState) {
        lazyListState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start && lastEffectiveImeHeight > 0) {
                followCurrentImeSession = false
            }
        }
    }

    LaunchedEffect(lazyListState) {
        snapshotFlow {
            (ime.getBottom(currentDensity) - navigationBars.getBottom(currentDensity))
                .coerceAtLeast(0)
        }.collect { effectiveImeHeight ->
            val delta = effectiveImeHeight - lastEffectiveImeHeight
            if (lastEffectiveImeHeight == 0 && effectiveImeHeight > 0) {
                followCurrentImeSession = wasNearBottomBeforeIme
            }
            if (delta != 0 && followCurrentImeSession && currentCanScroll(delta)) {
                lazyListState.scrollBy(delta.toFloat())
            }
            lastEffectiveImeHeight = effectiveImeHeight
            if (effectiveImeHeight == 0) {
                followCurrentImeSession = false
            }
        }
    }
}
