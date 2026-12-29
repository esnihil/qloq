package io.github.esnihil.qloq.ui.components.nav

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import io.github.esnihil.qloq.qloq.design.QloqTheme

enum class QloqDrawerValue {
    Closed,
    Open,
}

private val DrawerSpringSpec = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow,
)

@Stable
class QloqPushDrawerState(
    initialValue: QloqDrawerValue = QloqDrawerValue.Closed,
) {
    val draggableState: AnchoredDraggableState<QloqDrawerValue> =
        AnchoredDraggableState(initialValue = initialValue)

    internal var drawerWidthPx by mutableFloatStateOf(0f)

    val currentValue: QloqDrawerValue
        get() = draggableState.currentValue

    val targetValue: QloqDrawerValue
        get() = draggableState.targetValue

    val isOpen: Boolean
        get() = draggableState.currentValue == QloqDrawerValue.Open

    val offsetPx: Float
        get() {
            val raw = draggableState.offset
            val width = drawerWidthPx
            return if (raw.isNaN() || width <= 0f) 0f else raw.coerceIn(0f, width)
        }

    val progress: Float
        get() {
            val width = drawerWidthPx
            return if (width <= 0f) 0f else (offsetPx / width).coerceIn(0f, 1f)
        }

    val isOpeningOrOpen: Boolean
        get() = draggableState.targetValue == QloqDrawerValue.Open ||
            draggableState.currentValue == QloqDrawerValue.Open ||
            progress > 0.01f

    suspend fun open() {
        draggableState.animateTo(QloqDrawerValue.Open, DrawerSpringSpec)
    }

    suspend fun close() {
        draggableState.animateTo(QloqDrawerValue.Closed, DrawerSpringSpec)
    }

    suspend fun snapToClosed() {
        draggableState.snapTo(QloqDrawerValue.Closed)
    }

    companion object {
        val Saver: Saver<QloqPushDrawerState, QloqDrawerValue> = Saver(
            save = { it.currentValue },
            restore = { QloqPushDrawerState(it) },
        )
    }
}

@Composable
fun rememberQloqPushDrawerState(
    initialValue: QloqDrawerValue = QloqDrawerValue.Closed,
): QloqPushDrawerState {
    return rememberSaveable(saver = QloqPushDrawerState.Saver) {
        QloqPushDrawerState(initialValue)
    }
}

@Composable
fun qloqDrawerBackgroundColor(): Color = QloqTheme.tokens.surfaceLayer1

/**
 * Venice-inspired 120fps Push-Reveal drawer container.
 *
 * Uses [AnchoredDraggableState] and draw-phase-only [Modifier.graphicsLayer] / [Modifier.drawBehind]
 * updates so dragging produces zero recompositions in either the drawer or chat content.
 */
@Composable
fun QloqPushDrawer(
    state: QloqPushDrawerState,
    drawerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    gesturesEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val layoutDirectionSign = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
    val focusManager = LocalFocusManager.current
    val softwareKeyboardController = LocalSoftwareKeyboardController.current
    val hapticFeedback = LocalHapticFeedback.current
    val drawerBackground = qloqDrawerBackgroundColor()

    LaunchedEffect(state) {
        var previousTarget = state.targetValue
        snapshotFlow { state.targetValue }
            .distinctUntilChanged()
            .collect { target ->
                if (target != previousTarget) {
                    previousTarget = target
                    when (target) {
                        QloqDrawerValue.Open -> {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                        }
                        QloqDrawerValue.Closed -> {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureEnd)
                        }
                    }
                }
            }
    }

    val isOpeningOrOpen by remember(state) {
        derivedStateOf { state.isOpeningOrOpen }
    }
    LaunchedEffect(isOpeningOrOpen) {
        if (isOpeningOrOpen) {
            focusManager.clearFocus(force = true)
            softwareKeyboardController?.hide()
        }
    }

    val isDrawerVisible by remember(state) {
        derivedStateOf { state.progress > 0f }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        val drawerWidth = min(maxWidth * 0.80f, 320.dp)
        val drawerWidthPx = with(density) { drawerWidth.toPx() }

        val anchors = remember(drawerWidthPx) {
            DraggableAnchors {
                QloqDrawerValue.Closed at 0f
                QloqDrawerValue.Open at drawerWidthPx
            }
        }

        SideEffect {
            state.drawerWidthPx = drawerWidthPx
            if (state.draggableState.anchors != anchors) {
                val target = if (state.draggableState.offset.isNaN()) {
                    state.draggableState.currentValue
                } else {
                    state.draggableState.targetValue
                }
                state.draggableState.updateAnchors(anchors, newTarget = target)
            }
        }

        val flingBehavior = AnchoredDraggableDefaults.flingBehavior(
            state = state.draggableState,
            positionalThreshold = { totalDistance -> totalDistance * 0.4f },
            animationSpec = DrawerSpringSpec,
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .anchoredDraggable(
                    state = state.draggableState,
                    orientation = Orientation.Horizontal,
                    enabled = gesturesEnabled,
                    flingBehavior = flingBehavior,
                ),
        ) {
            // Back layer: fixed on the start edge with subtle -8% -> 0% reveal parallax
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(drawerWidth)
                    .fillMaxHeight()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, placeable.height) {
                            if (isDrawerVisible) {
                                placeable.place(0, 0)
                            } else {
                                // Keep off-screen when fully closed so hidden items cannot be tapped
                                placeable.place(-100_000, 0)
                            }
                        }
                    }
                    .focusProperties { canFocus = isDrawerVisible }
                    .then(
                        if (!isDrawerVisible) {
                            Modifier.clearAndSetSemantics { }
                        } else {
                            Modifier
                        }
                    )
                    .graphicsLayer {
                        val p = state.progress
                        translationX = -(1f - p) * drawerWidthPx * 0.08f * layoutDirectionSign
                    }
                    .background(drawerBackground),
            ) {
                drawerContent()
            }

            // Front layer: main chat screen translated smoothly in draw phase
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = state.offsetPx * layoutDirectionSign
                    },
            ) {
                content()

                if (isDrawerVisible) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                drawRect(Color.Black.copy(alpha = 0.50f * state.progress))
                            }
                            .semantics {
                                contentDescription = "Close drawer"
                                onClick {
                                    scope.launch { state.close() }
                                    true
                                }
                            }
                            .pointerInput(state) {
                                detectTapGestures {
                                    scope.launch { state.close() }
                                }
                            },
                    )
                }
            }

            // Registered after content() so it takes priority over inner BackHandlers (e.g. previewMode)
            val handleBack by remember(state) {
                derivedStateOf { state.isOpen || state.targetValue == QloqDrawerValue.Open }
            }
            BackHandler(enabled = handleBack) {
                scope.launch { state.close() }
            }
        }
    }
}
