package io.github.esnihil.qloq.qloq.voice

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.asr.ASRState
import io.github.esnihil.qloq.asr.ASRStatus
import io.github.esnihil.qloq.qloq.design.QloqTheme
import io.github.esnihil.qloq.ui.theme.GeistSansFontFamily
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Cancel01
import me.rerere.hugeicons.stroke.Tick01

/**
 * Clean monochrome live audio waveform driven by normalized RMS amplitude samples (0f..1f).
 */
@Composable
fun MonochromeAudioWaveform(
    amplitudes: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    barCount: Int = 14,
    barWidth: Dp = 2.5.dp,
    minHeight: Dp = 4.dp,
    maxHeight: Dp = 20.dp,
    spacing: Dp = 3.dp,
) {
    val samples = List(barCount) { idx ->
        val offset = amplitudes.size - barCount + idx
        if (offset in amplitudes.indices) amplitudes[offset].coerceIn(0f, 1f) else 0.08f
    }

    Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        samples.forEachIndexed { index, targetAmp ->
            val animatedAmp by animateFloatAsState(
                targetValue = targetAmp,
                animationSpec = spring(
                    dampingRatio = 0.65f,
                    stiffness = 480f,
                ),
                label = "voice_bar_$index",
            )
            val height = minHeight + (maxHeight - minHeight) * animatedAmp
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(height)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

/**
 * Inline borderless composer bar displayed while voice dictation is active.
 *
 * Uses stepped tonal depth (`surfaceLayer2` waveform container + `surfaceLayer3` icon buttons),
 * monochrome off-white waveform bars, and quiet Cancel / Done controls with zero hairline borders.
 */
@Composable
fun DictationActiveBar(
    state: ASRState,
    onStop: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DictationActiveBar(
        amplitudes = state.amplitudes,
        isListening = state.status == ASRStatus.Listening,
        onStop = onStop,
        onCancel = onCancel,
        modifier = modifier,
    )
}

@Composable
fun DictationActiveBar(
    amplitudes: List<Float>,
    isListening: Boolean,
    onStop: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = QloqTheme.tokens
    val infiniteTransition = rememberInfiniteTransition(label = "dictation_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dictation_pulse_alpha",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Quiet borderless Cancel button
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(tokens.surfaceLayer3)
                .clickable(onClick = onCancel),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = HugeIcons.Cancel01,
                contentDescription = stringResource(R.string.voice_dictation_cancel),
                tint = tokens.textSecondary,
                modifier = Modifier.size(16.dp),
            )
        }

        // Borderless live waveform capsule
        Row(
            modifier = Modifier
                .weight(1f)
                .height(38.dp)
                .clip(CircleShape)
                .background(tokens.surfaceLayer2)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(if (isListening) pulseAlpha else 0.55f)
                    .clip(CircleShape)
                    .background(tokens.textPrimary),
            )

            MonochromeAudioWaveform(
                amplitudes = amplitudes,
                color = tokens.textPrimary,
                modifier = Modifier.weight(1f),
            )
        }

        // Quiet borderless Done / Stop icon button
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(tokens.surfaceLayer3)
                .clickable(onClick = onStop),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = HugeIcons.Tick01,
                contentDescription = stringResource(R.string.voice_dictation_stop),
                tint = tokens.textPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Compact monochrome bar shown while Smart Dictation is transcribing direct audio
 * or polishing a raw ASR transcript.
 */
@Composable
fun DictationProcessingBar(
    label: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = QloqTheme.tokens

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(38.dp)
                .clip(CircleShape)
                .background(tokens.surfaceLayer2)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                color = tokens.textPrimary,
                trackColor = tokens.surfaceLayer3,
                strokeWidth = 2.dp,
            )
            Text(
                text = label,
                fontFamily = GeistSansFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = tokens.textPrimary,
                maxLines = 1,
            )
        }

        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(tokens.surfaceLayer3)
                .clickable(onClick = onCancel),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = HugeIcons.Cancel01,
                contentDescription = stringResource(R.string.voice_dictation_cancel),
                tint = tokens.textSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
