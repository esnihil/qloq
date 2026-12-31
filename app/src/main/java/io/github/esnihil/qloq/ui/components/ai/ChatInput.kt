package io.github.esnihil.qloq.ui.components.ai

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.content.MediaType
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.content.hasMediaType
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collectLatest
import io.github.esnihil.qloq.ai.provider.Model
import io.github.esnihil.qloq.ai.provider.ModelAbility
import io.github.esnihil.qloq.ai.provider.ModelType
import io.github.esnihil.qloq.ai.ui.UIMessagePart
import io.github.esnihil.qloq.asr.ASRStatus
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Add01
import me.rerere.hugeicons.stroke.ArrowDown01
import me.rerere.hugeicons.stroke.ArrowUp02
import me.rerere.hugeicons.stroke.Cancel01
import me.rerere.hugeicons.stroke.ComputerTerminal01
import me.rerere.hugeicons.stroke.Flash
import me.rerere.hugeicons.stroke.Fullscreen
import me.rerere.hugeicons.stroke.Mic01
import me.rerere.hugeicons.stroke.Sparkles
import me.rerere.hugeicons.stroke.Zap
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.phoneuse.PhoneUseManager
import io.github.esnihil.qloq.qloq.design.QloqTheme
import io.github.esnihil.qloq.qloq.discovery.ActiveToolsCounter
import io.github.esnihil.qloq.qloq.discovery.ToolsQuickSheet
import io.github.esnihil.qloq.qloq.voice.DictationActiveBar
import io.github.esnihil.qloq.qloq.voice.DictationProcessingBar
import io.github.esnihil.qloq.data.datastore.Settings
import io.github.esnihil.qloq.data.datastore.findProvider
import io.github.esnihil.qloq.data.datastore.getQuickMessagesOfAssistant
import io.github.esnihil.qloq.data.files.FilesManager
import io.github.esnihil.qloq.data.model.Assistant
import io.github.esnihil.qloq.data.model.QuickMessage
import io.github.esnihil.qloq.service.InboxState
import io.github.esnihil.qloq.service.QueuedMessage
import io.github.esnihil.qloq.ui.components.ai.completion.ChatCompletionContext
import io.github.esnihil.qloq.ui.components.ai.completion.ChatCompletionItem
import io.github.esnihil.qloq.ui.components.ai.completion.ChatCompletionList
import io.github.esnihil.qloq.ui.components.ai.completion.ChatCompletionProvider
import io.github.esnihil.qloq.ui.components.message.cleanModelDisplayName
import io.github.esnihil.qloq.ui.components.ui.AutoAIIcon
import io.github.esnihil.qloq.ui.components.ui.KeepScreenOn
import io.github.esnihil.qloq.ui.components.ui.resolveModelIconName
import io.github.esnihil.qloq.ui.components.ui.permission.PermissionManager
import io.github.esnihil.qloq.ui.components.ui.permission.PermissionRecordAudio
import io.github.esnihil.qloq.ui.components.ui.permission.rememberPermissionState
import io.github.esnihil.qloq.ui.context.LocalASRState
import io.github.esnihil.qloq.ui.context.LocalSettings
import io.github.esnihil.qloq.ui.context.LocalToaster
import io.github.esnihil.qloq.ui.hooks.ChatInputState
import io.github.esnihil.qloq.ui.pages.chat.SmartDictationAsrBridge
import io.github.esnihil.qloq.ui.pages.chat.SmartDictationMode
import io.github.esnihil.qloq.ui.pages.chat.SmartDictationPhase
import io.github.esnihil.qloq.ui.pages.chat.SmartDictationUiState
import io.github.esnihil.qloq.ui.pages.chat.VoicePhase
import io.github.esnihil.qloq.ui.pages.chat.VoiceSessionState
import io.github.esnihil.qloq.ui.theme.GeistSansFontFamily
import io.github.esnihil.qloq.utils.SoundEffectPlayer
import io.github.esnihil.qloq.ui.toast.ToastType
import org.koin.compose.koinInject
import kotlin.uuid.Uuid

private const val COMPOSER_PLACEHOLDER = "Message Qloq..."

