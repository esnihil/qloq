package io.github.esnihil.qloq.qloq.discovery

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.phoneuse.PhoneUseManager
import io.github.esnihil.qloq.qloq.design.QloqTheme
import io.github.esnihil.qloq.ui.components.ai.QloqSheetDragHandle
import io.github.esnihil.qloq.ui.components.ai.QloqSheetShape
import io.github.esnihil.qloq.ui.theme.GeistSansFontFamily
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.ArrowRight01
import me.rerere.hugeicons.stroke.Calendar03
import me.rerere.hugeicons.stroke.Camera01
import me.rerere.hugeicons.stroke.ChartLineData01
import me.rerere.hugeicons.stroke.Files02
import me.rerere.hugeicons.stroke.Image02
import me.rerere.hugeicons.stroke.SmartPhone01
import me.rerere.hugeicons.stroke.Tap01
import me.rerere.hugeicons.stroke.Translate

enum class CapabilityActionCardId {
    ScreenTime,
    Calendar,
    PhoneUse,
    JsAndCharts,
    TranslateOrScan,
}

private data class CapabilityCardSpec(
    val id: CapabilityActionCardId,
    val icon: ImageVector,
    @param:StringRes val tagRes: Int,
    @param:StringRes val titleRes: Int,
)

@Composable
fun CapabilityActionCardsRow(
    onCardClick: (CapabilityActionCardId) -> Unit,
    modifier: Modifier = Modifier,
    phoneUseSupported: Boolean = PhoneUseManager.isSupported,
) {
    val cards = remember(phoneUseSupported) {
        buildList {
            add(
                CapabilityCardSpec(
                    id = CapabilityActionCardId.ScreenTime,
                    icon = HugeIcons.SmartPhone01,
                    tagRes = R.string.capability_card_screen_time_tag,
                    titleRes = R.string.capability_card_screen_time_title,
                )
            )
            add(
                CapabilityCardSpec(
                    id = CapabilityActionCardId.Calendar,
                    icon = HugeIcons.Calendar03,
                    tagRes = R.string.capability_card_calendar_tag,
                    titleRes = R.string.capability_card_calendar_title,
                )
            )
            if (phoneUseSupported) {
                add(
                    CapabilityCardSpec(
                        id = CapabilityActionCardId.PhoneUse,
                        icon = HugeIcons.Tap01,
                        tagRes = R.string.capability_card_phone_use_tag,
                        titleRes = R.string.capability_card_phone_use_title,
                    )
                )
            }
            add(
                CapabilityCardSpec(
                    id = CapabilityActionCardId.JsAndCharts,
                    icon = HugeIcons.ChartLineData01,
                    tagRes = R.string.capability_card_js_charts_tag,
                    titleRes = R.string.capability_card_js_charts_title,
                )
            )
            add(
                CapabilityCardSpec(
                    id = CapabilityActionCardId.TranslateOrScan,
                    icon = HugeIcons.Translate,
                    tagRes = R.string.capability_card_translate_scan_tag,
                    titleRes = R.string.capability_card_translate_scan_title,
                )
            )
        }
    }

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(cards, key = { it.id.name }) { card ->
            CapabilityActionCard(
                spec = card,
                onClick = { onCardClick(card.id) },
            )
        }
    }
}

@Composable
private fun CapabilityActionCard(
    spec: CapabilityCardSpec,
    onClick: () -> Unit,
) {
    val tokens = QloqTheme.tokens
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = tokens.surfaceLayer2,
        tonalElevation = 0.dp,
        modifier = Modifier.width(164.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = null,
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(spec.tagRes),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = GeistSansFontFamily,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                    ),
                    color = tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(spec.titleRes),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = GeistSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                ),
                color = tokens.textPrimary,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun TranslateOrScanSheet(
    onOpenTranslator: () -> Unit,
    onScanCamera: () -> Unit,
    onScanPhoto: () -> Unit,
    onScanFile: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = QloqTheme.tokens
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        shape = QloqSheetShape,
        containerColor = tokens.surfaceLayer1,
        contentColor = tokens.textPrimary,
        dragHandle = { QloqSheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.translate_scan_sheet_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = GeistSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = tokens.textPrimary,
                )
                Text(
                    text = stringResource(R.string.translate_scan_sheet_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = GeistSansFontFamily,
                    ),
                    color = tokens.textSecondary,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SheetOptionRow(
                    icon = HugeIcons.Translate,
                    title = stringResource(R.string.translate_scan_sheet_open_translator),
                    subtitle = stringResource(R.string.translate_scan_sheet_open_translator_desc),
                    onClick = onOpenTranslator,
                )
                Spacer(modifier = Modifier.height(4.dp))
                SheetOptionRow(
                    icon = HugeIcons.Camera01,
                    title = stringResource(R.string.translate_scan_sheet_scan_camera),
                    subtitle = stringResource(R.string.translate_scan_sheet_scan_camera_desc),
                    onClick = onScanCamera,
                )
                SheetOptionRow(
                    icon = HugeIcons.Image02,
                    title = stringResource(R.string.translate_scan_sheet_scan_photo),
                    subtitle = stringResource(R.string.translate_scan_sheet_scan_photo_desc),
                    onClick = onScanPhoto,
                )
                SheetOptionRow(
                    icon = HugeIcons.Files02,
                    title = stringResource(R.string.translate_scan_sheet_scan_file),
                    subtitle = stringResource(R.string.translate_scan_sheet_scan_file_desc),
                    onClick = onScanFile,
                )
            }
        }
    }
}

@Composable
private fun SheetOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val tokens = QloqTheme.tokens
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = tokens.surfaceLayer2,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.textPrimary,
                modifier = Modifier.size(20.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = GeistSansFontFamily,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = GeistSansFontFamily,
                    ),
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = HugeIcons.ArrowRight01,
                contentDescription = null,
                tint = tokens.textMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
