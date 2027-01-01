package io.github.esnihil.qloq.ui.hooks

import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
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

internal sealed interface ImeBottomLockAction {
    data object None : ImeBottomLockAction
    data class DispatchDelta(val delta: Float) : ImeBottomLockAction
    data class ScrollToBottom(val itemIndex: Int) : ImeBottomLockAction
}

internal data class ImeLayoutSnapshot(
    val totalItemsCount: Int,
    val lastVisibleIndex: Int?,
    val lastVisibleEndOffset: Int?,
    val viewportEndOffset: Int,
    val afterContentPadding: Int,
    val canScrollForward: Boolean,
)

internal class ImeBottomLockState(
    private val canScroll: (delta: Int) -> Boolean,
    private val onLockStart: () -> Unit,
) {
    private var lastRawImeBottom = 0
    private var lastAfterContentPadding: Int? = null
    private var wasNearBottomBeforeIme = false
    private var lockedToBottom = false

    fun onManualDragStart() {
        if (lastRawImeBottom > 0) {
            lockedToBottom = false
        }
    }

    fun sync(
        rawImeBottom: Int,
        snapshot: ImeLayoutSnapshot,
        nearBottomThresholdPx: Int,
    ): ImeBottomLockAction {
        val afterContentPadding = snapshot.afterContentPadding
        val prevImeBottom = lastRawImeBottom
        val prevAfterPadding = lastAfterContentPadding ?: afterContentPadding

        lastRawImeBottom = rawImeBottom
        lastAfterContentPadding = afterContentPadding

        if (prevImeBottom == 0 && rawImeBottom == 0) {
            wasNearBottomBeforeIme = isNearBottom(snapshot, nearBottomThresholdPx)
            lockedToBottom = false
            return ImeBottomLockAction.None
        }

        if (prevImeBottom == 0 && rawImeBottom > 0) {
            lockedToBottom = wasNearBottomBeforeIme
            if (lockedToBottom) {
                onLockStart()
            }
        }

        if (rawImeBottom == 0) {
            lockedToBottom = false
            wasNearBottomBeforeIme = isNearBottom(snapshot, nearBottomThresholdPx)
            return ImeBottomLockAction.None
        }

        if (lockedToBottom && afterContentPadding > prevAfterPadding) {
            val paddingDelta = afterContentPadding - prevAfterPadding
            if (canScroll(paddingDelta) && snapshot.canScrollForward) {
                val totalItemsCount = snapshot.totalItemsCount
                if (totalItemsCount > 0) {
                    val lastVisibleIndex = snapshot.lastVisibleIndex
                    val lastVisibleEndOffset = snapshot.lastVisibleEndOffset
                    if (lastVisibleIndex == totalItemsCount - 1 && lastVisibleEndOffset != null) {
                        val viewportBottom = snapshot.viewportEndOffset - afterContentPadding
                        val gap = lastVisibleEndOffset - viewportBottom
                        if (gap > 0) {
                            return ImeBottomLockAction.DispatchDelta(gap.toFloat())
                        }
                    } else {
                        return ImeBottomLockAction.ScrollToBottom(itemIndex = totalItemsCount - 1)
                    }
                }
            }
        }
        return ImeBottomLockAction.None
    }

    private fun isNearBottom(snapshot: ImeLayoutSnapshot, thresholdPx: Int): Boolean {
        val totalItemsCount = snapshot.totalItemsCount
        if (totalItemsCount == 0) return false
        if (!snapshot.canScrollForward) return true
        if (snapshot.lastVisibleIndex != totalItemsCount - 1) return false
        val lastVisibleEndOffset = snapshot.lastVisibleEndOffset ?: return false
        val viewportBottom = snapshot.viewportEndOffset - snapshot.afterContentPadding
        return lastVisibleEndOffset - viewportBottom <= thresholdPx
    }
}

@Stable
class ImeBottomLockController internal constructor(
    private val lazyListState: LazyListState,
    private val ime: WindowInsets,
    private val getDensity: () -> Density,
    private val canScroll: (delta: Int) -> Boolean,
    private val onLockStart: () -> Unit,
) {
    private val state = ImeBottomLockState(
        canScroll = canScroll,
        onLockStart = onLockStart,
    )

    internal fun onManualDragStart() {
        state.onManualDragStart()
    }

    fun syncToBottomIfLocked() {
        val density = getDensity()
        val layoutInfo = lazyListState.layoutInfo
        val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()
        val action = state.sync(
            rawImeBottom = ime.getBottom(density),
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = layoutInfo.totalItemsCount,
                lastVisibleIndex = lastVisible?.index,
                lastVisibleEndOffset = lastVisible?.let { it.offset + it.size },
                viewportEndOffset = layoutInfo.viewportEndOffset,
                afterContentPadding = layoutInfo.afterContentPadding,
                canScrollForward = lazyListState.canScrollForward,
            ),
            nearBottomThresholdPx = with(density) { NearBottomThreshold.roundToPx() },
        )
        when (action) {
            ImeBottomLockAction.None -> Unit
            is ImeBottomLockAction.DispatchDelta -> lazyListState.dispatchRawDelta(action.delta)
            is ImeBottomLockAction.ScrollToBottom -> {
                lazyListState.requestScrollToItem(index = action.itemIndex, scrollOffset = 0)
            }
        }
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
