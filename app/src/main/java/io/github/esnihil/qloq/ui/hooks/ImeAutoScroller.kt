package io.github.esnihil.qloq.ui.hooks

import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

private val NearBottomThreshold = 24.dp

@Stable
class ImeBottomLockController internal constructor(
    private val lazyListState: LazyListState,
    private val ime: WindowInsets,
    private val getDensity: () -> Density,
    private val canScroll: (delta: Int) -> Boolean,
    private val onLockStart: () -> Unit,
) {
    private var lastRawImeBottom = 0
    private var lastAfterContentPadding: Int? = null
    private var wasNearBottomBeforeIme = false
    private var lockedToBottom = false

    internal fun onManualDragStart() {
        if (lastRawImeBottom > 0) {
            lockedToBottom = false
        }
    }

    fun syncToBottomIfLocked() {
        val density = getDensity()
        val rawImeBottom = ime.getBottom(density)
        val layoutInfo = lazyListState.layoutInfo
        val afterContentPadding = layoutInfo.afterContentPadding
        val prevImeBottom = lastRawImeBottom
        val prevAfterPadding = lastAfterContentPadding ?: afterContentPadding

        lastRawImeBottom = rawImeBottom
        lastAfterContentPadding = afterContentPadding

        if (prevImeBottom == 0 && rawImeBottom == 0) {
            wasNearBottomBeforeIme = isNearBottom(layoutInfo, density)
            lockedToBottom = false
            return
        }

        if (prevImeBottom == 0 && rawImeBottom > 0) {
            lockedToBottom = wasNearBottomBeforeIme
            if (lockedToBottom) {
                onLockStart()
            }
        }

        if (rawImeBottom == 0) {
            lockedToBottom = false
            wasNearBottomBeforeIme = isNearBottom(layoutInfo, density)
            return
        }

        if (lockedToBottom && afterContentPadding > prevAfterPadding) {
            val paddingDelta = afterContentPadding - prevAfterPadding
            if (canScroll(paddingDelta) && lazyListState.canScrollForward) {
                val totalItemsCount = layoutInfo.totalItemsCount
                if (totalItemsCount > 0) {
                    val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()
                    if (lastVisible != null && lastVisible.index == totalItemsCount - 1) {
                        val viewportBottom = layoutInfo.viewportEndOffset - afterContentPadding
                        val gap = (lastVisible.offset + lastVisible.size) - viewportBottom
                        if (gap > 0) {
                            lazyListState.dispatchRawDelta(gap.toFloat())
                        }
                    } else {
                        lazyListState.requestScrollToItem(index = totalItemsCount - 1, scrollOffset = 0)
                    }
                }
            }
        }
    }

    private fun isNearBottom(layoutInfo: LazyListLayoutInfo, density: Density): Boolean {
        val totalItemsCount = layoutInfo.totalItemsCount
        if (totalItemsCount == 0) return false
        if (!lazyListState.canScrollForward) return true
        val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull() ?: return false
        if (lastVisible.index != totalItemsCount - 1) return false
        val viewportBottom = layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding
        val thresholdPx = with(density) { NearBottomThreshold.roundToPx() }
        return (lastVisible.offset + lastVisible.size) - viewportBottom <= thresholdPx
    }
}

@Composable
fun rememberImeBottomLockController(
    lazyListState: LazyListState,
    canScroll: (delta: Int) -> Boolean = { true },
    onLockStart: () -> Unit = {},
): ImeBottomLockController {
    val ime = WindowInsets.ime
    val localDensity = LocalDensity.current
    val currentDensity by rememberUpdatedState(localDensity)
    val currentCanScroll by rememberUpdatedState(canScroll)
    val currentOnLockStart by rememberUpdatedState(onLockStart)

    val controller = remember(lazyListState, ime) {
        ImeBottomLockController(
            lazyListState = lazyListState,
            ime = ime,
            getDensity = { currentDensity },
            canScroll = { delta -> currentCanScroll(delta) },
            onLockStart = { currentOnLockStart() },
        )
    }

    LaunchedEffect(controller, lazyListState) {
        lazyListState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                controller.onManualDragStart()
            }
        }
    }

    LaunchedEffect(controller, lazyListState, ime) {
        snapshotFlow {
            val layoutInfo = lazyListState.layoutInfo
            Triple(
                ime.getBottom(currentDensity),
                layoutInfo.afterContentPadding,
                layoutInfo.totalItemsCount,
            )
        }.collect {
            controller.syncToBottomIfLocked()
        }
    }

    return controller
}
