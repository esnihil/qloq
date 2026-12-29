package io.github.esnihil.qloq.ui.theme.presets

import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import io.github.esnihil.qloq.ui.theme.PresetTheme

val QloqThemePreset by lazy {
    PresetTheme(
        id = "qloq",
        name = {
            Text("Qloq")
        },
        standardLight = lightScheme,
        standardDark = darkScheme,
    )
}

private val lightScheme = lightColorScheme(
    primary = Color(0xFF111114),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0E0E6),
    onPrimaryContainer = Color(0xFF111114),
    secondary = Color(0xFF3E3E46),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E0E6),
    onSecondaryContainer = Color(0xFF111114),
    tertiary = Color(0xFF5C5C66),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8E8EE),
    onTertiaryContainer = Color(0xFF1C1C21),
    error = Color(0xFFC94A4F),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE8E9),
    onErrorContainer = Color(0xFF4F1417),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF111114),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111114),
    surfaceVariant = Color(0xFFEBEBF0),
    onSurfaceVariant = Color(0xFF5C5C66),
    outline = Color(0xFF71717A),
    outlineVariant = Color(0xFFE0E0E6),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF1D1D20),
    inverseOnSurface = Color(0xFFECECEC),
    inversePrimary = Color(0xFFECECEC),
    surfaceDim = Color(0xFFE4E4EA),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F5F7),
    surfaceContainer = Color(0xFFEBEBF0),
    surfaceContainerHigh = Color(0xFFE0E0E6),
    surfaceContainerHighest = Color(0xFFD8D8E0),
)

private val darkScheme = darkColorScheme(
    primary = Color(0xFFECECEC),
    onPrimary = Color(0xFF0E0E10),
    primaryContainer = Color(0xFF2B2B31),
    onPrimaryContainer = Color(0xFFECECEC),
    secondary = Color(0xFFC8C8D0),
    onSecondary = Color(0xFF0E0E10),
    secondaryContainer = Color(0xFF29292E),
    onSecondaryContainer = Color(0xFFECECEC),
    tertiary = Color(0xFF9A9AA3),
    onTertiary = Color(0xFF0E0E10),
    tertiaryContainer = Color(0xFF232328),
    onTertiaryContainer = Color(0xFFE4E4EA),
    error = Color(0xFFE56B6F),
    onError = Color(0xFF1A0708),
    errorContainer = Color(0xFF3B1618),
    onErrorContainer = Color(0xFFF9D2D4),
    background = Color(0xFF0E0E10),
    onBackground = Color(0xFFECECEC),
    surface = Color(0xFF0E0E10),
    onSurface = Color(0xFFECECEC),
    surfaceVariant = Color(0xFF1F1F23),
    onSurfaceVariant = Color(0xFF9A9AA3),
    outline = Color(0xFF888892),
    outlineVariant = Color(0xFF2C2C32),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFECECEC),
    inverseOnSurface = Color(0xFF0E0E10),
    inversePrimary = Color(0xFF111114),
    surfaceDim = Color(0xFF0E0E10),
    surfaceBright = Color(0xFF29292E),
    surfaceContainerLowest = Color(0xFF0B0B0D),
    surfaceContainerLow = Color(0xFF151518),
    surfaceContainer = Color(0xFF1F1F23),
    surfaceContainerHigh = Color(0xFF29292E),
    surfaceContainerHighest = Color(0xFF303036),
)
