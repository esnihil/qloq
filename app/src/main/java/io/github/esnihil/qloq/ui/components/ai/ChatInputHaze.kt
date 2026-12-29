package io.github.esnihil.qloq.ui.components.ai

import android.os.Build
import androidx.compose.animation.core.EaseIn
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.GlassDefaults
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.GlassStyleScope
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.glass.material3.material3
import io.github.esnihil.qloq.data.datastore.BackgroundEffectType
import io.github.esnihil.qloq.data.datastore.DisplaySetting
import io.github.esnihil.qloq.ui.theme.LocalDarkMode

internal enum class ChatBlurEdge {
    TOP,
    BOTTOM,
}

// Mirrors EaseIn along the Y axis so TOP ramps smoothly from 0f at the inner feather edge
// (zero slope, no horizontal cutoff line) to 1f at the top screen edge.
private val TopEdgeProgressiveEasing = Easing { x -> 1f - EaseIn.transform(1f - x) }

/**
 * Continuous progressive blur + multi-stop vertical gradient scrim for the top and bottom
 * edge-to-edge chat zones.
 *
 * Uses Haze 2.2.0 `HazeProgressive.verticalGradient` with [HazePerformanceMode.Quality]
 * (`inputScale = 1f`) so API 33+ executes the full-resolution native runtime progressive
 * shader and API 31–32 uses full-resolution layered progressive bands without falling back
 * to sharp unblurred masks. Does not install any pointer-input handler so touches pass
 * through to the chat list underneath.
 */
@Composable
internal fun Modifier.chatEdgeBlur(
    hazeState: HazeState,
    edge: ChatBlurEdge,
    backgroundColor: Color,
    imeBottomPx: Density.() -> Int = { 0 },
): Modifier {
    val blurSupported = Build.VERSION.SDK_INT >= 31
    val density = LocalDensity.current
    var boxHeightPx by remember { mutableFloatStateOf(0f) }
    val currentBackgroundColor by rememberUpdatedState(backgroundColor)

    val blurModifier = if (blurSupported) {
        val style = remember(edge, density) {
            HazeBlurStyle {
                blurEnabled(true)
                blurRadius(28.dp)
                noiseFactor(0f)
                backgroundColor(currentBackgroundColor)
                blurredEdgeTreatment(BlurredEdgeTreatment.Rectangle)
                when (edge) {
                    ChatBlurEdge.TOP -> {
                        progressive(
                            HazeProgressive.verticalGradient(
                                easing = TopEdgeProgressiveEasing,
                                startY = 0f,
                                startIntensity = 1f,
                                endY = Float.POSITIVE_INFINITY,
                                endIntensity = 0f,
                            ),
                        )
                        mask(
                            Brush.verticalGradient(
                                0.00f to Color.Black,
                                0.86f to Color.Black,
                                1.00f to Color.Transparent,
                            ),
                        )
                    }

                    ChatBlurEdge.BOTTOM -> {
                        val imeBottom = with(density) { imeBottomPx().toFloat() }
                        val resolvedEndY = if (imeBottom > 0f && boxHeightPx > 0f) {
                            (boxHeightPx - imeBottom).coerceAtLeast(1f)
                        } else {
                            Float.POSITIVE_INFINITY
                        }
                        progressive(
                            HazeProgressive.verticalGradient(
                                easing = EaseIn,
                                startY = 0f,
                                startIntensity = 0f,
                                endY = resolvedEndY,
                                endIntensity = 1f,
                            ),
                        )
                        mask(
                            Brush.verticalGradient(
                                0.00f to Color.Transparent,
                                0.14f to Color.Black,
                                1.00f to Color.Black,
                                startY = 0f,
                                endY = resolvedEndY,
                            ),
                        )
                    }
                }
            }
        }
        Modifier
            .onSizeChanged { boxHeightPx = it.height.toFloat() }
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = style,
                performanceMode = HazePerformanceMode.Quality,
            )
    } else {
        Modifier
    }

    return this
        .then(blurModifier)
        .drawWithCache {
            val endY = (size.height - imeBottomPx()).coerceAtLeast(1f)
            val brush = when (edge) {
                ChatBlurEdge.TOP -> Brush.verticalGradient(
                    0.00f to backgroundColor.copy(alpha = 0.96f),
                    0.22f to backgroundColor.copy(alpha = 0.78f),
                    0.52f to backgroundColor.copy(alpha = 0.36f),
                    0.80f to backgroundColor.copy(alpha = 0.10f),
                    1.00f to Color.Transparent,
                    startY = 0f,
                    endY = size.height.coerceAtLeast(1f),
                )

                ChatBlurEdge.BOTTOM -> Brush.verticalGradient(
                    0.00f to Color.Transparent,
                    0.22f to backgroundColor.copy(alpha = 0.12f),
                    0.52f to backgroundColor.copy(alpha = 0.45f),
                    0.80f to backgroundColor.copy(alpha = 0.88f),
                    0.92f to backgroundColor.copy(alpha = 0.98f),
                    1.00f to backgroundColor.copy(alpha = 1.00f),
                    startY = 0f,
                    endY = endY,
                )
            }
            onDrawBehind {
                drawRect(brush = brush)
            }
        }
}

