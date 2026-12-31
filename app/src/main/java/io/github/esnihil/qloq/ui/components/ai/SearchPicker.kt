package io.github.esnihil.qloq.ui.components.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import io.github.esnihil.qloq.ai.provider.BuiltInTools
import io.github.esnihil.qloq.ai.provider.Model
import io.github.esnihil.qloq.ai.provider.supportsBuiltInSearch
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.AiSearch02
import me.rerere.hugeicons.stroke.ArrowLeft01
import me.rerere.hugeicons.stroke.ArrowRight01
import me.rerere.hugeicons.stroke.GlobalSearch
import me.rerere.hugeicons.stroke.SearchRemove
import me.rerere.hugeicons.stroke.Settings03
import me.rerere.hugeicons.stroke.Tick02
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.Screen
import io.github.esnihil.qloq.data.datastore.Settings
import io.github.esnihil.qloq.data.datastore.findProvider
import io.github.esnihil.qloq.ui.components.ui.AutoAIIcon
import io.github.esnihil.qloq.ui.context.LocalNavController
import io.github.esnihil.qloq.ui.pages.setting.SearchAbilityTagLine
import io.github.esnihil.qloq.ui.theme.extendColors
import io.github.esnihil.qloq.search.SearchServiceOptions

enum class SearchMode {
    OFF,
    LOCAL,
    BUILT_IN,
}

internal fun searchModeOf(enableSearch: Boolean, model: Model?): SearchMode = when {
    // 模型已开启内置搜索（可能是不支持的模型残留的孤儿状态）
    model?.tools?.contains(BuiltInTools.Search) == true -> SearchMode.BUILT_IN
    enableSearch -> SearchMode.LOCAL
    else -> SearchMode.OFF
}

