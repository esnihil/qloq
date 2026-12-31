package io.github.esnihil.qloq.ui.pages.chat

import android.Manifest
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowDpSize
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.esnihil.qloq.ui.components.QloqConfirmDialog
import io.github.esnihil.qloq.ui.toast.ToastType
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import io.github.esnihil.qloq.ai.provider.Model
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Delete01
import me.rerere.hugeicons.stroke.LeftToRightListBullet
import me.rerere.hugeicons.stroke.Menu03
import me.rerere.hugeicons.stroke.MessageAdd01
import me.rerere.hugeicons.stroke.MoreHorizontal
import me.rerere.hugeicons.stroke.Share04
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.Screen
import io.github.esnihil.qloq.data.ai.tools.local.LocalToolOption
import io.github.esnihil.qloq.data.datastore.ChatScrollMode
import io.github.esnihil.qloq.data.datastore.DisplaySetting
import io.github.esnihil.qloq.data.datastore.Settings
import io.github.esnihil.qloq.data.datastore.findProvider
import io.github.esnihil.qloq.data.datastore.getSelectedASRProvider
import io.github.esnihil.qloq.data.model.Assistant
import io.github.esnihil.qloq.data.model.Conversation
import io.github.esnihil.qloq.data.repository.WorkspaceRepository
import io.github.esnihil.qloq.phoneuse.PhoneUseManager
import io.github.esnihil.qloq.phoneuse.isFloatingChatWindowOn
import io.github.esnihil.qloq.phoneuse.isPhoneUseCheckedInSystem
import io.github.esnihil.qloq.qloq.discovery.CapabilityActionCardId
import io.github.esnihil.qloq.qloq.discovery.TranslateOrScanSheet
import io.github.esnihil.qloq.service.BackgroundShellStatus
import io.github.esnihil.qloq.service.ChatError
import io.github.esnihil.qloq.service.SessionActivity
import io.github.esnihil.qloq.ui.components.ai.BackgroundTasksSheet
import io.github.esnihil.qloq.ui.components.ai.ChatAttachmentPickerActions
import io.github.esnihil.qloq.ui.components.ai.ChatTopBarCapsule
import io.github.esnihil.qloq.ui.components.ai.ChatInput
import io.github.esnihil.qloq.ui.components.ai.FilesPicker
import io.github.esnihil.qloq.ui.components.ai.SearchMode
import io.github.esnihil.qloq.ui.components.ai.completion.WorkspaceCompletionProvider
import io.github.esnihil.qloq.ui.components.ai.rememberChatAttachmentPickerActions
import io.github.esnihil.qloq.ui.components.nav.QloqPushDrawer
import io.github.esnihil.qloq.ui.components.nav.rememberQloqPushDrawerState
import io.github.esnihil.qloq.ui.components.ui.permission.PermissionInfo
import io.github.esnihil.qloq.ui.components.ui.permission.PermissionManager
import io.github.esnihil.qloq.ui.components.ui.permission.rememberPermissionState
import io.github.esnihil.qloq.ui.context.LocalNavController
import io.github.esnihil.qloq.ui.context.LocalToaster
import io.github.esnihil.qloq.ui.context.Navigator
import io.github.esnihil.qloq.ui.hooks.ChatInputState
import io.github.esnihil.qloq.utils.base64Decode
import io.github.esnihil.qloq.utils.hasUsageStatsPermission
import io.github.esnihil.qloq.utils.navigateToChatPage
import io.github.esnihil.qloq.utils.openAccessibilitySettings
import io.github.esnihil.qloq.utils.openUsageAccessSettings
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf
import kotlin.uuid.Uuid

