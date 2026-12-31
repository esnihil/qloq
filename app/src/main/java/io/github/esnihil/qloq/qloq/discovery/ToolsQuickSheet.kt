package io.github.esnihil.qloq.qloq.discovery

import android.Manifest
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.Screen
import io.github.esnihil.qloq.ai.provider.BuiltInTools
import io.github.esnihil.qloq.ai.provider.Model
import io.github.esnihil.qloq.ai.provider.supportsBuiltInSearch
import io.github.esnihil.qloq.data.ai.mcp.McpServerConfig
import io.github.esnihil.qloq.data.ai.tools.local.LocalToolOption
import io.github.esnihil.qloq.data.datastore.LEARNING_MODE_INJECTION_ID
import io.github.esnihil.qloq.data.datastore.Settings
import io.github.esnihil.qloq.data.datastore.SettingsStore
import io.github.esnihil.qloq.data.datastore.findProvider
import io.github.esnihil.qloq.data.model.Assistant
import io.github.esnihil.qloq.data.repository.WorkspaceRepository
import io.github.esnihil.qloq.phoneuse.PhoneUseManager
import io.github.esnihil.qloq.phoneuse.isFloatingChatWindowOn
import io.github.esnihil.qloq.phoneuse.isPhoneUseCheckedInSystem
import io.github.esnihil.qloq.qloq.design.QloqTheme
import io.github.esnihil.qloq.ui.components.ai.QloqSheetDragHandle
import io.github.esnihil.qloq.ui.components.ai.QloqSheetShape
import io.github.esnihil.qloq.ui.components.ai.WorkspaceSelectSheet
import io.github.esnihil.qloq.ui.components.ui.permission.PermissionInfo
import io.github.esnihil.qloq.ui.components.ui.permission.PermissionManager
import io.github.esnihil.qloq.ui.components.ui.permission.rememberPermissionState
import io.github.esnihil.qloq.ui.context.LocalNavController
import io.github.esnihil.qloq.ui.context.LocalToaster
import io.github.esnihil.qloq.ui.theme.GeistSansFontFamily
import io.github.esnihil.qloq.ui.toast.ToastType
import io.github.esnihil.qloq.utils.hasUsageStatsPermission
import io.github.esnihil.qloq.utils.openAccessibilitySettings
import io.github.esnihil.qloq.utils.openUsageAccessSettings
import kotlin.uuid.Uuid
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.ArrowRight01
import me.rerere.hugeicons.stroke.Calendar03
import me.rerere.hugeicons.stroke.ChartLineData01
import me.rerere.hugeicons.stroke.ClipboardPaste
import me.rerere.hugeicons.stroke.Codesandbox
import me.rerere.hugeicons.stroke.GlobalSearch
import me.rerere.hugeicons.stroke.GraduationCap
import me.rerere.hugeicons.stroke.JavaScript
import me.rerere.hugeicons.stroke.Plug01
import me.rerere.hugeicons.stroke.Settings03
import me.rerere.hugeicons.stroke.SmartPhone01
import me.rerere.hugeicons.stroke.Tap01
import org.koin.compose.koinInject

private val QuickSheetRowShape = RoundedCornerShape(14.dp)