/**
 * Subtle frosted backdrop blur for floating monochrome top capsules.
 */
@Composable
internal fun Modifier.chatCapsuleBlur(
    hazeState: HazeState,
    shape: Shape,
    displaySetting: DisplaySetting,
    containerColor: Color,
    backdropColor: Color,
): Modifier {
    if (!displaySetting.enableBlurEffect || Build.VERSION.SDK_INT < 31) {
        return this.clip(shape)
    }
    val currentContainerColor by rememberUpdatedState(containerColor)
    val currentBackdropColor by rememberUpdatedState(backdropColor)
    val style = remember(shape) {
        HazeBlurStyle {
            blurEnabled(true)
            blurRadius(20.dp)
            noiseFactor(0.03f)
            backgroundColor(currentBackdropColor)
            colorEffects(listOf(HazeColorEffect.tint(currentContainerColor)))
            blurredEdgeTreatment(BlurredEdgeTreatment(shape))
        }
    }
    return this
        .clip(shape)
        .hazeBlur(
            input = HazeInput.Sources(hazeState),
            style = style,
            performanceMode = HazePerformanceMode.Quality,
        )
}

/**
 * Floating composer backdrop blur or Liquid Glass effect.
 *
 * Respects [DisplaySetting.enableBlurEffect] and scales frosting opacity/tint cleanly
 * with [DisplaySetting.inputBarOpacity].
 */
@Composable
internal fun Modifier.chatInputHaze(
    hazeState: HazeState,
    displaySetting: DisplaySetting,
    containerColor: Color,
    backdropColor: Color,
    shape: RoundedCornerShape,
): Modifier {
    if (!displaySetting.enableBlurEffect) {
        return this.clip(shape)
    }

    if (displaySetting.backgroundEffectType == BackgroundEffectType.GLASS) {
        val darkMode = LocalDarkMode.current
        val frostedTint = containerColor.copy(
            alpha = (containerColor.alpha * 0.90f).coerceIn(0.35f, 0.94f),
        )
        val baseStyle = GlassStyle.material3(
            containerColor = backdropColor,
            tint = frostedTint,
        )
        // 2.1.0 起样式按实例比较，记住它，避免每次重组都换一个新样式
        val style = remember(baseStyle, darkMode, shape, backdropColor) {
            baseStyle.then {
                appearanceResponse(dark = darkMode)
                backgroundColor(backdropColor)
                // Closer-to-opaque frosted glass keeps background text from competing with input.
                optics {
                    copy(
                        blurRadius = OpticalSizeValue.Fixed(26.dp),
                        depth = OpticalSizeValue.Fixed(0.45f),
                    )
                }
                shape(shape)
            }
        }
        return this.hazeGlass(
            input = HazeInput.Sources(hazeState),
            style = style,
        )
    }

    if (Build.VERSION.SDK_INT < 31) return this.clip(shape)
    val currentContainerColor by rememberUpdatedState(containerColor)
    val currentBackdropColor by rememberUpdatedState(backdropColor)
    val style = remember(shape) {
        HazeBlurStyle {
            blurEnabled(true)
            blurRadius(26.dp)
            noiseFactor(0.03f)
            backgroundColor(currentBackdropColor)
            colorEffects(listOf(HazeColorEffect.tint(currentContainerColor)))
            blurredEdgeTreatment(BlurredEdgeTreatment(shape))
        }
    }
    return this
        .clip(shape)
        .hazeBlur(
            input = HazeInput.Sources(hazeState),
            style = style,
            performanceMode = HazePerformanceMode.Quality,
        )
}

// Haze 按系统夜间模式选玻璃的明暗预设，应用内单独设置主题时会选错（深色主题下被提亮发白），
// 所以按应用主题显式写入。深色数值对应库里 internal 的 GlassStyle.regularDark。
private fun GlassStyleScope.appearanceResponse(dark: Boolean) {
    if (dark) {
        specularIntensity(0.38f)
        edgeShadow(Color.Black.copy(alpha = 0.32f))
        ambientResponse(0.08f)
        contrast(0.08f)
        whitePoint(-0.22f)
        chromaMultiplier(1.1f)
    } else {
        specularIntensity(GlassDefaults.specularIntensity)
        edgeShadow(GlassDefaults.edgeShadow)
        ambientResponse(GlassDefaults.ambientResponse)
        contrast(GlassDefaults.contrast)
        whitePoint(GlassDefaults.whitePoint)
        chromaMultiplier(GlassDefaults.chromaMultiplier)
    }
}
