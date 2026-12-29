package io.github.esnihil.qloq.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.esnihil.qloq.R

// Font 1: Brand Wordmark ONLY
val InstrumentSerifFontFamily = FontFamily(
    Font(resId = R.font.instrument_serif_regular, weight = FontWeight.Normal),
)

val QloqWordmarkStyle = TextStyle(
    fontFamily = InstrumentSerifFontFamily,
    fontWeight = FontWeight.Normal,
    letterSpacing = (-0.02).em,
)

// Font 2: Main UI & Chat
val GeistSansFontFamily = FontFamily(
    Font(resId = R.font.geist_regular, weight = FontWeight.Normal),
    Font(resId = R.font.geist_medium, weight = FontWeight.Medium),
    Font(resId = R.font.geist_semibold, weight = FontWeight.SemiBold),
)

private val base = Typography()

val Typography = Typography(
    displayLarge = base.displayLarge.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    displayMedium = base.displayMedium.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    displaySmall = base.displaySmall.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    headlineLarge = base.headlineLarge.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    headlineMedium = base.headlineMedium.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    headlineSmall = base.headlineSmall.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    titleLarge = base.titleLarge.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = base.titleMedium.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    titleSmall = base.titleSmall.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = base.bodyLarge.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.Normal,
        lineHeight = 25.sp,
    ),
    bodyMedium = base.bodyMedium.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.Normal,
        lineHeight = 22.sp,
    ),
    bodySmall = base.bodySmall.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.Normal,
        lineHeight = 19.sp,
    ),
    labelLarge = base.labelLarge.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.Medium,
    ),
    labelMedium = base.labelMedium.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.Medium,
    ),
    labelSmall = base.labelSmall.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.Medium,
    ),
    displayLargeEmphasized = base.displayLargeEmphasized.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    displayMediumEmphasized = base.displayMediumEmphasized.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    displaySmallEmphasized = base.displaySmallEmphasized.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    headlineLargeEmphasized = base.headlineLargeEmphasized.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    headlineMediumEmphasized = base.headlineMediumEmphasized.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    headlineSmallEmphasized = base.headlineSmallEmphasized.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    titleLargeEmphasized = base.titleLargeEmphasized.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMediumEmphasized = base.titleMediumEmphasized.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    titleSmallEmphasized = base.titleSmallEmphasized.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLargeEmphasized = base.bodyLargeEmphasized.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.Medium,
        lineHeight = 25.sp,
    ),
    bodyMediumEmphasized = base.bodyMediumEmphasized.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.Medium,
        lineHeight = 22.sp,
    ),
    bodySmallEmphasized = base.bodySmallEmphasized.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.Medium,
        lineHeight = 19.sp,
    ),
    labelLargeEmphasized = base.labelLargeEmphasized.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    labelMediumEmphasized = base.labelMediumEmphasized.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
    labelSmallEmphasized = base.labelSmallEmphasized.copy(
        fontFamily = GeistSansFontFamily,
        fontWeight = FontWeight.SemiBold,
    ),
)

// Font 3: Code & Technical Snippets
@OptIn(ExperimentalTextApi::class)
val JetbrainsMono = FontFamily(
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Normal.weight),
        )
    )
)

val JetbrainsMonoCodeStyle = TextStyle(
    fontFamily = JetbrainsMono,
    fontWeight = FontWeight.Normal,
    fontFeatureSettings = "\"liga\" 0, \"calt\" 0",
)
