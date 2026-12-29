package io.github.esnihil.qloq.ui.theme

import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingToolbarColors
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

data class ExtendColors(
    val red1: Color,
    val red2: Color,
    val red3: Color,
    val red4: Color,
    val red5: Color,
    val red6: Color,
    val red7: Color,
    val red8: Color,
    val red9: Color,
    val red10: Color,
    val orange1: Color,
    val orange2: Color,
    val orange3: Color,
    val orange4: Color,
    val orange5: Color,
    val orange6: Color,
    val orange7: Color,
    val orange8: Color,
    val orange9: Color,
    val orange10: Color,
    val green1: Color,
    val green2: Color,
    val green3: Color,
    val green4: Color,
    val green5: Color,
    val green6: Color,
    val green7: Color,
    val green8: Color,
    val green9: Color,
    val green10: Color,
    val blue1: Color,
    val blue2: Color,
    val blue3: Color,
    val blue4: Color,
    val blue5: Color,
    val blue6: Color,
    val blue7: Color,
    val blue8: Color,
    val blue9: Color,
    val blue10: Color,
    val gray1: Color,
    val gray2: Color,
    val gray3: Color,
    val gray4: Color,
    val gray5: Color,
    val gray6: Color,
    val gray7: Color,
    val gray8: Color,
    val gray9: Color,
    val gray10: Color,
)

fun lightExtendColors(): ExtendColors = ExtendColors(
    red1 = Color(0xFFFCE8E9),
    red2 = Color(0xFFF7CFD1),
    red3 = Color(0xFFEEB0B3),
    red4 = Color(0xFFE38E92),
    red5 = Color(0xFFD66C70),
    red6 = Color(0xFFC94A4F),
    red7 = Color(0xFFA83A3E),
    red8 = Color(0xFF872C30),
    red9 = Color(0xFF671F22),
    red10 = Color(0xFF4F1417),
    orange1 = Color(255, 247, 232),
    orange2 = Color(255, 228, 186),
    orange3 = Color(255, 207, 139),
    orange4 = Color(255, 182, 93),
    orange5 = Color(255, 154, 46),
    orange6 = Color(255, 125, 0),
    orange7 = Color(210, 95, 0),
    orange8 = Color(166, 69, 0),
    orange9 = Color(121, 46, 0),
    orange10 = Color(77, 27, 0),
    green1 = Color(232, 255, 234),
    green2 = Color(175, 240, 181),
    green3 = Color(123, 225, 136),
    green4 = Color(76, 210, 99),
    green5 = Color(35, 195, 67),
    green6 = Color(0, 180, 42),
    green7 = Color(0, 154, 41),
    green8 = Color(0, 128, 38),
    green9 = Color(0, 102, 34),
    green10 = Color(0, 77, 28),
    blue1 = Color(0xFFEBF2FC),
    blue2 = Color(0xFFD3E1F8),
    blue3 = Color(0xFFAFC9F2),
    blue4 = Color(0xFF86AEE9),
    blue5 = Color(0xFF5D8ED8),
    blue6 = Color(0xFF356AC3),
    blue7 = Color(0xFF2B57A3),
    blue8 = Color(0xFF214582),
    blue9 = Color(0xFF183462),
    blue10 = Color(0xFF102344),
    gray1 = Color(247, 248, 250),
    gray2 = Color(242, 243, 245),
    gray3 = Color(229, 230, 235),
    gray4 = Color(201, 205, 212),
    gray5 = Color(169, 174, 184),
    gray6 = Color(134, 144, 156),
    gray7 = Color(107, 119, 133),
    gray8 = Color(78, 89, 105),
    gray9 = Color(39, 46, 59),
    gray10 = Color(29, 33, 41),
)

fun darkExtendColors(): ExtendColors = ExtendColors(
    red1 = Color(0xFF2B1012),
    red2 = Color(0xFF3B1618),
    red3 = Color(0xFF5D2326),
    red4 = Color(0xFF873438),
    red5 = Color(0xFFB54D52),
    red6 = Color(0xFFE56B6F),
    red7 = Color(0xFFEB8A8D),
    red8 = Color(0xFFF1A9AC),
    red9 = Color(0xFFF6C6C8),
    red10 = Color(0xFFFCE4E5),
    orange1 = Color(77, 27, 0),
    orange2 = Color(121, 48, 4),
    orange3 = Color(166, 75, 10),
    orange4 = Color(210, 105, 19),
    orange5 = Color(255, 141, 31),
    orange6 = Color(255, 150, 38),
    orange7 = Color(255, 179, 87),
    orange8 = Color(255, 205, 135),
    orange9 = Color(255, 227, 184),
    orange10 = Color(255, 247, 232),
    green1 = Color(0, 77, 28),
    green2 = Color(4, 102, 37),
    green3 = Color(10, 128, 45),
    green4 = Color(18, 154, 55),
    green5 = Color(29, 180, 64),
    green6 = Color(39, 195, 70),
    green7 = Color(80, 210, 102),
    green8 = Color(126, 225, 139),
    green9 = Color(178, 240, 183),
    green10 = Color(235, 255, 236),
    blue1 = Color(0xFF101B2E),
    blue2 = Color(0xFF192B4A),
    blue3 = Color(0xFF264272),
    blue4 = Color(0xFF375C9C),
    blue5 = Color(0xFF4E7BCC),
    blue6 = Color(0xFF6B9DFC),
    blue7 = Color(0xFF8BB2FD),
    blue8 = Color(0xFFABC7FD),
    blue9 = Color(0xFFCBDCFE),
    blue10 = Color(0xFFE8F0FF),
    gray1 = Color(23, 23, 26),
    gray2 = Color(46, 46, 48),
    gray3 = Color(72, 72, 73),
    gray4 = Color(95, 95, 96),
    gray5 = Color(120, 120, 122),
    gray6 = Color(146, 146, 147),
    gray7 = Color(171, 171, 172),
    gray8 = Color(197, 197, 197),
    gray9 = Color(223, 223, 223),
    gray10 = Color(246, 246, 246),
)

object CustomColors {
    var black = false

    val topBarColors: TopAppBarColors
        @Composable get() = TopAppBarDefaults.topAppBarColors(
            containerColor = colorScheme.surface,
            scrolledContainerColor = colorScheme.surface
        )

    val cardColors: CardColors
        @Composable get() = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainer)

    val cardColorsOnSurfaceContainer: CardColors
        @Composable get() = CardDefaults.cardColors(containerColor = colorScheme.surfaceBright)

    val listItemColors: ListItemColors
        @Composable get() = ListItemDefaults.colors(containerColor = colorScheme.surfaceBright)

    val floatingToolbarColors: FloatingToolbarColors
        @Composable get() = FloatingToolbarDefaults.standardFloatingToolbarColors()
}