@Composable
fun ChatPage(id: Uuid, text: String?, files: List<Uri>, nodeId: Uuid? = null) {
    val vm: ChatVM = koinViewModel(
        parameters = {
            parametersOf(id.toString())
        }
    )
    val navController = LocalNavController.current
    val scope = rememberCoroutineScope()

    val setting by vm.settings.collectAsStateWithLifecycle()
    val conversation by vm.conversation.collectAsStateWithLifecycle()
    val loadingJob by vm.conversationJob.collectAsStateWithLifecycle()
    val processingStatus by vm.processingStatus.collectAsStateWithLifecycle()
    val currentChatModel by vm.currentChatModel.collectAsStateWithLifecycle()
    val assistant by vm.assistant.collectAsStateWithLifecycle()
    val errors by vm.errors.collectAsStateWithLifecycle()

    // 新会话发出第一条消息前，跟随抽屉当前选中的文件夹（#2133）
    val drawerVm: ChatDrawerVM = koinViewModel(viewModelStoreOwner = LocalContext.current as ComponentActivity)
    val selectedFolderId by drawerVm.selectedFolderId.collectAsStateWithLifecycle()
    LaunchedEffect(selectedFolderId) {
        vm.updateDraftFolder(selectedFolderId)
    }

    val drawerState = rememberQloqPushDrawerState()

    val windowAdaptiveInfo = currentWindowDpSize()
    val isBigScreen =
        windowAdaptiveInfo.width > windowAdaptiveInfo.height && windowAdaptiveInfo.width >= 1100.dp

    // 进入大屏（永久抽屉）模式时重置抽屉状态为关闭，
    // 避免从横屏旋转回竖屏后，模态抽屉残留为打开状态且无法关闭（#1304）
    LaunchedEffect(isBigScreen) {
        if (isBigScreen && drawerState.isOpen) {
            drawerState.snapToClosed()
        }
    }

    val startVoiceMode = rememberVoiceModeStarter(vm, setting)

    val inputState = vm.inputState

    // 处理传入的 files 和 text 参数，和草稿的先后由 VM 决定
    LaunchedEffect(files, text) {
        vm.applyIncomingContent(files, text?.base64Decode())
    }

    val chatListState = rememberLazyListState()
    LaunchedEffect(nodeId, conversation.messageNodes.size) {
        if (!vm.chatListInitialized && conversation.messageNodes.isNotEmpty()) {
            if (nodeId != null) {
                val index = conversation.messageNodes.indexOfFirst { it.id == nodeId }
                if (index >= 0) {
                    chatListState.scrollToItem(index)
                }
            } else {
                chatListState.requestScrollToItem(conversation.currentMessages.size + 5)
            }
            vm.chatListInitialized = true
        }
    }

    when {
        isBigScreen -> {
            PermanentNavigationDrawer(
                drawerContent = {
                    ChatDrawerContent(
                        navController = navController,
                        current = conversation,
                        vm = vm,
                        settings = setting,
                        isPermanent = true,
                    )
                }
            ) {
                ChatPageContent(
                    onStartVoiceMode = startVoiceMode,
                    inputState = inputState,
                    loadingJob = loadingJob,
                    processingStatus = processingStatus,
                    setting = setting,
                    conversation = conversation,
                    onOpenDrawer = {},
                    navController = navController,
                    vm = vm,
                    chatListState = chatListState,
                    assistant = assistant,
                    currentChatModel = currentChatModel,
                    bigScreen = true,
                    errors = errors,
                    onDismissError = { vm.dismissError(it) },
                    onClearAllErrors = { vm.clearAllErrors() },
                )
            }
        }

        else -> {
            QloqPushDrawer(
                state = drawerState,
                drawerContent = {
                    ChatDrawerContent(
                        navController = navController,
                        current = conversation,
                        vm = vm,
                        settings = setting,
                        isPermanent = false,
                        onCloseDrawer = {
                            scope.launch { drawerState.close() }
                        },
                    )
                }
            ) {
                ChatPageContent(
                    onStartVoiceMode = startVoiceMode,
                    inputState = inputState,
                    loadingJob = loadingJob,
                    processingStatus = processingStatus,
                    setting = setting,
                    conversation = conversation,
                    onOpenDrawer = {
                        scope.launch { drawerState.open() }
                    },
                    navController = navController,
                    vm = vm,
                    chatListState = chatListState,
                    assistant = assistant,
                    currentChatModel = currentChatModel,
                    bigScreen = false,
                    errors = errors,
                    onDismissError = { vm.dismissError(it) },
                    onClearAllErrors = { vm.clearAllErrors() },
                )
            }
        }
    }
}