@Composable
fun ToolsQuickSheet(
    settings: Settings,
    assistant: Assistant,
    chatModel: Model?,
    onUpdateAssistant: (Assistant) -> Unit,
    onUpdateSearch: (enableWebSearch: Boolean, builtInSearch: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = QloqTheme.tokens
    val context = LocalContext.current
    val toaster = LocalToaster.current
    val navController = LocalNavController.current
    val settingsStore: SettingsStore = koinInject()
    val workspaceRepository: WorkspaceRepository = koinInject()
    val workspaces by workspaceRepository.listFlow().collectAsState(initial = emptyList())
    var showWorkspaceSelectSheet by remember { mutableStateOf(false) }

    val phoneUseSupported = PhoneUseManager.isSupported
    val phoneUseManager: PhoneUseManager = koinInject()
    val phoneUseServiceOn = phoneUseManager.controller.collectAsStateWithLifecycle().value != null
    var phoneUseCheckedInSystem by remember {
        mutableStateOf(if (phoneUseSupported) isPhoneUseCheckedInSystem(context) else false)
    }
    if (phoneUseSupported) {
        LifecycleResumeEffect(Unit) {
            phoneUseCheckedInSystem = isPhoneUseCheckedInSystem(context)
            onPauseOrDispose {}
        }
    }
    val phoneUseServiceStopped = phoneUseSupported && !phoneUseServiceOn && phoneUseCheckedInSystem

    val screenTimePermissionText =
        stringResource(R.string.assistant_page_local_tools_screen_time_permission_required)
    val floatingWindowRequiredText =
        stringResource(R.string.assistant_page_local_tools_phone_use_floating_window_required)
    val enableServiceText =
        stringResource(R.string.assistant_page_local_tools_phone_use_enable_service)
    val restartServiceText =
        stringResource(R.string.assistant_page_local_tools_phone_use_restart_service)

    var pendingCalendarEnable by remember { mutableStateOf(false) }
    val calendarPermissionState = rememberPermissionState(
        permissions = setOf(
            PermissionInfo(
                permission = Manifest.permission.READ_CALENDAR,
                displayName = { Text(stringResource(R.string.permission_calendar_read)) },
                usage = { Text(stringResource(R.string.permission_calendar_read_desc)) },
                required = true,
            ),
            PermissionInfo(
                permission = Manifest.permission.WRITE_CALENDAR,
                displayName = { Text(stringResource(R.string.permission_calendar_write)) },
                usage = { Text(stringResource(R.string.permission_calendar_write_desc)) },
                required = true,
            ),
        )
    )
    PermissionManager(permissionState = calendarPermissionState)

    LaunchedEffect(calendarPermissionState.allPermissionsGranted, pendingCalendarEnable) {
        if (pendingCalendarEnable && calendarPermissionState.allPermissionsGranted) {
            pendingCalendarEnable = false
            if (LocalToolOption.Calendar !in assistant.localTools) {
                onUpdateAssistant(assistant.copy(localTools = assistant.localTools + LocalToolOption.Calendar))
            }
        }
    }

    fun toggleLocalTool(option: LocalToolOption, enabled: Boolean) {
        if (enabled && option == LocalToolOption.PhoneUse && phoneUseSupported) {
            if (!isFloatingChatWindowOn(context, settingsStore.settingsFlow.value)) {
                toaster.show(message = floatingWindowRequiredText, type = ToastType.Warning)
                onDismiss()
                navController.navigate(Screen.SettingPreferencesNotification)
                return
            }
            if (!phoneUseServiceOn) {
                toaster.show(
                    message = if (phoneUseServiceStopped) restartServiceText else enableServiceText,
                    type = ToastType.Warning,
                )
                context.openAccessibilitySettings()
            }
        }
        if (enabled && option == LocalToolOption.ScreenTime && !context.hasUsageStatsPermission()) {
            toaster.show(message = screenTimePermissionText, type = ToastType.Warning)
            context.openUsageAccessSettings()
        }
        if (enabled && option == LocalToolOption.Calendar && !calendarPermissionState.allPermissionsGranted) {
            pendingCalendarEnable = true
            calendarPermissionState.requestPermissions()
            return
        }
        val updated = if (enabled) {
            (assistant.localTools + option).distinct()
        } else {
            assistant.localTools - option
        }
        onUpdateAssistant(assistant.copy(localTools = updated))
    }

    val activeCount = ActiveToolsCounter.count(
        assistant = assistant,
        chatModel = chatModel,
        phoneUseSupported = phoneUseSupported,
    )
    val webSearchActive = ActiveToolsCounter.isWebSearchActive(assistant, chatModel)
    val currentService = settings.searchServices.getOrNull(settings.searchServiceSelected)
    val supportsBuiltInSearch = chatModel?.findProvider(settings.providers)?.supportsBuiltInSearch == true
    val isBuiltInSearchActive = chatModel?.tools?.contains(BuiltInTools.Search) == true
    val learningModeEnabled = ActiveToolsCounter.isLearningModeEnabled(assistant)
    val boundWorkspace = remember(workspaces, assistant.workspaceId) {
        workspaces.find { it.id == assistant.workspaceId?.toString() }
    }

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
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.tools_quick_sheet_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = GeistSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = tokens.textPrimary,
                )
                val motionScheme = MaterialTheme.motionScheme
                AnimatedContent(
                    targetState = activeCount,
                    transitionSpec = {
                        fadeIn(motionScheme.defaultEffectsSpec()) togetherWith
                            fadeOut(motionScheme.fastEffectsSpec())
                    },
                    label = "ToolsQuickSheetActiveCount",
                ) { count ->
                    Text(
                        text = if (count > 0) {
                            stringResource(R.string.tools_quick_sheet_active_count, count)
                        } else {
                            stringResource(R.string.tools_quick_sheet_none_active)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = GeistSansFontFamily,
                            fontFeatureSettings = "tnum",
                        ),
                        color = tokens.textSecondary,
                    )
                }
            }

            // 1. Web Search
            QuickSheetSection(title = stringResource(R.string.tools_quick_sheet_section_search)) {
                val searchSubtitle = when {
                    isBuiltInSearchActive -> stringResource(R.string.search_picker_model_title)
                    webSearchActive -> currentService?.displayName
                        ?: stringResource(R.string.search_picker_local_title)

                    else -> currentService?.displayName
                        ?: stringResource(R.string.tools_quick_sheet_web_search_configure)
                }
                QuickSheetSwitchRow(
                    icon = HugeIcons.GlobalSearch,
                    title = stringResource(R.string.tools_quick_sheet_web_search_title),
                    subtitle = searchSubtitle,
                    checked = webSearchActive,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            val useBuiltIn = supportsBuiltInSearch && settings.searchServices.isEmpty()
                            onUpdateSearch(!useBuiltIn, useBuiltIn)
                        } else {
                            onUpdateSearch(false, false)
                        }
                    },
                    trailingExtra = {
                        IconButton(
                            onClick = {
                                onDismiss()
                                navController.navigate(Screen.SettingSearch)
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = HugeIcons.Settings03,
                                contentDescription = stringResource(R.string.tools_quick_sheet_web_search_configure),
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                )
            }

            // 2. Local Tools (+ 3. Phone Use strictly guarded)
            QuickSheetSection(title = stringResource(R.string.tools_quick_sheet_section_local_tools)) {
                QuickSheetSwitchRow(
                    icon = HugeIcons.Calendar03,
                    title = stringResource(R.string.tools_quick_sheet_calendar_title),
                    subtitle = stringResource(R.string.tools_quick_sheet_calendar_desc),
                    checked = LocalToolOption.Calendar in assistant.localTools,
                    onCheckedChange = { toggleLocalTool(LocalToolOption.Calendar, it) },
                )
                QuickSheetSwitchRow(
                    icon = HugeIcons.SmartPhone01,
                    title = stringResource(R.string.tools_quick_sheet_screen_time_title),
                    subtitle = stringResource(R.string.tools_quick_sheet_screen_time_desc),
                    checked = LocalToolOption.ScreenTime in assistant.localTools,
                    onCheckedChange = { toggleLocalTool(LocalToolOption.ScreenTime, it) },
                )
                QuickSheetSwitchRow(
                    icon = HugeIcons.ClipboardPaste,
                    title = stringResource(R.string.tools_quick_sheet_clipboard_title),
                    subtitle = stringResource(R.string.tools_quick_sheet_clipboard_desc),
                    checked = LocalToolOption.Clipboard in assistant.localTools,
                    onCheckedChange = { toggleLocalTool(LocalToolOption.Clipboard, it) },
                )
                QuickSheetSwitchRow(
                    icon = HugeIcons.JavaScript,
                    title = stringResource(R.string.tools_quick_sheet_javascript_title),
                    subtitle = stringResource(R.string.tools_quick_sheet_javascript_desc),
                    checked = LocalToolOption.JavascriptEngine in assistant.localTools,
                    onCheckedChange = { toggleLocalTool(LocalToolOption.JavascriptEngine, it) },
                )
                QuickSheetSwitchRow(
                    icon = HugeIcons.ChartLineData01,
                    title = stringResource(R.string.tools_quick_sheet_charts_title),
                    subtitle = stringResource(R.string.tools_quick_sheet_charts_desc),
                    checked = LocalToolOption.ChartDisplay in assistant.localTools,
                    onCheckedChange = { toggleLocalTool(LocalToolOption.ChartDisplay, it) },
                )
                if (phoneUseSupported) {
                    val phoneUseEnabled = LocalToolOption.PhoneUse in assistant.localTools
                    val phoneUseSubtitle = when {
                        phoneUseEnabled && phoneUseServiceStopped ->
                            stringResource(R.string.assistant_page_local_tools_phone_use_restart_service)

                        phoneUseEnabled && !phoneUseServiceOn ->
                            stringResource(R.string.assistant_page_local_tools_phone_use_enable_service)

                        else -> stringResource(R.string.tools_quick_sheet_phone_use_desc)
                    }
                    QuickSheetSwitchRow(
                        icon = HugeIcons.Tap01,
                        title = stringResource(R.string.tools_quick_sheet_phone_use_title),
                        subtitle = phoneUseSubtitle,
                        subtitleIsError = phoneUseEnabled && !phoneUseServiceOn,
                        checked = phoneUseEnabled,
                        onCheckedChange = { toggleLocalTool(LocalToolOption.PhoneUse, it) },
                    )
                }
            }

            // 4. MCP Servers
            QuickSheetSection(title = stringResource(R.string.tools_quick_sheet_section_mcp)) {
                if (settings.mcpServers.isEmpty()) {
                    QuickSheetActionRow(
                        icon = HugeIcons.Plug01,
                        title = stringResource(R.string.tools_quick_sheet_mcp_add),
                        subtitle = stringResource(R.string.tools_quick_sheet_mcp_add_desc),
                        onClick = {
                            onDismiss()
                            navController.navigate(Screen.SettingMcp)
                        },
                    )
                } else {
                    settings.mcpServers.forEach { server: McpServerConfig ->
                        val selected = server.id in assistant.mcpServers
                        val serverEnabled = server.commonOptions.enable
                        val subtitle = when {
                            !serverEnabled -> stringResource(R.string.tools_quick_sheet_mcp_disabled)
                            server.commonOptions.tools.isNotEmpty() -> stringResource(
                                R.string.tools_quick_sheet_mcp_tools_count,
                                server.commonOptions.tools.size,
                            )

                            else -> null
                        }
                        QuickSheetSwitchRow(
                            icon = HugeIcons.Plug01,
                            title = server.commonOptions.name,
                            subtitle = subtitle,
                            checked = selected,
                            onCheckedChange = { enabled ->
                                val next = if (enabled) {
                                    assistant.mcpServers + server.id
                                } else {
                                    assistant.mcpServers - server.id
                                }
                                onUpdateAssistant(assistant.copy(mcpServers = next))
                            },
                        )
                    }
                }
            }

            // 5. Workspace
            QuickSheetSection(title = stringResource(R.string.tools_quick_sheet_section_workspace)) {
                if (workspaces.isEmpty()) {
                    QuickSheetActionRow(
                        icon = HugeIcons.Codesandbox,
                        title = stringResource(R.string.tools_quick_sheet_workspace_setup),
                        subtitle = stringResource(R.string.tools_quick_sheet_workspace_setup_desc),
                        onClick = {
                            onDismiss()
                            navController.navigate(Screen.Workspaces)
                        },
                    )
                } else {
                    QuickSheetSwitchRow(
                        icon = HugeIcons.Codesandbox,
                        title = stringResource(R.string.tools_quick_sheet_workspace_title),
                        subtitle = boundWorkspace?.name
                            ?: stringResource(R.string.tools_quick_sheet_workspace_unbound),
                        checked = boundWorkspace != null,
                        onRowClick = { showWorkspaceSelectSheet = true },
                        onCheckedChange = { enabled ->
                            if (!enabled) {
                                onUpdateAssistant(assistant.copy(workspaceId = null))
                            } else if (workspaces.size == 1) {
                                onUpdateAssistant(assistant.copy(workspaceId = Uuid.parse(workspaces.first().id)))
                            } else {
                                showWorkspaceSelectSheet = true
                            }
                        },
                    )
                }
            }

            // 6. Learning Mode
            QuickSheetSection(title = stringResource(R.string.tools_quick_sheet_section_modes)) {
                QuickSheetSwitchRow(
                    icon = HugeIcons.GraduationCap,
                    title = stringResource(R.string.tools_quick_sheet_learning_mode_title),
                    subtitle = stringResource(R.string.tools_quick_sheet_learning_mode_desc),
                    checked = learningModeEnabled,
                    onCheckedChange = { enabled ->
                        val nextIds = if (enabled) {
                            assistant.modeInjectionIds + LEARNING_MODE_INJECTION_ID
                        } else {
                            assistant.modeInjectionIds - LEARNING_MODE_INJECTION_ID
                        }
                        onUpdateAssistant(assistant.copy(modeInjectionIds = nextIds))
                    },
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }

    if (showWorkspaceSelectSheet) {
        WorkspaceSelectSheet(
            assistant = assistant,
            workspaces = workspaces,
            onSelect = { workspaceId ->
                val newId = workspaceId?.let { Uuid.parse(it) }
                if (newId != assistant.workspaceId) {
                    onUpdateAssistant(assistant.copy(workspaceId = newId))
                }
                showWorkspaceSelectSheet = false
            },
            onManage = {
                showWorkspaceSelectSheet = false
                onDismiss()
                navController.navigate(Screen.Workspaces)
            },
            onDismiss = { showWorkspaceSelectSheet = false },
        )
    }
}

@Composable
private fun QuickSheetSection(
    title: String,
    content: @Composable () -> Unit,
) {
    val tokens = QloqTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = GeistSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
            ),
            color = tokens.textMuted,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            content()
        }
    }
}

@Composable
private fun QuickSheetSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    subtitleIsError: Boolean = false,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onRowClick: (() -> Unit)? = null,
    trailingExtra: (@Composable () -> Unit)? = null,
) {
    val tokens = QloqTheme.tokens
    Surface(
        onClick = onRowClick ?: { onCheckedChange(!checked) },
        shape = QuickSheetRowShape,
        color = tokens.surfaceLayer2,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val iconTint by animateColorAsState(
                targetValue = if (checked) tokens.textPrimary else tokens.textSecondary,
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "QuickSheetIconTint",
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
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
                if (!subtitle.isNullOrBlank()) {
                    val subtitleColor by animateColorAsState(
                        targetValue = if (subtitleIsError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            tokens.textSecondary
                        },
                        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                        label = "QuickSheetSubtitleColor",
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = GeistSansFontFamily,
                        ),
                        color = subtitleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            trailingExtra?.invoke()
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}

@Composable
private fun QuickSheetActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    val tokens = QloqTheme.tokens
    Surface(
        onClick = onClick,
        shape = QuickSheetRowShape,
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
                if (!subtitle.isNullOrBlank()) {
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