// 加号 sheet 里的联网搜索入口
@Composable
internal fun SearchPickerListItem(
    enableSearch: Boolean,
    settings: Settings,
    model: Model?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val mode = searchModeOf(enableSearch, model)
    val active = mode != SearchMode.OFF
    val currentService = settings.searchServices.getOrNull(settings.searchServiceSelected)
    val activeBlue = MaterialTheme.extendColors.blue6

    TonalPickerRow(
        active = active,
        onClick = onClick,
        modifier = modifier,
        leadingContent = {
            if (mode == SearchMode.LOCAL && currentService != null) {
                CompositionLocalProvider(LocalContentColor provides activeBlue) {
                    AutoAIIcon(
                        name = currentService.displayName,
                        modifier = Modifier.size(20.dp),
                        color = Color.Transparent,
                    )
                }
            } else {
                Icon(
                    imageVector = mode.icon(),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = if (active) activeBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        supportingContent = {
            Text(
                text = when (mode) {
                    SearchMode.OFF -> stringResource(R.string.search_picker_status_off)
                    SearchMode.LOCAL -> currentService?.displayName
                        ?: stringResource(R.string.search_picker_local_title)

                    SearchMode.BUILT_IN -> stringResource(R.string.search_picker_model_title)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Icon(
                imageVector = HugeIcons.ArrowRight01,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        Text(
            text = stringResource(R.string.use_web_search),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
            ),
        )
    }
}

// 联网搜索页，作为子页面嵌在加号 sheet 里
@Composable
internal fun SearchPickerPage(
    enableSearch: Boolean,
    settings: Settings,
    model: Model?,
    onUpdateSearchMode: (SearchMode) -> Unit,
    onSelectProvider: () -> Unit,
    onBack: () -> Unit,
    onDismissAll: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        SheetHeader(
            title = stringResource(R.string.use_web_search),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(HugeIcons.ArrowLeft01, contentDescription = stringResource(R.string.back))
                }
            },
        )
        SearchPicker(
            enableSearch = enableSearch,
            settings = settings,
            model = model,
            onUpdateSearchMode = onUpdateSearchMode,
            onSelectProvider = onSelectProvider,
            onDismiss = onDismissAll,
        )
    }
}

@Composable
private fun SearchPicker(
    enableSearch: Boolean,
    settings: Settings,
    model: Model?,
    onUpdateSearchMode: (SearchMode) -> Unit,
    onSelectProvider: () -> Unit,
    onDismiss: () -> Unit,
) {
    val navBackStack = LocalNavController.current

    val provider = model?.findProvider(settings.providers)
    val supportsBuiltInSearch = provider?.supportsBuiltInSearch == true
    val currentMode = searchModeOf(enableSearch, model)
    // 模型支持内置搜索，或已开启内置搜索（后者保证残留状态也能被关闭）时显示模型搜索选项
    val showModelSearch = model != null && (supportsBuiltInSearch || currentMode == SearchMode.BUILT_IN)
    val modes = buildList {
        add(SearchMode.OFF)
        add(SearchMode.LOCAL)
        if (showModelSearch) add(SearchMode.BUILT_IN)
    }

    val currentService = settings.searchServices.getOrNull(settings.searchServiceSelected)
    val activeBlue = MaterialTheme.extendColors.blue6

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .padding(bottom = 16.dp),
    ) {
        val enabled = currentMode != SearchMode.OFF
        // 子页面头部已经有标题，这里不再重复
        PickerValueHeader(
            title = null,
            value = currentMode,
            hint = when (currentMode) {
                SearchMode.OFF -> stringResource(R.string.search_picker_off_description)
                SearchMode.LOCAL -> stringResource(R.string.search_picker_local_description)
                SearchMode.BUILT_IN -> stringResource(R.string.search_picker_model_description)
            },
            modifier = Modifier.padding(bottom = 16.dp),
            label = {
                when (it) {
                    SearchMode.OFF -> stringResource(R.string.search_picker_status_off)
                    SearchMode.LOCAL -> stringResource(R.string.search_picker_local_title)
                    SearchMode.BUILT_IN -> stringResource(R.string.search_picker_model_title)
                }
            },
        ) {
            PickerHero(
                icon = currentMode.icon(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (enabled) activeBlue else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // 平铺式无边框 tonal 选择块
        val motionScheme = MaterialTheme.motionScheme
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            modes.fastForEach { mode ->
                val isSelected = mode == currentMode
                val iconTint by animateColorAsState(
                    targetValue = when {
                        isSelected && mode != SearchMode.OFF -> activeBlue
                        isSelected -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = motionScheme.defaultEffectsSpec(),
                    label = "search_mode_icon_tint",
                )
                val tileColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    animationSpec = motionScheme.defaultEffectsSpec(),
                    label = "search_mode_tile_bg",
                )
                val tileContentColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = motionScheme.defaultEffectsSpec(),
                    label = "search_mode_tile_fg",
                )
                Surface(
                    onClick = { if (!isSelected) onUpdateSearchMode(mode) },
                    shape = RoundedCornerShape(14.dp),
                    color = tileColor,
                    contentColor = tileContentColor,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 60.dp)
                        .semantics {
                            role = Role.RadioButton
                            selected = isSelected
                        },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = mode.icon(),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = iconTint,
                        )
                        Text(
                            text = when (mode) {
                                SearchMode.OFF -> stringResource(R.string.search_picker_off)
                                SearchMode.LOCAL -> stringResource(R.string.search_picker_local_title)
                                SearchMode.BUILT_IN -> stringResource(R.string.search_picker_model_title)
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 13.sp),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = currentMode == SearchMode.LOCAL,
            enter = expandVertically(motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()),
            exit = shrinkVertically(motionScheme.defaultSpatialSpec()) + fadeOut(motionScheme.fastEffectsSpec()),
        ) {
            TonalPickerRow(
                onClick = onSelectProvider,
                modifier = Modifier.padding(top = 10.dp),
                leadingContent = {
                    if (currentService != null) {
                        AutoAIIcon(
                            name = currentService.displayName,
                            modifier = Modifier.size(22.dp),
                            color = Color.Transparent,
                        )
                    } else {
                        Icon(
                            imageVector = HugeIcons.GlobalSearch,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                supportingContent = currentService?.let {
                    { SearchAbilityTagLine(options = it) }
                },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // 搜索设置只和本地搜索的服务商有关，跟着这一行一起出现
                        IconButton(
                            onClick = {
                                onDismiss()
                                navBackStack.navigate(Screen.SettingSearch)
                            }
                        ) {
                            Icon(
                                imageVector = HugeIcons.Settings03,
                                contentDescription = stringResource(R.string.search_picker_title),
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = HugeIcons.ArrowRight01,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            ) {
                Text(
                    text = currentService?.displayName
                        ?: stringResource(R.string.search_picker_select_provider),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                )
            }
        }
    }
}

private fun SearchMode.icon(): ImageVector = when (this) {
    SearchMode.OFF -> HugeIcons.SearchRemove
    SearchMode.LOCAL -> HugeIcons.GlobalSearch
    SearchMode.BUILT_IN -> HugeIcons.AiSearch02
}

@Composable
internal fun SearchProviderPicker(
    settings: Settings,
    onUpdateSearchService: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val visibleServices = remember(settings.searchServices) {
        settings.searchServices.withIndex().toList()
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.7f)
            .padding(horizontal = 16.dp),
    ) {
        SheetHeader(
            title = stringResource(R.string.search_picker_select_provider),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(HugeIcons.ArrowLeft01, contentDescription = stringResource(R.string.back))
                }
            },
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .selectableGroup(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(visibleServices, key = { it.index }) { indexedService ->
                val index = indexedService.index
                val service = indexedService.value
                val isSelected = settings.searchServiceSelected == index
                TonalPickerRow(
                    active = isSelected,
                    onClick = { onUpdateSearchService(index) },
                    modifier = Modifier.semantics {
                        role = Role.RadioButton
                        selected = isSelected
                    },
                    leadingContent = {
                        AutoAIIcon(
                            name = service.displayName,
                            modifier = Modifier.size(22.dp),
                            color = Color.Transparent,
                        )
                    },
                    supportingContent = {
                        SearchAbilityTagLine(options = service)
                    },
                    trailingContent = {
                        if (isSelected) {
                            Icon(
                                imageVector = HugeIcons.Tick02,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    },
                ) {
                    Text(
                        text = service.displayName,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                        ),
                    )
                }
            }
        }
    }
}
