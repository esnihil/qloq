package io.github.esnihil.qloq.ui.components.ai

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import io.github.esnihil.qloq.ai.core.ReasoningLevel
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Idea01
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.ui.components.ToggleSurface
import io.github.esnihil.qloq.ui.hooks.MorphPolygonShape
import io.github.esnihil.qloq.ui.icons.ReasoningHigh
import io.github.esnihil.qloq.ui.icons.ReasoningLow
import io.github.esnihil.qloq.ui.icons.ReasoningMax
import io.github.esnihil.qloq.ui.icons.ReasoningMedium
import io.github.esnihil.qloq.ui.icons.ReasoningOff
import io.github.esnihil.qloq.ui.icons.ReasoningXHigh
import kotlin.math.roundToInt

private val levels = ReasoningLevel.entries
private val levelCount = levels.size

private fun ReasoningLevel.polygon(): RoundedPolygon = when (this) {
    ReasoningLevel.OFF -> MaterialShapes.Circle
    ReasoningLevel.AUTO -> MaterialShapes.Cookie4Sided
    ReasoningLevel.LOW -> MaterialShapes.Cookie6Sided
    ReasoningLevel.MEDIUM -> MaterialShapes.Cookie7Sided
    ReasoningLevel.HIGH -> MaterialShapes.Cookie9Sided
    ReasoningLevel.XHIGH -> MaterialShapes.Cookie12Sided
    ReasoningLevel.MAX -> MaterialShapes.Sunny
}

private fun ReasoningLevel.isHighEffort(): Boolean =
    this == ReasoningLevel.HIGH || this == ReasoningLevel.XHIGH || this == ReasoningLevel.MAX

@Composable
fun ReasoningButton(
    modifier: Modifier = Modifier,
    onlyIcon: Boolean = false,
    reasoningLevel: ReasoningLevel,
    onUpdateReasoningLevel: (ReasoningLevel) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }
    val motionScheme = MaterialTheme.motionScheme

    if (showPicker) {
        ReasoningPicker(
            reasoningLevel = reasoningLevel,
            onDismissRequest = { showPicker = false },
            onUpdateReasoningLevel = onUpdateReasoningLevel
        )
    }

    ToggleSurface(
        checked = reasoningLevel.isEnabled,
        onClick = { showPicker = true },
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = reasoningLevel,
                    transitionSpec = {
                        (fadeIn(motionScheme.defaultEffectsSpec()) + scaleIn(motionScheme.defaultSpatialSpec(), initialScale = 0.8f)) togetherWith
                            (fadeOut(motionScheme.defaultEffectsSpec()) + scaleOut(motionScheme.defaultSpatialSpec(), targetScale = 0.8f))
                    },
                    label = "reasoning_button_icon",
                ) { level ->
                    Icon(level.icon(), null)
                }
            }
            if (!onlyIcon) Text(stringResource(R.string.setting_provider_page_reasoning))
        }
    }
}

