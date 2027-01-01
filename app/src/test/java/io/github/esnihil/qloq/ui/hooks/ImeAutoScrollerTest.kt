package io.github.esnihil.qloq.ui.hooks

import org.junit.Assert.assertEquals
import org.junit.Test

class ImeAutoScrollerTest {

    private val thresholdPx = 72 // ~24dp at 3x density

    @Test
    fun `locks and dispatches exact delta when near bottom and IME opens`() {
        var lockStartCount = 0
        val receivedDeltas = mutableListOf<Int>()
        val state = ImeBottomLockState(
            canScroll = { delta ->
                receivedDeltas.add(delta)
                true
            },
            onLockStart = { lockStartCount++ },
        )

        // Baseline: IME closed, last item sits 20px below viewport bottom (within threshold)
        val idle = state.sync(
            rawImeBottom = 0,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 10,
                lastVisibleIndex = 9,
                lastVisibleEndOffset = 920,
                viewportEndOffset = 1000,
                afterContentPadding = 100,
                canScrollForward = true,
            ),
            nearBottomThresholdPx = thresholdPx,
        )
        assertEquals(ImeBottomLockAction.None, idle)
        assertEquals(0, lockStartCount)

        // IME opens and padding grows by 300px -> gap is 920 - (1000 - 400) = 320px
        val open = state.sync(
            rawImeBottom = 300,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 10,
                lastVisibleIndex = 9,
                lastVisibleEndOffset = 920,
                viewportEndOffset = 1000,
                afterContentPadding = 400,
                canScrollForward = true,
            ),
            nearBottomThresholdPx = thresholdPx,
        )
        assertEquals(1, lockStartCount)
        assertEquals(listOf(300), receivedDeltas)
        assertEquals(ImeBottomLockAction.DispatchDelta(320f), open)
    }

    @Test
    fun `scrolls directly to bottom item when last item is not visible while locked`() {
        var lockStartCount = 0
        val state = ImeBottomLockState(
            canScroll = { true },
            onLockStart = { lockStartCount++ },
        )

        // At very bottom initially (cannot scroll forward)
        state.sync(
            rawImeBottom = 0,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 12,
                lastVisibleIndex = 11,
                lastVisibleEndOffset = 900,
                viewportEndOffset = 1000,
                afterContentPadding = 100,
                canScrollForward = false,
            ),
            nearBottomThresholdPx = thresholdPx,
        )

        // IME opens and pushes item 11 off-screen
        val action = state.sync(
            rawImeBottom = 400,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 12,
                lastVisibleIndex = 9,
                lastVisibleEndOffset = 880,
                viewportEndOffset = 1000,
                afterContentPadding = 500,
                canScrollForward = true,
            ),
            nearBottomThresholdPx = thresholdPx,
        )
        assertEquals(1, lockStartCount)
        assertEquals(ImeBottomLockAction.ScrollToBottom(itemIndex = 11), action)
    }

    @Test
    fun `does not interfere when user is scrolled mid-chat`() {
        var lockStartCount = 0
        val state = ImeBottomLockState(
            canScroll = { true },
            onLockStart = { lockStartCount++ },
        )

        // Mid-chat: last visible item is not the final message
        state.sync(
            rawImeBottom = 0,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 20,
                lastVisibleIndex = 10,
                lastVisibleEndOffset = 900,
                viewportEndOffset = 1000,
                afterContentPadding = 100,
                canScrollForward = true,
            ),
            nearBottomThresholdPx = thresholdPx,
        )

        val action = state.sync(
            rawImeBottom = 350,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 20,
                lastVisibleIndex = 10,
                lastVisibleEndOffset = 900,
                viewportEndOffset = 1000,
                afterContentPadding = 450,
                canScrollForward = true,
            ),
            nearBottomThresholdPx = thresholdPx,
        )
        assertEquals(0, lockStartCount)
        assertEquals(ImeBottomLockAction.None, action)
    }

    @Test
    fun `does not lock when last item extends beyond near-bottom threshold`() {
        var lockStartCount = 0
        val state = ImeBottomLockState(
            canScroll = { true },
            onLockStart = { lockStartCount++ },
        )

        // Gap is 980 - (1000 - 100) = 80px > 72px threshold
        state.sync(
            rawImeBottom = 0,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 10,
                lastVisibleIndex = 9,
                lastVisibleEndOffset = 980,
                viewportEndOffset = 1000,
                afterContentPadding = 100,
                canScrollForward = true,
            ),
            nearBottomThresholdPx = thresholdPx,
        )

        val action = state.sync(
            rawImeBottom = 300,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 10,
                lastVisibleIndex = 9,
                lastVisibleEndOffset = 980,
                viewportEndOffset = 1000,
                afterContentPadding = 400,
                canScrollForward = true,
            ),
            nearBottomThresholdPx = thresholdPx,
        )
        assertEquals(0, lockStartCount)
        assertEquals(ImeBottomLockAction.None, action)
    }

    @Test
    fun `manual drag cancels lock while IME is open`() {
        var lockStartCount = 0
        val state = ImeBottomLockState(
            canScroll = { true },
            onLockStart = { lockStartCount++ },
        )

        state.sync(
            rawImeBottom = 0,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 10,
                lastVisibleIndex = 9,
                lastVisibleEndOffset = 900,
                viewportEndOffset = 1000,
                afterContentPadding = 100,
                canScrollForward = false,
            ),
            nearBottomThresholdPx = thresholdPx,
        )

        // First IME animation frame locks and scrolls
        val firstFrame = state.sync(
            rawImeBottom = 150,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 10,
                lastVisibleIndex = 9,
                lastVisibleEndOffset = 900,
                viewportEndOffset = 1000,
                afterContentPadding = 250,
                canScrollForward = true,
            ),
            nearBottomThresholdPx = thresholdPx,
        )
        assertEquals(1, lockStartCount)
        assertEquals(ImeBottomLockAction.DispatchDelta(150f), firstFrame)

        // User drags manually while keyboard is open
        state.onManualDragStart()

        // Subsequent IME padding growth must not scroll
        val afterDrag = state.sync(
            rawImeBottom = 350,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 10,
                lastVisibleIndex = 9,
                lastVisibleEndOffset = 900,
                viewportEndOffset = 1000,
                afterContentPadding = 450,
                canScrollForward = true,
            ),
            nearBottomThresholdPx = thresholdPx,
        )
        assertEquals(ImeBottomLockAction.None, afterDrag)
    }

    @Test
    fun `closing IME releases lock and refreshes near-bottom state`() {
        var lockStartCount = 0
        val state = ImeBottomLockState(
            canScroll = { true },
            onLockStart = { lockStartCount++ },
        )

        // Near bottom -> open IME -> lock acquired
        state.sync(
            rawImeBottom = 0,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 10,
                lastVisibleIndex = 9,
                lastVisibleEndOffset = 900,
                viewportEndOffset = 1000,
                afterContentPadding = 100,
                canScrollForward = false,
            ),
            nearBottomThresholdPx = thresholdPx,
        )
        state.sync(
            rawImeBottom = 300,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 10,
                lastVisibleIndex = 9,
                lastVisibleEndOffset = 900,
                viewportEndOffset = 1000,
                afterContentPadding = 400,
                canScrollForward = true,
            ),
            nearBottomThresholdPx = thresholdPx,
        )
        assertEquals(1, lockStartCount)

        // Close IME while mid-chat
        val closed = state.sync(
            rawImeBottom = 0,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 10,
                lastVisibleIndex = 5,
                lastVisibleEndOffset = 800,
                viewportEndOffset = 1000,
                afterContentPadding = 100,
                canScrollForward = true,
            ),
            nearBottomThresholdPx = thresholdPx,
        )
        assertEquals(ImeBottomLockAction.None, closed)

        // Re-open IME: should NOT re-lock because closing snapshot was mid-chat
        val reopened = state.sync(
            rawImeBottom = 300,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 10,
                lastVisibleIndex = 5,
                lastVisibleEndOffset = 800,
                viewportEndOffset = 1000,
                afterContentPadding = 400,
                canScrollForward = true,
            ),
            nearBottomThresholdPx = thresholdPx,
        )
        assertEquals(1, lockStartCount)
        assertEquals(ImeBottomLockAction.None, reopened)
    }

    @Test
    fun `respects canScroll predicate and skips empty lists`() {
        val state = ImeBottomLockState(
            canScroll = { false },
            onLockStart = {},
        )

        // Empty list never locks
        state.sync(
            rawImeBottom = 0,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 0,
                lastVisibleIndex = null,
                lastVisibleEndOffset = null,
                viewportEndOffset = 1000,
                afterContentPadding = 100,
                canScrollForward = false,
            ),
            nearBottomThresholdPx = thresholdPx,
        )
        assertEquals(
            ImeBottomLockAction.None,
            state.sync(
                rawImeBottom = 300,
                snapshot = ImeLayoutSnapshot(
                    totalItemsCount = 0,
                    lastVisibleIndex = null,
                    lastVisibleEndOffset = null,
                    viewportEndOffset = 1000,
                    afterContentPadding = 400,
                    canScrollForward = false,
                ),
                nearBottomThresholdPx = thresholdPx,
            ),
        )

        // Close and reopen with items, but canScroll returns false
        state.sync(
            rawImeBottom = 0,
            snapshot = ImeLayoutSnapshot(
                totalItemsCount = 5,
                lastVisibleIndex = 4,
                lastVisibleEndOffset = 900,
                viewportEndOffset = 1000,
                afterContentPadding = 100,
                canScrollForward = false,
            ),
            nearBottomThresholdPx = thresholdPx,
        )
        assertEquals(
            ImeBottomLockAction.None,
            state.sync(
                rawImeBottom = 300,
                snapshot = ImeLayoutSnapshot(
                    totalItemsCount = 5,
                    lastVisibleIndex = 4,
                    lastVisibleEndOffset = 900,
                    viewportEndOffset = 1000,
                    afterContentPadding = 400,
                    canScrollForward = true,
                ),
                nearBottomThresholdPx = thresholdPx,
            ),
        )
    }
}
