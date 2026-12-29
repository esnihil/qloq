package io.github.esnihil.qloq.ui.theme

import android.os.Build
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import kotlinx.serialization.Serializable
import io.github.esnihil.qloq.qloq.design.LocalQloqTokens
import io.github.esnihil.qloq.qloq.design.qloqDarkTokens
import io.github.esnihil.qloq.qloq.design.qloqLightTokens
import io.github.esnihil.qloq.qloq.design.qloqTokensFromColorScheme
import io.github.esnihil.qloq.ui.hooks.rememberAmoledDarkMode
import io.github.esnihil.qloq.ui.hooks.rememberCurrentColorMode
import io.github.esnihil.qloq.ui.hooks.rememberUserSettingsState
import io.github.esnihil.qloq.utils.getActivity

private val ExtendLightColors = lightExtendColors()
private val ExtendDarkColors = darkExtendColors()
val LocalExtendColors = compositionLocalOf { ExtendLightColors }

val LocalDarkMode = compositionLocalOf { false }

private val AMOLED_DARK_BACKGROUND = Color(0xFF000000)

@Serializable
enum class ColorMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Composable
fun QloqAppTheme(
    colorMode: ColorMode = rememberCurrentColorMode(),
    content: @Composable () -> Unit
) {
    val settings by rememberUserSettingsState()

    val darkTheme = when (colorMode) {
        ColorMode.SYSTEM -> isSystemInDarkTheme()
        ColorMode.LIGHT -> false
        ColorMode.DARK -> true
    }
    val amoledDarkMode by rememberAmoledDarkMode()
    val useDynamicColor = settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val resolvedTheme = remember(settings.themeId, settings.customThemes, useDynamicColor) {
        if (useDynamicColor) null else {
            findThemeById(settings.themeId, settings.customThemes) ?: findPresetTheme(settings.themeId)
        }
    }
    val isQloqPreset = !useDynamicColor && resolvedTheme?.id == "qloq"

    val colorScheme = when {
        useDynamicColor -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> resolvedTheme!!.getColorScheme(dark = darkTheme)
    }
    val colorSchemeConverted = remember(darkTheme, amoledDarkMode, isQloqPreset, colorScheme) {
        if (darkTheme && amoledDarkMode) {
            if (isQloqPreset) {
                colorScheme.copy(
                    background = AMOLED_DARK_BACKGROUND,
                    surface = AMOLED_DARK_BACKGROUND,
                    surfaceDim = AMOLED_DARK_BACKGROUND,
                    surfaceContainerLowest = AMOLED_DARK_BACKGROUND,
                    surfaceContainerLow = Color(0xFF121214),
                    surfaceContainer = Color(0xFF1E1E21),
                    surfaceContainerHigh = Color(0xFF28282C),
                    surfaceContainerHighest = Color(0xFF2E2E33),
                    secondaryContainer = Color(0xFF28282C),
                    surfaceVariant = Color(0xFF1E1E21),
                    outlineVariant = Color(0xFF28282E),
                )
            } else {
                colorScheme.copy(
                    background = AMOLED_DARK_BACKGROUND,
                    surface = AMOLED_DARK_BACKGROUND,
                )
            }
        } else {
            colorScheme
        }
    }
    val qloqTokens = remember(darkTheme, amoledDarkMode, isQloqPreset, colorSchemeConverted) {
        when {
            isQloqPreset && darkTheme -> qloqDarkTokens(amoled = amoledDarkMode)
            isQloqPreset -> qloqLightTokens()
            else -> qloqTokensFromColorScheme(colorSchemeConverted, isDark = darkTheme)
        }
    }
    val extendColors = if (darkTheme) ExtendDarkColors else ExtendLightColors

    // 更新状态栏图标颜色
    val view = LocalView.current
    val activity = view.context.getActivity()
    // 浮窗可能使用 Application Context，没有可更新系统栏的 Activity。
    if (!view.isInEditMode && activity != null) {
        DisposableEffect(view, activity, darkTheme) {
            val window = activity.window
            val controller = WindowCompat.getInsetsController(window, view)
            val previousLightStatusBars = controller.isAppearanceLightStatusBars
            val previousLightNavigationBars = controller.isAppearanceLightNavigationBars
            controller.apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
            onDispose {
                // 嵌套主题（如终端的深色主题）退出时恢复原有系统栏图标颜色。
                controller.isAppearanceLightStatusBars = previousLightStatusBars
                controller.isAppearanceLightNavigationBars = previousLightNavigationBars
            }
        }
    }

    CompositionLocalProvider(
        LocalDarkMode provides darkTheme,
        LocalExtendColors provides extendColors,
        LocalQloqTokens provides qloqTokens,
        LocalOverscrollFactory provides null,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorSchemeConverted,
            typography = Typography,
            content = content,
            motionScheme = MotionScheme.standard()
        )
    }
}

val MaterialTheme.extendColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendColors.current