@Composable
private fun ChatPageContent(
    onStartVoiceMode: () -> Unit,
    inputState: ChatInputState,
    loadingJob: Job?,
    processingStatus: String? = null,
    setting: Settings,
    bigScreen: Boolean,
    conversation: Conversation,
    onOpenDrawer: () -> Unit,
    navController: Navigator,
    vm: ChatVM,
    chatListState: LazyListState,
    assistant: Assistant,
    currentChatModel: Model?,
    errors: List<ChatError>,
    onDismissError: (Uuid) -> Unit,
    onClearAllErrors: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val toaster = LocalToaster.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val workspaceRepository: WorkspaceRepository = koinInject()
    val phoneUseManager: PhoneUseManager = koinInject()
    val phoneUseSupported = PhoneUseManager.isSupported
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
    val sessionActivity by vm.sessionActivity.collectAsStateWithLifecycle()

    val inputFocusRequester = remember { FocusRequester() }
    var previewMode by rememberSaveable { mutableStateOf(false) }
    val selectionState = rememberChatSelectionState()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showTranslateOrScanSheet by remember { mutableStateOf(false) }
    val hazeState = rememberHazeState()
    var showFilesSheet by remember { mutableStateOf(false) }
    val attachmentPickerActions = rememberChatAttachmentPickerActions(
        inputState = inputState,
        setting = setting,
        onAttachmentAdded = { showFilesSheet = false },
    )

    val screenTimePermissionText =
        stringResource(R.string.assistant_page_local_tools_screen_time_permission_required)
    val screenTimePrompt = stringResource(R.string.capability_card_screen_time_prompt)
    val calendarPrompt = stringResource(R.string.capability_card_calendar_prompt)
    val phoneUsePrefill = stringResource(R.string.capability_card_phone_use_prefill)
    val jsChartsPrefill = stringResource(R.string.capability_card_js_charts_prefill)
    val translateScanPrefill = stringResource(R.string.capability_card_translate_scan_prefill)
    val floatingWindowRequiredText =
        stringResource(R.string.assistant_page_local_tools_phone_use_floating_window_required)
    val enableServiceText =
        stringResource(R.string.assistant_page_local_tools_phone_use_enable_service)
    val restartServiceText =
        stringResource(R.string.assistant_page_local_tools_phone_use_restart_service)

    fun prefillAndFocusComposer(text: String) {
        inputState.exitEditing()
        inputState.setMessageText(text)
        scope.launch {
            runCatching { inputFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    var pendingCalendarLaunch by remember { mutableStateOf(false) }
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

    val previewListState = rememberLazyListState()
    val chatScrollAnchor = remember(setting.displaySetting.chatScrollMode) {
        ChatScrollAnchorState(followReply = setting.displaySetting.chatScrollMode == ChatScrollMode.FOLLOW_REPLY)
    }

    LaunchedEffect(calendarPermissionState.allPermissionsGranted, pendingCalendarLaunch) {
        if (pendingCalendarLaunch && calendarPermissionState.allPermissionsGranted) {
            pendingCalendarLaunch = false
            if (currentChatModel != null) {
                chatScrollAnchor.anchorNextUserMessage(conversation.messageNodes)
                vm.armLocalToolAndSend(LocalToolOption.Calendar, calendarPrompt)
            } else {
                vm.updateAssistant(
                    assistant.copy(localTools = (assistant.localTools + LocalToolOption.Calendar).distinct())
                )
                prefillAndFocusComposer(calendarPrompt)
            }
        }
    }

    val completionProviders = remember(assistant.workspaceId, conversation.workspaceCwd, workspaceRepository) {
        assistant.workspaceId?.let { workspaceId ->
            listOf(
                WorkspaceCompletionProvider(
                    workspaceId = workspaceId.toString(),
                    repository = workspaceRepository,
                    currentCwd = conversation.workspaceCwd,
                )
            )
        }.orEmpty()
    }

    TTSAutoPlay(vm = vm, setting = setting, conversation = conversation)

    BackHandler(previewMode) {
        previewMode = false
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        // Dedicated opaque background haze source at zIndex = 0f so chatEdgeBlur and
        // chatInputHaze always have an opaque backdrop layer even without custom wallpaper.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState, zIndex = 0f)
                .background(MaterialTheme.colorScheme.background),
        ) {
            AssistantBackground(setting = setting, modifier = Modifier.fillMaxSize())
        }
        Scaffold(
            topBar = {
                TopBar(
                    hazeState = hazeState,
                    displaySetting = setting.displaySetting,
                    conversation = conversation,
                    bigScreen = bigScreen,
                    onOpenDrawer = onOpenDrawer,
                    previewMode = previewMode,
                    onNewChat = {
                        navigateToChatPage(navController)
                    },
                    onToggleOverview = {
                        selectionState.selecting = false
                        previewMode = !previewMode
                    },
                    onExport = {
                        // 跟消息上的分享一样进入多选，默认全选，用户可以再挑
                        previewMode = false
                        selectionState.start(conversation.messageNodes.map { it.id })
                    },
                    onDelete = {
                        showDeleteConfirm = true
                    },
                )
            },
            bottomBar = {
                val messageQueue by vm.messageQueue.collectAsStateWithLifecycle()
                val voiceState by vm.voiceSession.state.collectAsStateWithLifecycle()
                val smartDictationState by vm.smartDictation.state.collectAsStateWithLifecycle()
                val backgroundTasks by vm.backgroundTasks.collectAsStateWithLifecycle()
                DisposableEffect(vm.smartDictation) {
                    onDispose {
                        vm.smartDictation.release()
                    }
                }
                var showBackgroundTasks by remember { mutableStateOf(false) }
                if (showBackgroundTasks) {
                    BackgroundTasksSheet(
                        tasks = backgroundTasks,
                        onStop = vm::stopBackgroundTask,
                        onDismiss = { showBackgroundTasks = false },
                    )
                }
                ChatInput(
                    onStartVoiceMode = onStartVoiceMode,
                    voiceState = voiceState,
                    onStopVoiceMode = vm.voiceSession::stop,
                    smartDictationState = smartDictationState,
                    onStartSmartDictation = vm.smartDictation::start,
                    onStopSmartDictation = vm.smartDictation::stop,
                    onCancelSmartDictation = vm.smartDictation::cancel,
                    onAsrStatusChanged = vm.smartDictation::onAsrStatusChanged,
                    onApplyDictationUndo = vm.smartDictation::applyUndo,
                    onDismissDictationUndo = vm.smartDictation::dismissUndo,
                    onDictationTextChanged = vm.smartDictation::onUserTextChanged,
                    onConsumeDictationToast = vm.smartDictation::consumeToast,
                    state = inputState,
                    messageQueue = messageQueue,
                    onRemoveQueuedMessage = vm::removeQueuedMessage,
                    onBeginEditQueuedMessage = vm::beginEditQueuedMessage,
                    onFinishEditQueuedMessage = vm::finishEditQueuedMessage,
                    onResumeMessageQueue = vm::resumeMessageQueue,
                    runningBackgroundTasks = backgroundTasks.count { it.status == BackgroundShellStatus.RUNNING },
                    onShowBackgroundTasks = { showBackgroundTasks = true },
                    loading = loadingJob != null,
                    settings = setting,
                    assistant = assistant,
                    chatModel = currentChatModel,
                    hazeState = hazeState,
                    completionProviders = completionProviders,
                    onCancelClick = {
                        vm.stopGeneration()
                    },
                    onSendClick = {
                        if (currentChatModel == null) {
                            toaster.show("Please select a model first", type = ToastType.Error)
                            return@ChatInput
                        }
                        vm.smartDictation.onMessageSent()
                        if (inputState.isEditing()) {
                            vm.clearVoiceTurn(conversation.id)
                            vm.handleMessageEdit(
                                parts = inputState.getContents(),
                                messageId = inputState.editingMessage!!,
                            )
                        } else {
                            if (inputState.usedVoiceDictation) {
                                vm.markVoiceTurn(conversation.id)
                            } else {
                                vm.clearVoiceTurn(conversation.id)
                            }
                            chatScrollAnchor.anchorNextUserMessage(conversation.messageNodes)
                            vm.handleMessageSend(inputState.getContents())
                        }
                        inputState.clearInput()
                    },
                    onLongSendClick = {
                        vm.smartDictation.onMessageSent()
                        vm.clearVoiceTurn(conversation.id)
                        if (inputState.isEditing()) {
                            vm.handleMessageEdit(
                                parts = inputState.getContents(),
                                messageId = inputState.editingMessage!!,
                            )
                        } else {
                            chatScrollAnchor.anchorNextUserMessage(conversation.messageNodes)
                            vm.handleMessageSend(content = inputState.getContents(), answer = false)
                        }
                        inputState.clearInput()
                    },
                    onUpdateChatModel = vm::setChatModel,
                    onUpdateAssistant = vm::updateAssistant,
                    onUpdateSearch = vm::updateSearch,
                    inputFocusRequester = inputFocusRequester,
                    onMoreClick = {
                        showFilesSheet = true
                    },
                )
            },
            containerColor = Color.Transparent,
        ) { innerPadding ->
            ChatList(
                innerPadding = innerPadding,
                conversation = conversation,
                state = chatListState,
                previewListState = previewListState,
                selectionState = selectionState,
                scrollAnchor = chatScrollAnchor,
                loading = loadingJob != null,
                compressing = sessionActivity == SessionActivity.Compressing,
                processingStatus = processingStatus,
                previewMode = previewMode,
                onPreviewModeChange = { previewMode = it },
                settings = setting,
                hazeState = hazeState,
                errors = errors,
                onDismissError = onDismissError,
                onClearAllErrors = onClearAllErrors,
                onRegenerate = {
                    chatScrollAnchor.anchorTurnOf(conversation.messageNodes, it.id)
                    vm.regenerateAtMessage(it)
                },
                onEdit = {
                    inputState.editingMessage = it.id
                    inputState.setContents(it.parts)
                },
                onForkMessage = {
                    scope.launch {
                        val fork = vm.forkMessage(message = it)
                        navigateToChatPage(navController, chatId = fork.id)
                    }
                },
                onDelete = {
                    if (loadingJob != null) {
                        vm.showDeleteBlockedWhileGeneratingError()
                    } else {
                        vm.deleteMessage(it)
                    }
                },
                onUpdateMessage = { newNode ->
                    vm.selectMessageNode(newNode.id, newNode.selectIndex)
                },
                onClickSuggestion = { suggestion ->
                    inputState.exitEditing()
                    inputState.setMessageText(suggestion)
                },
                onCapabilityCardClick = { cardId ->
                    when (cardId) {
                        CapabilityActionCardId.ScreenTime -> {
                            if (!context.hasUsageStatsPermission()) {
                                vm.updateAssistant(
                                    assistant.copy(
                                        localTools = (assistant.localTools + LocalToolOption.ScreenTime).distinct()
                                    )
                                )
                                toaster.show(message = screenTimePermissionText, type = ToastType.Warning)
                                context.openUsageAccessSettings()
                            } else if (currentChatModel != null) {
                                chatScrollAnchor.anchorNextUserMessage(conversation.messageNodes)
                                vm.armLocalToolAndSend(LocalToolOption.ScreenTime, screenTimePrompt)
                            } else {
                                vm.updateAssistant(
                                    assistant.copy(
                                        localTools = (assistant.localTools + LocalToolOption.ScreenTime).distinct()
                                    )
                                )
                                prefillAndFocusComposer(screenTimePrompt)
                            }
                        }

                        CapabilityActionCardId.Calendar -> {
                            if (!calendarPermissionState.allPermissionsGranted) {
                                pendingCalendarLaunch = true
                                calendarPermissionState.requestPermissions()
                            } else if (currentChatModel != null) {
                                chatScrollAnchor.anchorNextUserMessage(conversation.messageNodes)
                                vm.armLocalToolAndSend(LocalToolOption.Calendar, calendarPrompt)
                            } else {
                                vm.updateAssistant(
                                    assistant.copy(
                                        localTools = (assistant.localTools + LocalToolOption.Calendar).distinct()
                                    )
                                )
                                prefillAndFocusComposer(calendarPrompt)
                            }
                        }

                        CapabilityActionCardId.PhoneUse -> {
                            if (!phoneUseSupported) return@ChatList
                            if (!isFloatingChatWindowOn(context, setting)) {
                                toaster.show(message = floatingWindowRequiredText, type = ToastType.Warning)
                                navController.navigate(Screen.SettingPreferencesNotification)
                                return@ChatList
                            }
                            if (!phoneUseServiceOn) {
                                vm.updateAssistant(
                                    assistant.copy(
                                        localTools = (assistant.localTools + LocalToolOption.PhoneUse).distinct()
                                    )
                                )
                                toaster.show(
                                    message = if (phoneUseServiceStopped) restartServiceText else enableServiceText,
                                    type = ToastType.Warning,
                                )
                                context.openAccessibilitySettings()
                                return@ChatList
                            }
                            vm.updateAssistant(
                                assistant.copy(
                                    localTools = (assistant.localTools + LocalToolOption.PhoneUse).distinct()
                                )
                            )
                            prefillAndFocusComposer(phoneUsePrefill)
                        }

                        CapabilityActionCardId.JsAndCharts -> {
                            vm.updateAssistant(
                                assistant.copy(
                                    localTools = (
                                        assistant.localTools +
                                            LocalToolOption.ChartDisplay +
                                            LocalToolOption.JavascriptEngine
                                        ).distinct()
                                )
                            )
                            prefillAndFocusComposer(jsChartsPrefill)
                        }

                        CapabilityActionCardId.TranslateOrScan -> {
                            showTranslateOrScanSheet = true
                        }
                    }
                },
                onTranslate = { message, locale ->
                    vm.translateMessage(message, locale)
                },
                onClearTranslation = { message ->
                    vm.clearTranslationField(message.id)
                },
                onJumpToMessage = { index ->
                    previewMode = false
                    scope.launch {
                        chatListState.requestScrollToItem(index)
                    }
                },
                onToolApproval = { toolCallId, approved, reason ->
                    vm.handleToolApproval(toolCallId, approved, reason)
                },
                onToolAnswer = { toolCallId, answer ->
                    vm.handleToolAnswer(toolCallId, answer)
                },
                onToggleFavorite = { node ->
                    vm.toggleMessageFavorite(node)
                },
                onConversationSystemPromptChange = { newPrompt ->
                    vm.updateConversationSystemPrompt(newPrompt)
                },
            )
        }

        QloqConfirmDialog(
            show = showDeleteConfirm,
            title = stringResource(R.string.confirm_delete),
            confirmText = stringResource(R.string.delete),
            dismissText = stringResource(R.string.cancel),
            onConfirm = {
                showDeleteConfirm = false
                scope.launch {
                    vm.deleteConversation(conversation).join()
                    navigateToChatPage(navController)
                }
            },
            onDismiss = { showDeleteConfirm = false },
            text = { Text(stringResource(R.string.chat_page_delete_conversation_confirm)) },
        )

        if (showFilesSheet) {
            ChatFilesPickerSheet(
                inputState = inputState,
                setting = setting,
                conversation = conversation,
                assistant = assistant,
                chatModel = currentChatModel,
                vm = vm,
                attachmentPickerActions = attachmentPickerActions,
                onStartVoiceMode = onStartVoiceMode,
                onDismiss = { showFilesSheet = false },
            )
        }

        if (showTranslateOrScanSheet) {
            fun prepareScanPrefill() {
                showTranslateOrScanSheet = false
                if (inputState.textContent.text.isBlank()) {
                    inputState.exitEditing()
                    inputState.setMessageText(translateScanPrefill)
                }
            }
            TranslateOrScanSheet(
                onOpenTranslator = {
                    showTranslateOrScanSheet = false
                    navController.navigate(Screen.Translator)
                },
                onScanCamera = {
                    prepareScanPrefill()
                    attachmentPickerActions.onTakePicture()
                },
                onScanPhoto = {
                    prepareScanPrefill()
                    attachmentPickerActions.onPickImage()
                },
                onScanFile = {
                    prepareScanPrefill()
                    attachmentPickerActions.onPickFile()
                },
                onDismiss = { showTranslateOrScanSheet = false },
            )
        }
    }
}

@Composable
private fun ChatFilesPickerSheet(
    inputState: ChatInputState,
    setting: Settings,
    conversation: Conversation,
    assistant: Assistant,
    chatModel: Model?,
    vm: ChatVM,
    attachmentPickerActions: ChatAttachmentPickerActions,
    onStartVoiceMode: () -> Unit,
    onDismiss: () -> Unit,
) {
    val voiceState by vm.voiceSession.state.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var showCompressDialog by remember { mutableStateOf(false) }

    fun dismissAll() {
        showCompressDialog = false
        onDismiss()
    }

    val filesSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    ModalBottomSheet(
        sheetState = filesSheetState,
        onDismissRequest = { dismissAll() },
    ) {
        FilesPicker(
            conversation = conversation,
            state = inputState,
            assistant = assistant,
            chatModel = chatModel,
            mcpManager = vm.mcpManager,
            onCompressContext = vm::handleCompressContext,
            onUpdateAssistant = vm::updateAssistant,
            onUpdateWorkspaceCwd = vm::updateWorkspaceCwd,
            onUpdateSearchMode = { mode ->
                vm.updateSearch(
                    enableWebSearch = mode == SearchMode.LOCAL,
                    builtInSearch = mode == SearchMode.BUILT_IN,
                )
            },
            onUpdateSearchService = { index ->
                vm.updateSettings { it.copy(searchServiceSelected = index) }
            },
            showCompressDialog = showCompressDialog,
            onShowCompressDialogChange = { showCompressDialog = it },
            onDismiss = { dismissAll() },
            onTakePic = attachmentPickerActions.onTakePicture,
            onPickImage = attachmentPickerActions.onPickImage,
            onPickVideo = attachmentPickerActions.onPickVideo,
            onPickAudio = attachmentPickerActions.onPickAudio,
            onPickFile = attachmentPickerActions.onPickFile,
            onSketch = attachmentPickerActions.onSketch,
            onStartVoiceMode = if (
                setting.getSelectedASRProvider()?.supportsServerVadVoiceMode == true &&
                voiceState.phase == VoicePhase.Off
            ) {
                {
                    dismissAll()
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onStartVoiceMode()
                }
            } else null,
        )
    }
}

@Composable
private fun TopBar(
    hazeState: dev.chrisbanes.haze.HazeState,
    displaySetting: DisplaySetting,
    conversation: Conversation,
    onOpenDrawer: () -> Unit,
    bigScreen: Boolean,
    previewMode: Boolean,
    onNewChat: () -> Unit,
    onToggleOverview: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    ChatTopBarCapsule(
        hazeState = hazeState,
        displaySetting = displaySetting,
        navigationIcon = if (!bigScreen) {
            {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = HugeIcons.Menu03,
                        contentDescription = "Messages",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        } else {
            null
        },
        actions = {
            if (conversation.messageNodes.isNotEmpty()) {
                IconButton(
                    onClick = onToggleOverview,
                    modifier = Modifier.size(width = 40.dp, height = 44.dp),
                ) {
                    Icon(
                        imageVector = HugeIcons.LeftToRightListBullet,
                        contentDescription = stringResource(R.string.chat_page_conversation_map),
                        tint = if (previewMode) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            IconButton(
                onClick = {
                    onNewChat()
                },
                modifier = Modifier.size(width = 40.dp, height = 44.dp),
            ) {
                Icon(
                    imageVector = HugeIcons.MessageAdd01,
                    contentDescription = "New Message",
                    modifier = Modifier.size(20.dp),
                )
            }
            ChatPageMenu(
                enabled = conversation.messageNodes.isNotEmpty(),
                onExport = onExport,
                onDelete = onDelete,
            )
        },
    )
}

// 顶栏右侧的会话菜单；空对话没有内容可导出或删除，菜单项全部置灰
@Composable
private fun ChatPageMenu(
    enabled: Boolean,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    @Composable
    fun MenuItem(
        text: String,
        icon: ImageVector,
        index: Int,
        count: Int,
        destructive: Boolean = false,
        onClick: () -> Unit,
    ) {
        DropdownMenuItem(
            text = { Text(text) },
            onClick = {
                expanded = false
                onClick()
            },
            shape = MenuDefaults.itemShape(index = index, count = count).shape,
            leadingIcon = { Icon(icon, contentDescription = null) },
            enabled = enabled,
            colors = if (destructive) {
                val errorColor = MaterialTheme.colorScheme.error
                MenuDefaults.itemColors(textColor = errorColor, leadingIconColor = errorColor)
            } else {
                MenuDefaults.itemColors()
            },
        )
    }

    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.size(width = 40.dp, height = 44.dp),
        ) {
            Icon(
                imageVector = HugeIcons.MoreHorizontal,
                contentDescription = stringResource(R.string.more_options),
                modifier = Modifier.size(20.dp),
            )
        }
        DropdownMenuPopup(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 0, count = 2)) {
                MenuItem(
                    text = stringResource(R.string.export_title),
                    icon = HugeIcons.Share04,
                    index = 0,
                    count = 1,
                    onClick = onExport,
                )
            }
            Spacer(Modifier.height(MenuDefaults.GroupSpacing))
            DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 1, count = 2)) {
                MenuItem(
                    text = stringResource(R.string.delete),
                    icon = HugeIcons.Delete01,
                    index = 0,
                    count = 1,
                    destructive = true,
                    onClick = onDelete,
                )
            }
        }
    }
}