@Composable
fun ChatInput(
    state: ChatInputState,
    loading: Boolean,
    settings: Settings,
    // 会话视角下的助手和模型：会话开始后以会话上固定的配置为准
    assistant: Assistant,
    chatModel: Model?,
    modifier: Modifier = Modifier,
    completionProviders: List<ChatCompletionProvider> = emptyList(),
    onUpdateChatModel: (Model) -> Unit,
    onUpdateAssistant: (Assistant) -> Unit,
    onMoreClick: () -> Unit,
    onCancelClick: () -> Unit,
    onSendClick: () -> Unit,
    onLongSendClick: () -> Unit,
    messageQueue: InboxState = InboxState(),
    onRemoveQueuedMessage: (Uuid) -> Unit = {},
    onBeginEditQueuedMessage: (Uuid) -> QueuedMessage? = { null },
    onFinishEditQueuedMessage: (Uuid, List<UIMessagePart>?) -> Unit = { _, _ -> },
    onResumeMessageQueue: () -> Unit = {},
    runningBackgroundTasks: Int = 0,
    onShowBackgroundTasks: () -> Unit = {},
    onStartVoiceMode: (() -> Unit)? = null,
    voiceState: VoiceSessionState = VoiceSessionState(),
    onStopVoiceMode: () -> Unit = {},
    smartDictationState: SmartDictationUiState = SmartDictationUiState(),
    onStartSmartDictation: (SmartDictationAsrBridge) -> Unit = {},
    onStopSmartDictation: () -> Unit = {},
    onCancelSmartDictation: () -> Unit = {},
    onAsrStatusChanged: (ASRStatus) -> Unit = {},
    onApplyDictationUndo: () -> Unit = {},
    onDismissDictationUndo: () -> Unit = {},
    onDictationTextChanged: (String) -> Unit = {},
    onConsumeDictationToast: (Long) -> Unit = {},
    onUpdateSearch: ((enableWebSearch: Boolean, builtInSearch: Boolean) -> Unit)? = null,
    inputFocusRequester: FocusRequester? = null,
) {
    val toaster = LocalToaster.current

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val tokens = QloqTheme.tokens
    val motionScheme = MaterialTheme.motionScheme
    val containerShape = RoundedCornerShape(26.dp)
    val modelListState = rememberModelListState(
        modelId = chatModel?.id,
        providers = settings.providers,
        type = ModelType.CHAT,
    )
    var showReasoningPicker by remember { mutableStateOf(false) }
    var showToolsQuickSheet by remember { mutableStateOf(false) }
    var isInputFocused by remember { mutableStateOf(false) }

    val containerColor by animateColorAsState(
        targetValue = if (isInputFocused) {
            tokens.surfaceLayer3
        } else {
            tokens.surfaceLayer2
        },
        label = "ComposerContainerColor",
    )

    val activeToolCount = remember(assistant, chatModel) {
        ActiveToolsCounter.count(
            assistant = assistant,
            chatModel = chatModel,
            phoneUseSupported = PhoneUseManager.isSupported,
        )
    }

    val asr = LocalASRState.current
    val asrState by asr.state.collectAsState()
    val asrBridge = remember(asr) {
        object : SmartDictationAsrBridge {
            override val isAvailable: Boolean
                get() = asr.state.value.isAvailable

            override fun start(onTranscriptChange: (String) -> Unit) = asr.start(onTranscriptChange)
            override fun stop() = asr.stop()
            override fun cancel() = asr.cancel()
        }
    }
    val hapticFeedback = LocalHapticFeedback.current
    val soundEffectPlayer: SoundEffectPlayer = koinInject()
    LaunchedEffect(Unit) {
        soundEffectPlayer.preload(R.raw.asr_start, R.raw.asr_stop)
    }
    val asrPermission = rememberPermissionState(PermissionRecordAudio)
    PermissionManager(permissionState = asrPermission)
    var pendingDictationStart by remember { mutableStateOf(false) }

    val isRecordingAny = asrState.isRecording || smartDictationState.isRecordingDirectAudio
    val isSendBlocked = isRecordingAny || smartDictationState.phase == SmartDictationPhase.Transcribing

    fun sendMessage() {
        if (isSendBlocked) return
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        if (loading && state.isEmpty()) onCancelClick() else onSendClick()
    }

    fun sendMessageWithoutAnswer() {
        if (isSendBlocked) return
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        if (loading && state.isEmpty()) onCancelClick() else onLongSendClick()
    }

    fun beginDictation() {
        onStartSmartDictation(asrBridge)
    }

    LaunchedEffect(state.textContent.text) {
        val currentText = state.textContent.text.toString()
        if (currentText.isEmpty()) {
            state.usedVoiceDictation = false
        }
        onDictationTextChanged(currentText)
    }

    LaunchedEffect(asrPermission.allRequiredPermissionsGranted, pendingDictationStart) {
        if (pendingDictationStart && asrPermission.allRequiredPermissionsGranted) {
            pendingDictationStart = false
            beginDictation()
        }
    }

    LaunchedEffect(asrState.status) {
        onAsrStatusChanged(asrState.status)
        when (asrState.status) {
            ASRStatus.Listening -> {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                soundEffectPlayer.play(R.raw.asr_start)
            }

            ASRStatus.Stopping -> {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureEnd)
                soundEffectPlayer.play(R.raw.asr_stop)
            }

            else -> {}
        }
    }

    var previousDirectAudioRecording by remember { mutableStateOf(false) }
    LaunchedEffect(smartDictationState.phase, smartDictationState.mode) {
        val nowDirectRecording = smartDictationState.isRecordingDirectAudio
        if (nowDirectRecording && !previousDirectAudioRecording) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            soundEffectPlayer.play(R.raw.asr_start)
        } else if (!nowDirectRecording && previousDirectAudioRecording &&
            smartDictationState.phase == SmartDictationPhase.Transcribing &&
            smartDictationState.mode == SmartDictationMode.DirectAudio
        ) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureEnd)
            soundEffectPlayer.play(R.raw.asr_stop)
        }
        previousDirectAudioRecording = nowDirectRecording
    }

    LaunchedEffect(asrState.errorMessage) {
        asrState.errorMessage?.takeIf { it.isNotBlank() }?.let { message ->
            toaster.show(message = message, type = ToastType.Error)
        }
    }

    LaunchedEffect(smartDictationState.toast?.id) {
        val toast = smartDictationState.toast ?: return@LaunchedEffect
        toaster.show(
            message = toast.message,
            type = if (toast.isWarning) ToastType.Warning else ToastType.Error,
        )
        onConsumeDictationToast(toast.id)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(top = 10.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MessageQueuePanel(
            state = messageQueue,
            onRemove = onRemoveQueuedMessage,
            onBeginEdit = onBeginEditQueuedMessage,
            onFinishEdit = onFinishEditQueuedMessage,
            onResume = onResumeMessageQueue,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = containerShape,
            tonalElevation = 0.dp,
            color = containerColor,
        ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    AnimatedVisibility(
                        visible = voiceState.phase != VoicePhase.Off,
                        enter = expandVertically(motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()),
                        exit = shrinkVertically(motionScheme.defaultSpatialSpec()) + fadeOut(motionScheme.fastEffectsSpec()),
                    ) {
                        Column {
                            VoiceModeRow(
                                state = voiceState,
                                onStop = onStopVoiceMode,
                                onRetry = { onStartVoiceMode?.invoke() },
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                    AnimatedVisibility(
                        visible = state.messageContent.isNotEmpty(),
                        enter = expandVertically(motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()),
                        exit = shrinkVertically(motionScheme.defaultSpatialSpec()) + fadeOut(motionScheme.fastEffectsSpec()),
                    ) {
                        MediaFileInputRow(state = state)
                    }

                    AnimatedVisibility(
                        visible = smartDictationState.undo != null,
                        enter = expandVertically(motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()),
                        exit = shrinkVertically(motionScheme.defaultSpatialSpec()) + fadeOut(motionScheme.fastEffectsSpec()),
                    ) {
                        SmartDictationUndoBanner(
                            onUseRaw = onApplyDictationUndo,
                            onDismiss = onDismissDictationUndo,
                        )
                    }

                    TextInputRow(
                        state = state,
                        assistant = assistant,
                        completionProviders = completionProviders,
                        focusRequester = inputFocusRequester,
                        onFocusChange = { isInputFocused = it },
                        onSendMessage = { sendMessage() },
                    )

                    // Keep screen on while streaming or dictating so audio capture is never cut off
                    if (loading || isRecordingAny || smartDictationState.isProcessing) {
                        KeepScreenOn()
                    }

                    val actionBarMode = when {
                        isRecordingAny -> ComposerActionBarMode.Recording
                        smartDictationState.phase == SmartDictationPhase.Transcribing -> ComposerActionBarMode.Transcribing
                        smartDictationState.phase == SmartDictationPhase.Polishing -> ComposerActionBarMode.Polishing
                        else -> ComposerActionBarMode.Normal
                    }

                    AnimatedContent(
                        targetState = actionBarMode,
                        transitionSpec = {
                            fadeIn(motionScheme.defaultEffectsSpec()) togetherWith
                                fadeOut(motionScheme.fastEffectsSpec()) using
                                SizeTransform(clip = false)
                        },
                        label = "ComposerActionRowMode",
                    ) { mode ->
                        when (mode) {
                            ComposerActionBarMode.Recording -> DictationActiveBar(
                                amplitudes = if (smartDictationState.isRecordingDirectAudio) {
                                    smartDictationState.amplitudes
                                } else {
                                    asrState.amplitudes
                                },
                                isListening = if (smartDictationState.isRecordingDirectAudio) {
                                    true
                                } else {
                                    asrState.status == ASRStatus.Listening
                                },
                                onStop = { onStopSmartDictation() },
                                onCancel = { onCancelSmartDictation() },
                            )

                            ComposerActionBarMode.Transcribing -> DictationProcessingBar(
                                label = stringResource(R.string.smart_dictation_transcribing),
                                onCancel = { onCancelSmartDictation() },
                            )

                            ComposerActionBarMode.Polishing -> DictationProcessingBar(
                                label = stringResource(R.string.smart_dictation_polishing),
                                onCancel = { onCancelSmartDictation() },
                            )

                            ComposerActionBarMode.Normal -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .horizontalScroll(rememberScrollState()),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        // + Attachments & Tools sheet
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .clickable(onClick = onMoreClick),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = HugeIcons.Add01,
                                                contentDescription = stringResource(R.string.more_options),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }

                                        // Borderless inline Model Switcher
                                        val chatModelProviderName = remember(chatModel, settings.providers) {
                                            chatModel?.findProvider(settings.providers)?.name
                                        }
                                        CompactModelPill(
                                            model = chatModel,
                                            providerName = chatModelProviderName,
                                            onClick = { modelListState.open() },
                                        )

                                        // Borderless monochrome Tools & Modes pill
                                        ToolsPillButton(
                                            activeToolCount = activeToolCount,
                                            onClick = { showToolsQuickSheet = true },
                                        )

                                        // Compact borderless Reasoning toggle
                                        if (chatModel?.abilities?.contains(ModelAbility.REASONING) == true) {
                                            val reasoningEnabled = assistant.reasoningLevel.isEnabled
                                            val reasoningTint by animateColorAsState(
                                                targetValue = if (reasoningEnabled) {
                                                    tokens.textPrimary
                                                } else {
                                                    tokens.textSecondary
                                                },
                                                animationSpec = motionScheme.defaultEffectsSpec(),
                                                label = "ReasoningIconTint",
                                            )
                                            val reasoningBg by animateColorAsState(
                                                targetValue = if (reasoningEnabled) {
                                                    tokens.surfaceLayer3
                                                } else {
                                                    Color.Transparent
                                                },
                                                animationSpec = motionScheme.defaultEffectsSpec(),
                                                label = "ReasoningBgColor",
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .clickable(onClick = { showReasoningPicker = true }),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .background(
                                                            color = reasoningBg,
                                                            shape = CircleShape,
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    AnimatedContent(
                                                        targetState = assistant.reasoningLevel,
                                                        transitionSpec = {
                                                            (fadeIn(motionScheme.defaultEffectsSpec()) + scaleIn(motionScheme.defaultSpatialSpec(), initialScale = 0.8f)) togetherWith
                                                                (fadeOut(motionScheme.fastEffectsSpec()) + scaleOut(motionScheme.defaultSpatialSpec(), targetScale = 0.8f))
                                                        },
                                                        label = "ReasoningDynamicLightbulb",
                                                    ) { level ->
                                                        Icon(
                                                            imageVector = level.icon(),
                                                            contentDescription = stringResource(R.string.setting_provider_page_reasoning),
                                                            tint = reasoningTint,
                                                            modifier = Modifier.size(19.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (runningBackgroundTasks > 0) {
                                        BackgroundTasksButton(
                                            running = runningBackgroundTasks,
                                            onClick = onShowBackgroundTasks,
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier.padding(start = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    SendOrMicButton(
                                        loading = loading,
                                        empty = state.isEmpty(),
                                        showMic = state.isEmpty() && !loading && !voiceState.isActive,
                                        onSendClick = { sendMessage() },
                                        onSendLongClick = { sendMessageWithoutAnswer() },
                                        onMicClick = {
                                            if (!asrPermission.allRequiredPermissionsGranted) {
                                                pendingDictationStart = true
                                                asrPermission.requestPermissions()
                                            } else {
                                                beginDictation()
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReasoningPicker) {
        ReasoningPicker(
            reasoningLevel = assistant.reasoningLevel,
            onDismissRequest = { showReasoningPicker = false },
            onUpdateReasoningLevel = {
                onUpdateAssistant(assistant.copy(reasoningLevel = it))
            },
        )
    }

    if (showToolsQuickSheet) {
        ToolsQuickSheet(
            settings = settings,
            assistant = assistant,
            chatModel = chatModel,
            onUpdateAssistant = onUpdateAssistant,
            onUpdateSearch = { enableWebSearch, builtInSearch ->
                if (onUpdateSearch != null) {
                    onUpdateSearch(enableWebSearch, builtInSearch)
                } else {
                    onUpdateAssistant(assistant.copy(enableWebSearch = enableWebSearch))
                }
            },
            onDismiss = { showToolsQuickSheet = false },
        )
    }

    ModelListSheet(
        state = modelListState,
        onSelect = onUpdateChatModel,
    )
}

private enum class ComposerActionBarMode {
    Normal,
    Recording,
    Transcribing,
    Polishing,
}

@Composable
private fun SmartDictationUndoBanner(
    onUseRaw: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = QloqTheme.tokens
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tokens.surfaceLayer2,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.smart_dictation_polished),
                fontFamily = GeistSansFontFamily,
                fontSize = 12.sp,
                color = tokens.textSecondary,
                modifier = Modifier.weight(1f),
            )
            Surface(
                onClick = onUseRaw,
                shape = CircleShape,
                color = tokens.surfaceLayer3,
                tonalElevation = 0.dp,
            ) {
                Text(
                    text = stringResource(R.string.smart_dictation_use_raw),
                    fontFamily = GeistSansFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = tokens.textPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = HugeIcons.Cancel01,
                    contentDescription = stringResource(R.string.smart_dictation_dismiss_undo),
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun ToolsPillButton(
    activeToolCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = QloqTheme.tokens
    val motionScheme = MaterialTheme.motionScheme
    val cd = if (activeToolCount > 0) {
        stringResource(R.string.tools_pill_cd_count, activeToolCount)
    } else {
        stringResource(R.string.tools_pill_cd)
    }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .animateContentSize(motionScheme.defaultSpatialSpec())
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = cd },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = activeToolCount > 0,
            transitionSpec = {
                (fadeIn(motionScheme.defaultEffectsSpec()) + scaleIn(motionScheme.defaultSpatialSpec(), initialScale = 0.85f)) togetherWith
                    (fadeOut(motionScheme.fastEffectsSpec()) + scaleOut(motionScheme.defaultSpatialSpec(), targetScale = 0.85f)) using
                    SizeTransform(clip = false)
            },
            label = "ToolsPillBadgeState",
        ) { hasTools ->
            if (hasTools) {
                Surface(
                    shape = CircleShape,
                    color = tokens.surfaceLayer3,
                    tonalElevation = 0.dp,
                    modifier = Modifier.height(36.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = HugeIcons.Flash,
                            contentDescription = null,
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                        AnimatedContent(
                            targetState = activeToolCount,
                            transitionSpec = {
                                (fadeIn(motionScheme.defaultEffectsSpec()) + scaleIn(motionScheme.fastSpatialSpec(), initialScale = 0.7f)) togetherWith
                                    (fadeOut(motionScheme.fastEffectsSpec()) + scaleOut(motionScheme.fastSpatialSpec(), targetScale = 0.7f))
                            },
                            label = "ToolsPillCount",
                        ) { count ->
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = GeistSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = tokens.textPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = HugeIcons.Flash,
                        contentDescription = null,
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactModelPill(
    model: Model?,
    providerName: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = cleanModelDisplayName(model).ifBlank {
        stringResource(R.string.model_list_select_model)
    }
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (model != null) {
            val iconName = remember(model, providerName) {
                resolveModelIconName(model = model, providerName = providerName)
            }
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                AutoAIIcon(
                    name = iconName,
                    modifier = Modifier.size(18.dp),
                    color = Color.Transparent,
                    iconPadding = 0.dp,
                )
            }
        } else {
            Icon(
                imageVector = HugeIcons.Sparkles,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = GeistSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 18.sp,
            ),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 132.dp),
        )
        Icon(
            imageVector = HugeIcons.ArrowDown01,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
    }
}

private enum class ComposerPrimaryAction {
    Stop,
    Mic,
    Send,
}

@Composable
private fun SendOrMicButton(
    loading: Boolean,
    empty: Boolean,
    showMic: Boolean,
    onSendClick: () -> Unit,
    onSendLongClick: () -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = QloqTheme.tokens
    val motionScheme = MaterialTheme.motionScheme
    val hapticFeedback = LocalHapticFeedback.current
    val action = when {
        loading && empty -> ComposerPrimaryAction.Stop
        showMic -> ComposerPrimaryAction.Mic
        else -> ComposerPrimaryAction.Send
    }
    val containerColor by animateColorAsState(
        targetValue = when (action) {
            ComposerPrimaryAction.Stop -> tokens.activeAccent
            ComposerPrimaryAction.Mic -> tokens.surfaceLayer3
            ComposerPrimaryAction.Send -> if (empty) tokens.surfaceLayer3 else tokens.activeAccent
        },
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "SendMicStopContainerColor",
    )
    val contentColor by animateColorAsState(
        targetValue = when (action) {
            ComposerPrimaryAction.Stop -> tokens.onActiveAccent
            ComposerPrimaryAction.Mic -> tokens.textPrimary
            ComposerPrimaryAction.Send -> if (empty) tokens.textMuted else tokens.onActiveAccent
        },
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "SendMicStopContentColor",
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (action == ComposerPrimaryAction.Stop) 12.dp else 22.dp,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "SendMicStopCornerRadius",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(44.dp)
            .testTag(if (action == ComposerPrimaryAction.Mic) "chat_mic_button" else "chat_send_button")
            .clip(CircleShape)
            .combinedClickable(
                enabled = action == ComposerPrimaryAction.Stop || action == ComposerPrimaryAction.Mic || !empty,
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    if (action == ComposerPrimaryAction.Mic) onMicClick() else onSendClick()
                },
                onLongClick = {
                    if (action != ComposerPrimaryAction.Mic) {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        onSendLongClick()
                    }
                },
            ),
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = action,
                    transitionSpec = {
                        (fadeIn(motionScheme.defaultEffectsSpec()) + scaleIn(motionScheme.defaultSpatialSpec(), initialScale = 0.8f)) togetherWith
                            (fadeOut(motionScheme.fastEffectsSpec()) + scaleOut(motionScheme.defaultSpatialSpec(), targetScale = 0.8f))
                    },
                    label = "SendMicStopMorph",
                ) { current ->
                    when (current) {
                        ComposerPrimaryAction.Stop -> Box(
                            modifier = Modifier
                                .size(11.dp)
                                .background(contentColor, RoundedCornerShape(2.5.dp)),
                        )

                        ComposerPrimaryAction.Mic -> Icon(
                            imageVector = HugeIcons.Mic01,
                            contentDescription = stringResource(R.string.voice_dictation_start),
                            tint = contentColor,
                            modifier = Modifier.size(18.dp),
                        )

                        ComposerPrimaryAction.Send -> Icon(
                            imageVector = HugeIcons.ArrowUp02,
                            contentDescription = stringResource(R.string.send),
                            tint = contentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackgroundTasksButton(
    running: Int,
    onClick: () -> Unit,
) {
    BadgedBox(
        modifier = Modifier.padding(horizontal = 2.dp),
        badge = {
            Badge(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) { Text(running.toString()) }
        },
    ) {
        ActionIconButton(onClick = onClick) {
            Icon(
                imageVector = HugeIcons.ComputerTerminal01,
                contentDescription = stringResource(R.string.background_tasks_running, running),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ActionIconButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(44.dp),
        shape = CircleShape,
        tonalElevation = 0.dp,
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun TextInputRow(
    state: ChatInputState,
    assistant: Assistant,
    completionProviders: List<ChatCompletionProvider>,
    focusRequester: FocusRequester?,
    onFocusChange: (Boolean) -> Unit,
    onSendMessage: () -> Unit,
) {
    val settings = LocalSettings.current
    val motionScheme = MaterialTheme.motionScheme
    val filesManager: FilesManager = koinInject()
    val quickMessages = remember(settings.quickMessages, assistant.quickMessageIds) {
        settings.getQuickMessagesOfAssistant(assistant)
    }

    var isEditingReasoning by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AnimatedVisibility(
            visible = state.isEditing(),
            enter = expandVertically(motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()),
            exit = shrinkVertically(motionScheme.defaultSpatialSpec()) + fadeOut(motionScheme.fastEffectsSpec()),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = stringResource(R.string.editing))
                    Spacer(Modifier.weight(1f))
                    if (state.editingReasoning != null) {
                        TextButton(onClick = { isEditingReasoning = true }) {
                            Text(stringResource(R.string.chat_input_edit_reasoning))
                        }
                    }
                    Icon(
                        imageVector = HugeIcons.Cancel01,
                        contentDescription = stringResource(R.string.cancel_edit),
                        modifier = Modifier.clickable { state.clearInput() },
                    )
                }
            }
        }

        var isFocused by remember { mutableStateOf(false) }
        var isFullScreen by remember { mutableStateOf(false) }
        var completionList by remember { mutableStateOf<ChatCompletionList?>(null) }
        val receiveContentListener = remember(
            settings.displaySetting.pasteLongTextAsFile,
            settings.displaySetting.pasteLongTextThreshold,
        ) {
            ReceiveContentListener { transferableContent ->
                when {
                    transferableContent.hasMediaType(MediaType.Image) -> {
                        transferableContent.consume { item ->
                            val uri = item.uri
                            if (uri != null) {
                                state.addImages(
                                    filesManager.createChatFilesByContents(
                                        listOf(uri),
                                    ),
                                )
                            }
                            uri != null
                        }
                    }

                    settings.displaySetting.pasteLongTextAsFile && transferableContent.hasMediaType(MediaType.Text) -> {
                        transferableContent.consume { item ->
                            val text = item.text?.toString()
                            if (text != null && text.length > settings.displaySetting.pasteLongTextThreshold) {
                                val document = filesManager.createChatTextFile(text)
                                state.addFiles(listOf(document))
                                true
                            } else {
                                false
                            }
                        }
                    }

                    else -> transferableContent
                }
            }
        }

        LaunchedEffect(completionProviders, isFocused) {
            if (!isFocused || completionProviders.isEmpty()) {
                completionList = null
                return@LaunchedEffect
            }

            snapshotFlow {
                ChatCompletionContext(
                    text = state.textContent.text.toString(),
                    selection = state.textContent.selection,
                )
            }.collectLatest { context ->
                val lists = completionProviders.mapNotNull { provider ->
                    try {
                        provider.complete(context)
                            ?.takeIf { it.items.isNotEmpty() }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                }
                val primary = lists.firstOrNull()
                completionList = primary?.let { list ->
                    val mergedItems = lists
                        .filter { it.replacementRange == list.replacementRange }
                        .flatMap { it.items }
                        .distinctBy { it.label to it.insertText }
                        .sortedWith(
                            compareByDescending<ChatCompletionItem> { it.sortScore }
                                .thenBy { it.label.length }
                                .thenBy { it.label.lowercase() },
                        )
                        .take(8)
                    list.copy(items = mergedItems)
                }
            }
        }

        var lastCompletionList by remember { mutableStateOf<ChatCompletionList?>(null) }
        val activeCompletion = completionList?.takeIf { it.items.isNotEmpty() }
        if (activeCompletion != null) {
            lastCompletionList = activeCompletion
        }
        AnimatedVisibility(
            visible = activeCompletion != null,
            enter = expandVertically(motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()),
            exit = shrinkVertically(motionScheme.defaultSpatialSpec()) + fadeOut(motionScheme.fastEffectsSpec()),
        ) {
            lastCompletionList?.let { list ->
                CompletionPopup(
                    completionList = list,
                    onItemClick = { item ->
                        state.applyCompletion(list.replacementRange, item)
                        completionList = null
                    },
                )
            }
        }

        val inputStyle = MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = GeistSansFontFamily,
        )
        val placeholderStyle = MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            fontFamily = GeistSansFontFamily,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 36.dp)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (quickMessages.isNotEmpty()) {
                QuickMessageButton(quickMessages = quickMessages, state = state)
            }

            BasicTextField(
                state = state.textContent,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 2.dp)
                    .testTag("chat_input")
                    .then(
                        if (focusRequester != null) {
                            Modifier.focusRequester(focusRequester)
                        } else {
                            Modifier
                        }
                    )
                    .contentReceiver(receiveContentListener)
                    .onFocusChanged {
                        isFocused = it.isFocused
                        onFocusChange(it.isFocused)
                    },
                textStyle = inputStyle,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                lineLimits = TextFieldLineLimits.MultiLine(
                    minHeightInLines = 1,
                    maxHeightInLines = 5,
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = if (settings.displaySetting.sendOnEnter) ImeAction.Send else ImeAction.Default,
                ),
                onKeyboardAction = {
                    if (settings.displaySetting.sendOnEnter && !state.isEmpty()) {
                        onSendMessage()
                    }
                },
                decorator = TextFieldDecorator { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (state.textContent.text.isEmpty()) {
                            Text(
                                text = COMPOSER_PLACEHOLDER,
                                style = placeholderStyle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                },
            )

            AnimatedVisibility(
                visible = isFocused,
                enter = fadeIn(motionScheme.defaultEffectsSpec()) + scaleIn(motionScheme.fastSpatialSpec(), initialScale = 0.7f),
                exit = fadeOut(motionScheme.fastEffectsSpec()) + scaleOut(motionScheme.fastSpatialSpec(), targetScale = 0.7f),
            ) {
                IconButton(
                    onClick = { isFullScreen = !isFullScreen },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = HugeIcons.Fullscreen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (isFullScreen) {
            FullScreenEditor(
                textState = state.textContent,
                placeholder = COMPOSER_PLACEHOLDER,
            ) {
                isFullScreen = false
            }
        }
        val reasoningState = state.editingReasoning
        if (isEditingReasoning && reasoningState != null) {
            FullScreenEditor(
                textState = reasoningState,
                placeholder = stringResource(R.string.chat_input_reasoning_placeholder),
            ) {
                isEditingReasoning = false
            }
        }
    }
}

@Composable
private fun CompletionPopup(
    completionList: ChatCompletionList,
    onItemClick: (ChatCompletionItem) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 280.dp),
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
        ) {
            items(
                items = completionList.items,
                key = { item -> "${item.label}:${item.insertText}" },
            ) { item ->
                Surface(
                    onClick = { onItemClick(item) },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.Transparent,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item.icon?.let { icon ->
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            item.detail?.let { detail ->
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun ChatInputState.applyCompletion(
    replacementRange: TextRange,
    item: ChatCompletionItem,
) {
    val textLength = textContent.text.length
    val start = replacementRange.min.coerceIn(0, textLength)
    val end = replacementRange.max.coerceIn(start, textLength)
    textContent.edit {
        replace(start, end, item.insertText)
        selection = TextRange(start + item.insertText.length)
    }
}

@Composable
private fun QuickMessageButton(
    quickMessages: List<QuickMessage>,
    state: ChatInputState,
) {
    var expanded by remember { mutableStateOf(false) }
    val hapticFeedback = LocalHapticFeedback.current
    IconButton(
        onClick = {
            expanded = !expanded
        },
        modifier = Modifier.size(36.dp),
    ) {
        Icon(
            imageVector = HugeIcons.Zap,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .widthIn(min = 200.dp, max = 360.dp),
        ) {
            quickMessages.forEach { quickMessage ->
                // 短按追加到输入框末尾，长按替换输入框内容
                Surface(
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {
                                state.appendText(quickMessage.content)
                                expanded = false
                            },
                            onLongClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                state.setMessageText(quickMessage.content)
                                expanded = false
                            },
                        ),
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                    ) {
                        Text(
                            text = quickMessage.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = quickMessage.content,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FullScreenEditor(
    textState: TextFieldState,
    placeholder: String,
    onDone: () -> Unit,
) {
    BasicAlertDialog(
        onDismissRequest = {
            onDone()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding(),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 800.dp)
                    .fillMaxHeight(0.9f),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            ) {
                Column(
                    modifier = Modifier
                        .padding(8.dp)
                        .fillMaxSize(),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row {
                        TextButton(
                            onClick = {
                                onDone()
                            },
                        ) {
                            Text(stringResource(R.string.chat_page_save))
                        }
                    }
                    TextField(
                        state = textState,
                        modifier = Modifier
                            .padding(bottom = 2.dp)
                            .fillMaxSize(),
                        shape = RoundedCornerShape(32.dp),
                        placeholder = {
                            Text(
                                text = placeholder,
                                fontFamily = GeistSansFontFamily,
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                        ),
                        colors = TextFieldDefaults.colors().copy(
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                        ),
                    )
                }
            }
        }
    }
}
