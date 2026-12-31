package io.github.esnihil.qloq.ui.components.message

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.ArrowLeft01
import me.rerere.hugeicons.stroke.ArrowRight01
import me.rerere.hugeicons.stroke.GitBranch
import io.github.esnihil.qloq.data.model.MessageNode

@Composable
fun ChatMessageBranchSelector(
    node: MessageNode,
    modifier: Modifier = Modifier,
    onUpdate: (MessageNode) -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val hasBranches = node.messages.size > 1
    var lastMultiNode by remember { mutableStateOf(node) }
    if (hasBranches) {
        lastMultiNode = node
    }

    AnimatedVisibility(
        visible = hasBranches,
        enter = fadeIn(motionScheme.defaultEffectsSpec()) + scaleIn(motionScheme.defaultSpatialSpec(), initialScale = 0.9f),
        exit = fadeOut(motionScheme.fastEffectsSpec()) + scaleOut(motionScheme.defaultSpatialSpec(), targetScale = 0.9f),
        modifier = modifier,
    ) {
        val displayNode = if (hasBranches) node else lastMultiNode
        val actionColor = MaterialTheme.colorScheme.onSurfaceVariant
        val prevAlpha by animateFloatAsState(
            targetValue = if (displayNode.selectIndex == 0) 0.35f else 1f,
            animationSpec = motionScheme.defaultEffectsSpec(),
            label = "branch_prev_alpha",
        )
        val nextAlpha by animateFloatAsState(
            targetValue = if (displayNode.selectIndex == displayNode.messages.lastIndex) 0.35f else 1f,
            animationSpec = motionScheme.defaultEffectsSpec(),
            label = "branch_next_alpha",
        )

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(
                    imageVector = HugeIcons.GitBranch,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = 4.dp, end = 2.dp)
                        .size(13.dp),
                    tint = actionColor,
                )

                Icon(
                    imageVector = HugeIcons.ArrowLeft01,
                    contentDescription = "Prev",
                    modifier = Modifier
                        .clip(CircleShape)
                        .graphicsLayer { alpha = prevAlpha }
                        .clickable(
                            enabled = displayNode.selectIndex > 0,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = LocalIndication.current,
                            onClick = {
                                onUpdate(
                                    displayNode.copy(
                                        selectIndex = displayNode.selectIndex - 1
                                    )
                                )
                            }
                        )
                        .padding(4.dp)
                        .size(14.dp),
                    tint = actionColor,
                )

                AnimatedContent(
                    targetState = displayNode.selectIndex,
                    transitionSpec = {
                        val direction = if (targetState > initialState) 1 else -1
                        (slideInVertically(motionScheme.defaultSpatialSpec()) { it * direction / 2 } + fadeIn(motionScheme.defaultEffectsSpec())) togetherWith
                            (slideOutVertically(motionScheme.defaultSpatialSpec()) { -it * direction / 2 } + fadeOut(motionScheme.fastEffectsSpec())) using
                            SizeTransform(clip = false)
                    },
                    label = "branch_index_counter",
                ) { selectedIndex ->
                    Text(
                        text = "${selectedIndex + 1} / ${displayNode.messages.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Icon(
                    imageVector = HugeIcons.ArrowRight01,
                    contentDescription = "Next",
                    modifier = Modifier
                        .clip(CircleShape)
                        .graphicsLayer { alpha = nextAlpha }
                        .clickable(
                            enabled = displayNode.selectIndex < displayNode.messages.lastIndex,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = LocalIndication.current,
                            onClick = {
                                onUpdate(
                                    displayNode.copy(
                                        selectIndex = displayNode.selectIndex + 1
                                    )
                                )
                            }
                        )
                        .padding(4.dp)
                        .size(14.dp),
                    tint = actionColor,
                )
            }
        }
    }
}
