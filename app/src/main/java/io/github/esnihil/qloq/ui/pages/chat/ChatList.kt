package io.github.esnihil.qloq.ui.pages.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import kotlin.uuid.Uuid
import kotlinx.coroutines.launch
import io.github.esnihil.qloq.ai.ui.UIMessage
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.qloq.discovery.CapabilityActionCardId
import io.github.esnihil.qloq.qloq.discovery.CapabilityActionCardsRow
import io.github.esnihil.qloq.data.datastore.Settings
import io.github.esnihil.qloq.data.datastore.getAssistantById
import io.github.esnihil.qloq.data.model.Assistant
import io.github.esnihil.qloq.data.model.Conversation
import io.github.esnihil.qloq.data.model.MessageNode
import io.github.esnihil.qloq.data.model.withConversation
import io.github.esnihil.qloq.service.ChatError
import io.github.esnihil.qloq.ui.components.message.ChatMessage
import io.github.esnihil.qloq.ui.components.ui.ErrorCardsDisplay
import io.github.esnihil.qloq.ui.hooks.rememberImeBottomLockController
import io.github.esnihil.qloq.ui.theme.ChatFontProvider
import io.github.esnihil.qloq.ui.theme.GeistSansFontFamily
import io.github.esnihil.qloq.ui.theme.LocalDarkMode
import io.github.esnihil.qloq.utils.plus
import io.github.esnihil.qloq.ui.components.ListSelectableItem
import java.time.LocalTime

private const val TAG = "ChatList"
private const val LoadingIndicatorKey = "LoadingIndicator"
private const val ScrollBottomKey = "ScrollBottomKey"

@Composable
fun ChatList(
    innerPadding: PaddingValues,
    conversation: Conversation,
    state: LazyListState,
    previewListState: LazyListState,
    selectionState: ChatSelectionState,
    scrollAnchor: ChatScrollAnchorState,
    loading: Boolean,
    compressing: Boolean = false,
    processingStatus: String? = null,
    previewMode: Boolean,
    onPreviewModeChange: (Boolean) -> Unit,
    settings: Settings,
    errors: List<ChatError> = emptyList(),
    onDismissError: (Uuid) -> Unit = {},
    onClearAllErrors: () -> Unit = {},
    onRegenerate: (UIMessage) -> Unit = {},
    onEdit: (UIMessage) -> Unit = {},
    onForkMessage: (UIMessage) -> Unit = {},
    onDelete: (UIMessage) -> Unit = {},
    onUpdateMessage: (MessageNode) -> Unit = {},
    onClickSuggestion: (String) -> Unit = {},
    onCapabilityCardClick: (CapabilityActionCardId) -> Unit = {},
    onTranslate: ((UIMessage, java.util.Locale) -> Unit)? = null,
    onClearTranslation: (UIMessage) -> Unit = {},
    onJumpToMessage: (Int) -> Unit = {},
    onToolApproval: ((toolCallId: String, approved: Boolean, reason: String) -> Unit)? = null,
    onToolAnswer: ((toolCallId: String, answer: String) -> Unit)? = null,
    onToggleFavorite: ((MessageNode) -> Unit)? = null,
    onConversationSystemPromptChange: ((String?) -> Unit)? = null,
) {
    val previewProgress = rememberPreviewSwipeProgress(previewMode)
    val scope = rememberCoroutineScope()
    val currentPreviewMode by rememberUpdatedState(previewMode)
    val currentOnPreviewModeChange by rememberUpdatedState(onPreviewModeChange)
    val currentConversation by rememberUpdatedState(conversation)
    val swipeToConversationMap by rememberUpdatedState(settings.displaySetting.swipeToConversationMap)
    val layoutDirection = LocalLayoutDirection.current
    val layoutDirectionSign = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
    // 概览页只在露出来的时候组合，平时不占资源
    val showPreview by remember { derivedStateOf { previewProgress.value > 0f } }
    val showNormal by remember { derivedStateOf { previewProgress.value < 1f } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .previewSwipeGesture(
                progress = previewProgress,
                scope = scope,
                layoutDirection = layoutDirection,
                // 关掉左滑进入后，从菜单打开的对话地图仍然可以右滑返回
                canEnterPreview = { swipeToConversationMap && currentConversation.messageNodes.isNotEmpty() },
                isPreviewMode = { currentPreviewMode },
                onPreviewModeChange = { currentOnPreviewModeChange(it) },
            ),
    ) {
        // 两页像翻页一样整体平移：聊天页向左滑出，概览页从右侧跟进
        Box(
            modifier = Modifier
                .fillMaxSize()
                .let { base ->
                    if (showPreview) {
                        base.graphicsLayer {
                            val p = previewProgress.value
                            translationX = -p * size.width * layoutDirectionSign
                            alpha = if (showNormal) 1f - p * 0.4f else 0f
                        }
                    } else {
                        base
                    }
                },
        ) {
            ChatListNormal(
                innerPadding = innerPadding,
                conversation = conversation,
                state = state,
                scrollAnchor = scrollAnchor,
                loading = loading,
                compressing = compressing,
                processingStatus = processingStatus,
                settings = settings,
                errors = errors,
                onDismissError = onDismissError,
                onClearAllErrors = onClearAllErrors,
                onRegenerate = onRegenerate,
                onEdit = onEdit,
                onForkMessage = onForkMessage,
                onDelete = onDelete,
                onUpdateMessage = onUpdateMessage,
                onClickSuggestion = onClickSuggestion,
                onCapabilityCardClick = onCapabilityCardClick,
                onTranslate = onTranslate,
                onClearTranslation = onClearTranslation,
                onToolApproval = onToolApproval,
                onToolAnswer = onToolAnswer,
                onToggleFavorite = onToggleFavorite,
                onConversationSystemPromptChange = onConversationSystemPromptChange,
                selectionState = selectionState,
            )
        }

        if (showPreview) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = previewProgress.value
                        translationX = (1f - p) * size.width * layoutDirectionSign
                        alpha = 0.4f + p * 0.6f
                    },
            ) {
                ChatListPreview(
                    innerPadding = innerPadding,
                    conversation = conversation,
                    chatListState = state,
                    listState = previewListState,
                    settings = settings,
                    onJumpToMessage = onJumpToMessage,
                )
            }
        }
    }
}