@Composable
fun ReasoningPicker(
    reasoningLevel: ReasoningLevel,
    onDismissRequest: () -> Unit = {},
    onUpdateReasoningLevel: (ReasoningLevel) -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val coroutineScope = rememberCoroutineScope()
    var sliderSnapJob by remember { mutableStateOf<Job?>(null) }
    val currentIndex = levels.indexOf(reasoningLevel).coerceAtLeast(0)
    val sliderState = remember {
        SliderState(
            value = currentIndex.toFloat(),
            trackRange = 0f..(levelCount - 1).toFloat(),
            steps = levelCount - 2,
        )
    }
    val interactionSource = remember { MutableInteractionSource() }
    val hapticFeedback = LocalHapticFeedback.current
    // 拖动过程中就跟随滑块预览，松手后才真正提交
    val previewIndex = sliderState.value.roundToInt().coerceIn(0, levelCount - 1)
    val previewLevel = levels[previewIndex]

    var fromPolygon by remember { mutableStateOf(previewLevel.polygon()) }
    var toPolygon by remember { mutableStateOf(previewLevel.polygon()) }
    val morphProgress = remember { Animatable(1f) }
    val morph = remember(fromPolygon, toPolygon) { Morph(fromPolygon, toPolygon) }
    val spatialSpec = motionScheme.defaultSpatialSpec<Float>()

    LaunchedEffect(previewLevel) {
        val nextPolygon = previewLevel.polygon()
        if (nextPolygon !== toPolygon) {
            fromPolygon = if (morphProgress.value >= 0.5f) toPolygon else fromPolygon
            toPolygon = nextPolygon
            morphProgress.snapTo(0f)
            morphProgress.animateTo(
                targetValue = 1f,
                animationSpec = spatialSpec,
            )
        }
    }

    val shapeRotation by animateFloatAsState(
        targetValue = previewIndex * 15f,
        animationSpec = spatialSpec,
        label = "reasoning_badge_rotation",
    )

    val morphShape = remember(morph, morphProgress.value) {
        MorphPolygonShape(morph, morphProgress.value)
    }

    LaunchedEffect(currentIndex) {
        if (sliderSnapJob?.isActive != true) {
            sliderState.value = currentIndex.toFloat()
        }
    }

    LaunchedEffect(sliderState) {
        snapshotFlow { sliderState.value.roundToInt() }
            .drop(1)
            .collect { hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentTick) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)),
        shape = QloqSheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { QloqSheetDragHandle() },
    ) {
        val sliderColors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.onSurface,
            activeTrackColor = MaterialTheme.colorScheme.onSurface,
            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            activeTickColor = MaterialTheme.colorScheme.surfaceContainerLow,
            inactiveTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PickerValueHeader(
                title = stringResource(R.string.reasoning_picker_title),
                value = previewLevel,
                hint = stringResource(R.string.reasoning_picker_hint),
                label = { it.label() },
            ) {
                PickerHero(
                    icon = previewLevel.icon(),
                    shape = morphShape,
                    badgeSize = 56.dp,
                    iconSize = 24.dp,
                    shapeRotation = shapeRotation,
                    containerColor = when {
                        previewLevel.isHighEffort() -> MaterialTheme.colorScheme.onSurface
                        previewLevel.isEnabled -> MaterialTheme.colorScheme.surfaceContainerHighest
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = when {
                        previewLevel.isHighEffort() -> MaterialTheme.colorScheme.surfaceContainerLow
                        previewLevel.isEnabled -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            Slider(
                state = sliderState,
                onValueChange = {
                    sliderSnapJob?.cancel()
                    sliderState.value = it
                },
                onValueChangeFinished = {
                    val snappedIndex = sliderState.value.roundToInt().coerceIn(0, levelCount - 1)
                    val startValue = sliderState.value
                    sliderSnapJob?.cancel()
                    sliderSnapJob = coroutineScope.launch {
                        animate(
                            initialValue = startValue,
                            targetValue = snappedIndex.toFloat(),
                            animationSpec = spatialSpec,
                        ) { value, _ ->
                            sliderState.value = value
                        }
                    }
                    onUpdateReasoningLevel(levels[snappedIndex])
                },
                modifier = Modifier.fillMaxWidth(),
                interactionSource = interactionSource,
                colors = sliderColors,
                thumb = {
                    SliderDefaults.Thumb(
                        interactionSource = interactionSource,
                        isVertical = false,
                        colors = sliderColors,
                        thumbSize = DpSize(4.dp, 48.dp),
                    )
                },
                track = { sliderState ->
                    SliderDefaults.Track(
                        sliderState = sliderState,
                        colors = sliderColors,
                        trackCornerSize = 12.dp,
                        modifier = Modifier.height(36.dp),
                    )
                }
            )
        }
    }
}

internal fun ReasoningLevel.icon(): ImageVector = when (this) {
    ReasoningLevel.OFF -> ReasoningOff
    ReasoningLevel.AUTO -> HugeIcons.Idea01
    ReasoningLevel.LOW -> ReasoningLow
    ReasoningLevel.MEDIUM -> ReasoningMedium
    ReasoningLevel.HIGH -> ReasoningHigh
    ReasoningLevel.XHIGH -> ReasoningXHigh
    ReasoningLevel.MAX -> ReasoningMax
}

@Composable
private fun ReasoningLevel.label(): String = when (this) {
    ReasoningLevel.OFF -> stringResource(R.string.reasoning_off)
    ReasoningLevel.AUTO -> stringResource(R.string.reasoning_auto)
    ReasoningLevel.LOW -> stringResource(R.string.reasoning_light)
    ReasoningLevel.MEDIUM -> stringResource(R.string.reasoning_medium)
    ReasoningLevel.HIGH -> stringResource(R.string.reasoning_heavy)
    ReasoningLevel.XHIGH -> stringResource(R.string.reasoning_xhigh)
    ReasoningLevel.MAX -> stringResource(R.string.reasoning_max)
}

@Composable
@Preview(showBackground = true)
private fun ReasoningPickerPreview() {
    MaterialTheme {
        var level by remember { mutableStateOf(ReasoningLevel.AUTO) }
        ReasoningPicker(
            reasoningLevel = level,
            onUpdateReasoningLevel = { level = it }
        )
    }
}
