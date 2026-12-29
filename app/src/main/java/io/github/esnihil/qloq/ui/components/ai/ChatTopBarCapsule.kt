package io.github.esnihil.qloq.ui.components.ai

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import io.github.esnihil.qloq.data.datastore.DisplaySetting

/**
 * Floating monochrome capsule top bar. Empty zones around and between the capsules
 * do not intercept pointer events so chat scrolling works seamlessly everywhere.
 */
@Composable
fun ChatTopBarCapsule(
    hazeState: HazeState,
    navigationIcon: (@Composable () -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    displaySetting: DisplaySetting = DisplaySetting(),
) {
    val blurActive = displaySetting.enableBlurEffect && Build.VERSION.SDK_INT >= 31
    val inputBarOpacity = displaySetting.inputBarOpacity.coerceIn(0.40f, 1.00f)
    val capsuleAlpha = if (displaySetting.enableBlurEffect) {
        (inputBarOpacity + 0.02f).coerceIn(0.55f, 0.96f)
    } else {
        0.96f
    }
    val backdropColor = MaterialTheme.colorScheme.background
    val capsuleColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = capsuleAlpha)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 14.dp),
    ) {
        if (navigationIcon != null) {
            Surface(
                shape = CircleShape,
                color = if (blurActive) Color.Transparent else capsuleColor,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(44.dp)
                    .chatCapsuleBlur(
                        hazeState = hazeState,
                        shape = CircleShape,
                        displaySetting = displaySetting,
                        containerColor = capsuleColor,
                        backdropColor = backdropColor,
                    ),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CompositionLocalProvider(
                        LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                    ) {
                        navigationIcon()
                    }
                }
            }
        }

        Surface(
            shape = CircleShape,
            color = if (blurActive) Color.Transparent else capsuleColor,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .height(44.dp)
                .chatCapsuleBlur(
                    hazeState = hazeState,
                    shape = CircleShape,
                    displaySetting = displaySetting,
                    containerColor = capsuleColor,
                    backdropColor = backdropColor,
                ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                ) {
                    actions()
                }
            }
        }
    }
}