// 顶部渐隐：消息滚到标题栏下面时逐渐透明，从状态栏一直淡出到标题栏下沿之外，保证标题可读。
// 让内容自己变透明而不是盖一层背景色，背景图和动态渐变背景才不会被盖住。
internal fun Modifier.topFadingEdge(height: Dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithCache {
        val fadeHeight = height.toPx()
        val brush = Brush.verticalGradient(
            0f to Color.Transparent,
            0.6f to Color.Black.copy(alpha = 0.15f),
            1f to Color.Black,
            startY = 0f,
            endY = fadeHeight,
        )
        onDrawWithContent {
            drawContent()
            drawRect(brush, size = Size(size.width, fadeHeight), blendMode = BlendMode.DstIn)
        }
    }

@Composable
private fun ChatListNormal(
    innerPadding: PaddingValues,
    conversation: Conversation,
    state: LazyListState,
    scrollAnchor: ChatScrollAnchorState,
    loading: Boolean,
    compressing: Boolean,
    processingStatus: String? = null,
    settings: Settings,
    errors: List<ChatError>,
    onDismissError: (Uuid) -> Unit,
    onClearAllErrors: () -> Unit,
    onRegenerate: (UIMessage) -> Unit,
    onEdit: (UIMessage) -> Unit,
    onForkMessage: (UIMessage) -> Unit,
    onDelete: (UIMessage) -> Unit,
    onUpdateMessage: (MessageNode) -> Unit,
    onClickSuggestion: (String) -> Unit,
    onCapabilityCardClick: (CapabilityActionCardId) -> Unit,
    onTranslate: ((UIMessage, java.util.Locale) -> Unit)?,
    onClearTranslation: (UIMessage) -> Unit,
    onToolApproval: ((toolCallId: String, approved: Boolean, reason: String) -> Unit)? = null,
    onToolAnswer: ((toolCallId: String, answer: String) -> Unit)? = null,
    onToggleFavorite: ((MessageNode) -> Unit)? = null,
    onConversationSystemPromptChange: ((String?) -> Unit)? = null,
    selectionState: ChatSelectionState,
) {
    val scope = rememberCoroutineScope()
    val loadingState by rememberUpdatedState(loading)
    val conversationUpdated by rememberUpdatedState(conversation)
    val density = LocalDensity.current
    val activity = LocalActivity.current as? io.github.esnihil.qloq.RouteActivity
    // 监听器只注册一次，设置和内边距要实时读：首次组合时设置可能还是 Settings.dummy()
    val currentDisplaySetting by rememberUpdatedState(settings.displaySetting)
    val currentInnerPadding by rememberUpdatedState(innerPadding)

    DisposableEffect(Unit) {
        val listener: (Boolean) -> Boolean = { isVolumeUp ->
            val displaySetting = currentDisplaySetting
            if (displaySetting.enableVolumeKeyScroll) {
                // 列表视口包含标题栏和输入区遮住的部分，翻页时只按可见区域计算
                val padding = currentInnerPadding
                val coveredPx = with(density) {
                    (padding.calculateTopPadding() + 32.dp + padding.calculateBottomPadding()).toPx()
                }
                val scrollAmount = (state.layoutInfo.viewportSize.height - coveredPx) *
                    displaySetting.volumeKeyScrollRatio
                scope.launch { state.scrollBy(if (isVolumeUp) -scrollAmount else scrollAmount) }
                true
            } else false
        }
        activity?.volumeKeyListeners?.add(listener)
        onDispose {
            activity?.volumeKeyListeners?.remove(listener)
        }
    }

    fun List<LazyListItemInfo>.isAtBottom(): Boolean {
        val lastItem = lastOrNull() ?: return false
        val inputBarHeight = with(density) { innerPadding.calculateBottomPadding().toPx() }
        val lastPos = lastItem.offset + lastItem.size
        val inputPos = (state.layoutInfo.viewportEndOffset - inputBarHeight.roundToInt())
        // println("lastPos = $lastPos, inputPos = $inputPos  | ${lastPos <= inputPos - 8}")
        return lastPos <= inputPos - 8
    }

    // 聊天选择
    val selectedItems = selectionState.selectedItems
    var showExportSheet by remember { mutableStateOf(false) }

    // 自动跟随键盘滚动
    val imeBottomLock = rememberImeBottomLockController(
        lazyListState = state,
        canScroll = scrollAnchor::allowsImeScroll,
        onLockStart = scrollAnchor::unpin,
    )

    // 发送后用户消息置顶，最后一条消息把下面不够一屏的部分用空白补上
    val lastNodeMinHeight = scrollAnchor.rememberLastNodeMinHeight(
        listState = state,
        nodes = conversation.messageNodes,
        bottomKey = ScrollBottomKey,
    )

    val assistant = remember(
        settings.assistants,
        conversation.assistantId,
        conversation.config,
        conversation.modeInjectionIds,
        conversation.lorebookIds,
    ) {
        // 工作区等配置在会话开始后以会话上固定的为准
        settings.getAssistantById(conversation.assistantId)?.withConversation(conversation)
    }
    val modelById = remember(settings.providers) {
        settings.providers
            .flatMap { it.models }
            .associateBy { it.id }
    }
    val lastMessageIndex = conversation.messageNodes.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize(),
    ) {
        // 停在底部时跟随输出；有置顶的用户消息时回复在它下面展开，不跟随
        LaunchedEffect(state) {
            snapshotFlow { state.layoutInfo.visibleItemsInfo }.collect { visibleItemsInfo ->
                if (!state.isScrollInProgress && loadingState && scrollAnchor.nodeId == null) {
                    if (visibleItemsInfo.isAtBottom()) {
                        state.requestScrollToItem(conversationUpdated.messageNodes.lastIndex + 10)
                    }
                }
            }
        }

        val canScrollDown by remember(state) {
            derivedStateOf { state.canScrollForward }
        }
        val canScrollUp by remember(state) {
            derivedStateOf { state.canScrollBackward }
        }
        val topFadeAlpha by animateFloatAsState(
            targetValue = if (canScrollUp) 1f else 0f,
            animationSpec = tween(durationMillis = 150),
            label = "ChatTopEdgeFadeAlpha",
        )

        val isEmpty = conversation.messageNodes.isEmpty() && !loading
        val hasCustomBackdrop = assistant?.background != null || assistant?.useGradientBackground == true
        val bottomSolidInset = (innerPadding.calculateBottomPadding() - 22.dp).coerceAtLeast(0.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .let { base ->
                    if (!isEmpty && hasCustomBackdrop) {
                        base.chatListFadingEdges(
                            topInset = innerPadding.calculateTopPadding(),
                            bottomInset = bottomSolidInset,
                            featherHeight = DefaultChatBottomFeatherHeight,
                            topFadeAlpha = topFadeAlpha,
                        )
                    } else {
                        base
                    }
                },
        ) {
            ChatFontProvider(displaySetting = settings.displaySetting) {
                if (isEmpty) {
                    ChatEmptyState(
                        innerPadding = innerPadding,
                        conversation = conversation,
                        assistant = assistant,
                        onConversationSystemPromptChange = onConversationSystemPromptChange,
                    )
                } else {
                    LazyColumn(
                        state = state,
                        contentPadding = PaddingValues(16.dp) + PaddingValues(
                            top = innerPadding.calculateTopPadding() + 4.dp,
                            bottom = 32.dp + innerPadding.calculateBottomPadding(),
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                    itemsIndexed(
                        items = conversation.messageNodes,
                        key = { index, item -> item.id },
                    ) { index, node ->
                        Column(
                            modifier = if (index == lastMessageIndex) Modifier.chatAnchorMinHeight(lastNodeMinHeight) else Modifier,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ListSelectableItem(
                                key = node.id,
                                modifier = if (node.id == scrollAnchor.nodeId) Modifier.chatAnchorMessage(scrollAnchor) else Modifier,
                                onSelectChange = {
                                    if (!selectedItems.contains(node.id)) {
                                        selectedItems.add(node.id)
                                    } else {
                                        selectedItems.remove(node.id)
                                    }
                                },
                                selectedKeys = selectedItems,
                                enabled = selectionState.selecting,
                            ) {
                                ChatMessage(
                                    node = node,
                                    model = node.currentMessage.modelId?.let(modelById::get)
                                        ?: node.currentMessage.snapshotModel(),
                                    assistant = assistant,
                                    loading = loading && !compressing && index == lastMessageIndex,
                                    onRegenerate = {
                                        onRegenerate(node.currentMessage)
                                    },
                                    onEdit = {
                                        onEdit(node.currentMessage)
                                    },
                                    onFork = {
                                        onForkMessage(node.currentMessage)
                                    },
                                    onDelete = {
                                        onDelete(node.currentMessage)
                                    },
                                    onShare = {
                                        // 默认选中从第一条到这一条
                                        selectionState.start(
                                            conversation.messageNodes.map { it.id }
                                                .subList(0, conversation.messageNodes.indexOf(node) + 1)
                                        )
                                    },
                                    onUpdate = {
                                        onUpdateMessage(it)
                                    },
                                    isFavorite = node.isFavorite,
                                    onToggleFavorite = {
                                        onToggleFavorite?.invoke(node)
                                    },
                                    onTranslate = onTranslate,
                                    onClearTranslation = onClearTranslation,
                                    onToolApproval = onToolApproval,
                                    onToolAnswer = onToolAnswer,
                                    lastMessage = index == lastMessageIndex,
                                )
                            }
                            // 加载行放在最后一条消息的 item 里，置顶补的空白才会在它下面，而不是把它挤到输入框上面
                            if (loading && index == lastMessageIndex) {
                                ChatLoadingIndicator(
                                    processingStatus = processingStatus,
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                )
                            }
                        }
                    }

                    if (!loading && assistant?.allowConversationSystemPrompt == true && onConversationSystemPromptChange != null) {
                        item(key = "ConversationSystemPrompt") {
                            ConversationSystemPromptButton(
                                customSystemPrompt = conversation.customSystemPrompt,
                                onSystemPromptChange = onConversationSystemPromptChange,
                            )
                        }
                    }

                    // 还没有消息时没有地方放加载行，单独占一项
                    if (loading && conversation.messageNodes.isEmpty()) {
                        item(LoadingIndicatorKey) {
                            ChatLoadingIndicator(processingStatus = processingStatus)
                        }
                    }

                    // 为了能正确滚动到这
                    item(ScrollBottomKey) {
                        Spacer(
                            Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                        )
                    }
                }
            }
        }
        }

        if (!isEmpty && !hasCustomBackdrop) {
            val backgroundColor = MaterialTheme.colorScheme.background
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(innerPadding.calculateTopPadding())
                    .chatEdgeFadeScrim(
                        edge = ChatFadeEdge.TOP,
                        color = backgroundColor,
                        alpha = topFadeAlpha,
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(innerPadding.calculateBottomPadding() + 6.dp)
                    .chatEdgeFadeScrim(
                        edge = ChatFadeEdge.BOTTOM,
                        color = backgroundColor,
                        featherHeight = DefaultChatBottomFeatherHeight,
                        solidInset = bottomSolidInset,
                    ),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .onGloballyPositioned { imeBottomLock.syncToBottomIfLocked() },
        ) {
            // 错误消息卡片
            ErrorCardsDisplay(
                errors = errors,
                onDismissError = onDismissError,
                onClearAllErrors = onClearAllErrors,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(5f)
            )

            // 完成选择
            ChatSelectionToolbar(
                state = selectionState,
                allIds = conversation.messageNodes.map { it.id },
                onConfirm = {
                    selectionState.selecting = false
                    if (conversation.messageNodes.any { it.id in selectedItems }) {
                        showExportSheet = true
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = -(48).dp),
            )

            // 导出对话框
            ChatExportSheet(
                visible = showExportSheet,
                onDismissRequest = {
                    showExportSheet = false
                    selectedItems.clear()
                },
                conversation = conversation,
                selectedMessages = conversation.messageNodes.filter { it.id in selectedItems }
                    .map { it.currentMessage }
            )

            val captureProgress = LocalScrollCaptureInProgress.current

            // 滚动到底部浮层按钮
            MessageJumper(
                show = canScrollDown &&
                    settings.displaySetting.showMessageJumper &&
                    !selectionState.selecting &&
                    !captureProgress,
                onLeft = settings.displaySetting.messageJumperOnLeft,
                scope = scope,
                state = state,
            )

            val motionScheme = MaterialTheme.motionScheme
            // Context-aware capability action cards anchored in the thumb zone above the composer on empty chats
            AnimatedVisibility(
                visible = settings.displaySetting.showHomeActionCards &&
                    conversation.messageNodes.isEmpty() &&
                    !loading &&
                    !selectionState.selecting &&
                    !captureProgress,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = fadeIn(motionScheme.defaultEffectsSpec()) + slideInVertically(motionScheme.defaultSpatialSpec()) { it / 2 },
                exit = fadeOut(motionScheme.fastEffectsSpec()) + slideOutVertically(motionScheme.fastSpatialSpec()) { it / 2 },
            ) {
                CapabilityActionCardsRow(
                    onCardClick = onCapabilityCardClick,
                )
            }

            // Suggestion：仅在滚到底部时贴在输入框上方，避免浮在正文中间
            AnimatedVisibility(
                visible = conversation.chatSuggestions.isNotEmpty() &&
                    !canScrollDown &&
                    !loading &&
                    !selectionState.selecting &&
                    !captureProgress,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = fadeIn(motionScheme.defaultEffectsSpec()) + slideInVertically(motionScheme.defaultSpatialSpec()) { it / 2 },
                exit = fadeOut(motionScheme.fastEffectsSpec()) + slideOutVertically(motionScheme.fastSpatialSpec()) { it / 2 },
            ) {
                ChatSuggestionsRow(
                    conversation = conversation,
                    onClickSuggestion = onClickSuggestion,
                )
            }
        }
    }
}

@Composable
private fun ChatEmptyState(
    innerPadding: PaddingValues,
    conversation: Conversation,
    assistant: Assistant?,
    onConversationSystemPromptChange: ((String?) -> Unit)?,
) {
    val greetingAndSubtitle = remember {
        when (LocalTime.now().hour) {
            in 5..11 -> "Good morning" to "How are you? What can we work on today?"
            in 12..16 -> "Good afternoon" to "What would you like to explore today?"
            in 17..21 -> "Good evening" to "What's on your mind tonight?"
            else -> "Up late?" to "Let's get something done."
        }
    }
    val greeting = greetingAndSubtitle.first
    val subtitle = greetingAndSubtitle.second

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val logoRes = if (LocalDarkMode.current) R.drawable.ic_qloq_mark_dark else R.drawable.ic_qloq_mark_light
            Image(
                painter = painterResource(logoRes),
                contentDescription = "Qloq",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(56.dp),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = greeting,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = GeistSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = GeistSansFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (assistant?.allowConversationSystemPrompt == true && onConversationSystemPromptChange != null) {
                Spacer(modifier = Modifier.height(14.dp))
                ConversationSystemPromptButton(
                    customSystemPrompt = conversation.customSystemPrompt,
                    onSystemPromptChange = onConversationSystemPromptChange,
                )
            }
        }
    }
}

// 压缩时也用这一行，processingStatus 显示的是压缩中
@Composable
private fun ChatLoadingIndicator(processingStatus: String?, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ContainedLoadingIndicator(
            modifier = Modifier.size(36.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            indicatorColor = MaterialTheme.colorScheme.onSurface,
        )
        val motionScheme = MaterialTheme.motionScheme
        AnimatedVisibility(
            visible = processingStatus != null,
            enter = fadeIn(motionScheme.defaultEffectsSpec()),
            exit = fadeOut(motionScheme.fastEffectsSpec()),
        ) {
            Text(
                text = processingStatus ?: "",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
