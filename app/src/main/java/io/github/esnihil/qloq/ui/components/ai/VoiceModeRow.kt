package io.github.esnihil.qloq.ui.components.ai

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Voice
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.ui.pages.chat.VoicePhase
import io.github.esnihil.qloq.ui.pages.chat.VoiceSessionState

@Composable
internal fun VoiceModeRow(
    state: VoiceSessionState,
    onStop: () -> Unit,
    onRetry: () -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val isError = state.phase == VoicePhase.Error
    val isActiveVoice = state.phase == VoicePhase.Listening || state.phase == VoicePhase.Speaking
    val statusColor by animateColorAsState(
        targetValue = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "voice_mode_status_color",
    )
    val pulseScale: Float
    val pulseAlpha: Float
    if (isActiveVoice) {
        val infiniteTransition = rememberInfiniteTransition(label = "voice_icon_pulse")
        val animatedScale by infiniteTransition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "voice_icon_pulse_scale",
        )
        val animatedAlpha by infiniteTransition.animateFloat(
            initialValue = 0.72f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "voice_icon_pulse_alpha",
        )
        pulseScale = animatedScale
        pulseAlpha = animatedAlpha
    } else {
        pulseScale = 1f
        pulseAlpha = 1f
    }

    val phaseLabel = when (state.phase) {
        VoicePhase.Off -> ""
        VoicePhase.Connecting -> stringResource(R.string.chat_page_voice_connecting)
        VoicePhase.Listening -> if (state.pendingReplies > 0) {
            stringResource(R.string.chat_page_voice_listening_queued)
        } else {
            stringResource(R.string.chat_page_voice_listening)
        }
        VoicePhase.Transcribing -> stringResource(R.string.chat_page_voice_transcribing)
        VoicePhase.Waiting -> stringResource(R.string.chat_page_voice_waiting)
        VoicePhase.Speaking -> stringResource(R.string.chat_page_voice_speaking)
        VoicePhase.Error -> stringResource(R.string.chat_page_voice_paused)
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = HugeIcons.Voice,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                        alpha = pulseAlpha
                    },
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.chat_page_voice_title), style = MaterialTheme.typography.labelLarge, color = statusColor)
                AnimatedContent(
                    targetState = phaseLabel,
                    transitionSpec = {
                        fadeIn(motionScheme.defaultEffectsSpec()) togetherWith
                            fadeOut(motionScheme.defaultEffectsSpec()) using
                            SizeTransform(clip = false)
                    },
                    label = "voice_phase_label",
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (isError) TextButton(onClick = onRetry) { Text(stringResource(R.string.chat_page_voice_retry)) }
            TextButton(onClick = onStop) { Text(stringResource(R.string.chat_page_voice_end)) }
        }
        if (isError && !state.error.isNullOrBlank()) {
            Text(state.error, style = MaterialTheme.typography.bodySmall, color = statusColor)
        }
        if (state.transcript.isNotBlank()) {
            Text(
                text = state.transcript,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
