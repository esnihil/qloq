package io.github.esnihil.qloq.ui.components.message

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import io.github.esnihil.qloq.ai.ui.ServerToolStatus
import io.github.esnihil.qloq.ai.ui.ToolApprovalState
import io.github.esnihil.qloq.ai.ui.UIMessagePart
import io.github.esnihil.qloq.common.http.jsonObjectOrNull
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.AlertCircle
import me.rerere.hugeicons.stroke.ArrowDown01
import me.rerere.hugeicons.stroke.ArrowRight01
import me.rerere.hugeicons.stroke.BubbleChatQuestion
import me.rerere.hugeicons.stroke.Cancel01
import me.rerere.hugeicons.stroke.Notification01
import me.rerere.hugeicons.stroke.Tick01
import me.rerere.hugeicons.stroke.Tools
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.data.ai.tools.local.ASK_USER_TOOL_NAME
import io.github.esnihil.qloq.data.datastore.ChainOfThoughtStyle
import io.github.esnihil.qloq.data.model.Assistant
import io.github.esnihil.qloq.qloq.design.QloqTheme
import io.github.esnihil.qloq.qloq.discovery.ToolStatusFormatter
import io.github.esnihil.qloq.ui.components.DotLoading
import io.github.esnihil.qloq.ui.components.message.tools.DefaultToolPreview
import io.github.esnihil.qloq.ui.components.message.tools.ToolUIContext
import io.github.esnihil.qloq.ui.components.message.tools.ToolUIRegistry
import io.github.esnihil.qloq.ui.components.richtext.ZoomableAsyncImage
import io.github.esnihil.qloq.ui.components.ui.ChainOfThoughtScope
import io.github.esnihil.qloq.ui.components.ui.StepContentBlock
import io.github.esnihil.qloq.ui.components.ui.stepIconTint
import io.github.esnihil.qloq.ui.components.ui.stepLabelColor
import io.github.esnihil.qloq.ui.components.ui.stepLabelMaxLines
import io.github.esnihil.qloq.ui.components.ui.stepLabelTextStyle
import io.github.esnihil.qloq.ui.modifier.shimmer
import io.github.esnihil.qloq.ui.theme.GeistSansFontFamily
import io.github.esnihil.qloq.utils.JsonInstant
import io.github.esnihil.qloq.utils.JsonInstantPretty
import io.github.esnihil.qloq.utils.jsonPrimitiveOrNull
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit

private val ToolPillShape = RoundedCornerShape(14.dp)
private val ToolLogPanelShape = RoundedCornerShape(10.dp)

@Composable
fun ChainOfThoughtScope.ChatMessageServerToolStep(tool: UIMessagePart.ServerTool) {
    val tokens = QloqTheme.tokens
    val loading = !tool.isFinished
    val failed = tool.status == ServerToolStatus.FAILED
    val label = ToolStatusFormatter.format(
        toolName = tool.toolName,
        loading = loading,
        customSummary = null,
    )
    Surface(
        shape = ToolPillShape,
        color = tokens.surfaceLayer2,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier.size(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                val motionScheme = MaterialTheme.motionScheme
                AnimatedContent(
                    targetState = loading,
                    transitionSpec = {
                        (fadeIn(motionScheme.defaultEffectsSpec()) + scaleIn(motionScheme.defaultSpatialSpec(), initialScale = 0.75f)) togetherWith
                            (fadeOut(motionScheme.fastEffectsSpec()) + scaleOut(motionScheme.defaultSpatialSpec(), targetScale = 0.75f))
                    },
                    label = "server_tool_loading_icon",
                ) { isLoading ->
                    if (isLoading) {
                        DotLoading(size = 8.dp)
                    } else {
                        Icon(
                            imageVector = if (failed) HugeIcons.AlertCircle else HugeIcons.Tools,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = if (failed) MaterialTheme.colorScheme.error else tokens.textPrimary,
                        )
                    }
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = GeistSansFontFamily,
                    fontWeight = FontWeight.Medium,
                ),
                color = if (failed) MaterialTheme.colorScheme.error else tokens.textPrimary,
                modifier = Modifier
                    .weight(1f)
                    .shimmer(isLoading = loading),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 发给模型的运行时通知，例如后台命令结束；展开后显示发给模型的原文 */
@Composable
fun ChainOfThoughtScope.ChatMessageNoticeStep(notice: UIMessagePart.Notice) {
    ChainOfThoughtStep(
        icon = {
            Icon(
                imageVector = HugeIcons.Notification01,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = stepIconTint(),
            )
        },
        label = {
            Text(
                text = notice.title,
                style = stepLabelTextStyle,
                color = stepLabelColor(),
                maxLines = stepLabelMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
        },
        content = {
            StepContentBlock {
                Text(
                    text = notice.text,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}

@Composable
fun ChainOfThoughtScope.ChatMessageToolStep(
    tool: UIMessagePart.Tool,
    loading: Boolean = false,
    assistant: Assistant? = null,
    onToolApproval: ((toolCallId: String, approved: Boolean, reason: String) -> Unit)? = null,
    onToolAnswer: ((toolCallId: String, answer: String) -> Unit)? = null,
) {
    // ask_user 是交互式问答流程, 不走注册式渲染框架
    if (tool.toolName == ASK_USER_TOOL_NAME) {
        AskUserToolStep(tool = tool, loading = loading, onToolAnswer = onToolAnswer)
        return
    }

    val tokens = QloqTheme.tokens
    val renderer = remember(tool.toolName) { ToolUIRegistry.resolve(tool.toolName) }
    val outputTextRaw = remember(tool) {
        tool.output.filterIsInstance<UIMessagePart.Text>().joinToString("\n") { it.text }
    }
    val outputJson = remember(tool, outputTextRaw) {
        if (tool.isExecuted && outputTextRaw.isNotBlank()) {
            runCatching {
                JsonInstant.parseToJsonElement(outputTextRaw)
            }.getOrNull()
        } else {
            null
        }
    }
    // 输出不是 JSON (例如超长被截断后只剩文本预览) 时, 定制渲染器读不到任何字段, 详情改用默认渲染展示原文
    val outputUnparsable = tool.isExecuted && outputJson == null
    val arguments = remember(tool) { tool.inputAsJson() }
    val context = remember(tool, arguments, outputJson, loading, assistant) {
        ToolUIContext(
            tool = tool,
            arguments = arguments,
            content = if (tool.isExecuted) outputJson ?: JsonObject(emptyMap()) else null,
            loading = loading,
            assistant = assistant,
        )
    }

    var showResult by remember { mutableStateOf(false) }
    var showDenyDialog by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    val isPending = tool.isPending
    val isDenied = tool.approvalState is ToolApprovalState.Denied
    // 执行出错（含被拒绝）时输出是带 error 字段的 JSON，见 AgentLoop 的 errorOutput
    val failed = isDenied || outputJson?.jsonObjectOrNull?.get("error").let { it != null && it !is JsonNull }
    val images = remember(tool) { tool.output.filterIsInstance<UIMessagePart.Image>() }
    val duration = rememberToolDuration(tool, loading)
    val alwaysShowContent = isPending || isDenied || images.isNotEmpty()
    val panelVisible = expanded || alwaysShowContent

    val customSummary = resolveCustomToolSummary(
        toolName = tool.toolName,
        arguments = arguments,
        rendererTitle = renderer.title(context),
    )
    val statusLabel = ToolStatusFormatter.format(
        toolName = tool.toolName,
        loading = loading,
        customSummary = customSummary,
    )

    val formattedInput = remember(arguments) {
        val encoded = runCatching { JsonInstantPretty.encodeToString(arguments) }.getOrNull().orEmpty()
        if (encoded.isBlank() || encoded == "{}") "" else ToolStatusFormatter.formatExcerpt(encoded, maxChars = 280)
    }
    val formattedOutput = remember(outputJson, outputTextRaw, tool.isExecuted) {
        if (!tool.isExecuted || outputTextRaw.isBlank()) {
            ""
        } else {
            val pretty = outputJson?.let {
                runCatching { JsonInstantPretty.encodeToString(it) }.getOrNull()
            } ?: outputTextRaw
            ToolStatusFormatter.formatExcerpt(pretty, maxChars = 360)
        }
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (panelVisible) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "ToolPillChevronRotation",
    )

    Surface(
        shape = ToolPillShape,
        color = tokens.surfaceLayer2,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ToolPillShape)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier.size(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val motionScheme = MaterialTheme.motionScheme
                    AnimatedContent(
                        targetState = loading,
                        transitionSpec = {
                            (fadeIn(motionScheme.defaultEffectsSpec()) + scaleIn(motionScheme.defaultSpatialSpec(), initialScale = 0.75f)) togetherWith
                                (fadeOut(motionScheme.fastEffectsSpec()) + scaleOut(motionScheme.defaultSpatialSpec(), targetScale = 0.75f))
                        },
                        label = "tool_step_loading_icon",
                    ) { isLoading ->
                        if (isLoading) {
                            DotLoading(size = 8.dp)
                        } else {
                            Icon(
                                imageVector = if (failed) HugeIcons.AlertCircle else renderer.icon(context),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (failed) MaterialTheme.colorScheme.error else tokens.textPrimary,
                            )
                        }
                    }
                }

                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = GeistSansFontFamily,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = if (failed) MaterialTheme.colorScheme.error else tokens.textPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .shimmer(isLoading = loading),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                val motionScheme = MaterialTheme.motionScheme
                AnimatedContent(
                    targetState = isPending && onToolApproval != null,
                    transitionSpec = {
                        (fadeIn(motionScheme.defaultEffectsSpec()) + scaleIn(motionScheme.defaultSpatialSpec(), initialScale = 0.85f)) togetherWith
                            (fadeOut(motionScheme.fastEffectsSpec()) + scaleOut(motionScheme.defaultSpatialSpec(), targetScale = 0.85f))
                    },
                    label = "tool_approval_or_chevron",
                ) { awaitingApproval ->
                    if (awaitingApproval && onToolApproval != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilledTonalIconButton(
                                onClick = { showDenyDialog = true },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = HugeIcons.Cancel01,
                                    contentDescription = stringResource(R.string.chat_message_tool_deny),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            FilledTonalIconButton(
                                onClick = { onToolApproval(tool.toolCallId, true, "") },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = HugeIcons.Tick01,
                                    contentDescription = stringResource(R.string.chat_message_tool_approve),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (duration != null && duration >= 100.milliseconds) {
                                Text(
                                    text = duration.toString(DurationUnit.SECONDS, 1),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = GeistSansFontFamily,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = tokens.textSecondary,
                                    modifier = Modifier.shimmer(isLoading = loading),
                                    maxLines = 1,
                                )
                            }
                            Icon(
                                imageVector = HugeIcons.ArrowDown01,
                                contentDescription = null,
                                tint = tokens.textMuted,
                                modifier = Modifier
                                    .size(14.dp)
                                    .rotate(chevronRotation),
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = panelVisible,
                enter = expandVertically(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    expandFrom = Alignment.Top,
                ) + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = shrinkVertically(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()),
            ) {
                Surface(
                    shape = ToolLogPanelShape,
                    color = tokens.surfaceLayer1,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (renderer.hasSummary(context)) {
                            renderer.Summary(context)
                        }

                        if (images.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.wrapContentWidth(),
                            ) {
                                items(images) { image ->
                                    ZoomableAsyncImage(
                                        model = image.url,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .height(64.dp)
                                            .wrapContentWidth(),
                                    )
                                }
                            }
                        }

                        if (isDenied) {
                            val reason = (tool.approvalState as ToolApprovalState.Denied).reason
                            Text(
                                text = stringResource(R.string.chat_message_tool_denied) +
                                    if (reason.isNotBlank()) ": $reason" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        if (formattedInput.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.tool_status_input),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = GeistSansFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp,
                                    ),
                                    color = tokens.textMuted,
                                )
                                Text(
                                    text = formattedInput,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                    ),
                                    color = tokens.textSecondary,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (formattedOutput.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(
                                        if (failed) R.string.tool_status_error else R.string.tool_status_output
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = GeistSansFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp,
                                    ),
                                    color = if (failed) MaterialTheme.colorScheme.error else tokens.textMuted,
                                )
                                Text(
                                    text = formattedOutput,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                    ),
                                    color = if (failed) MaterialTheme.colorScheme.error else tokens.textSecondary,
                                    maxLines = 5,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .align(Alignment.End)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showResult = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.tool_status_full_details),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = GeistSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = tokens.textPrimary,
                            )
                            Icon(
                                imageVector = HugeIcons.ArrowRight01,
                                contentDescription = null,
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDenyDialog && onToolApproval != null) {
        ToolDenyReasonDialog(
            onDismiss = { showDenyDialog = false },
            onConfirm = { reason ->
                showDenyDialog = false
                onToolApproval(tool.toolCallId, false, reason)
            },
        )
    }

    if (showResult) {
        ModalBottomSheet(
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
            onDismissRequest = { showResult = false },
            content = {
                if (outputUnparsable) {
                    DefaultToolPreview(context = context)
                } else {
                    renderer.Preview(
                        context = context,
                        onDismissRequest = { showResult = false },
                    )
                }
            },
        )
    }
}

private fun resolveCustomToolSummary(
    toolName: String,
    arguments: JsonElement,
    rendererTitle: String,
): String? {
    val obj = arguments.jsonObjectOrNull
    return when (toolName) {
        "search_web" -> {
            val query = obj?.get("query")?.jsonPrimitiveOrNull?.contentOrNull
            if (!query.isNullOrBlank()) rendererTitle else null
        }

        "workspace_shell" -> {
            val cmd = obj?.get("command")?.jsonPrimitiveOrNull?.contentOrNull
            if (!cmd.isNullOrBlank()) rendererTitle else null
        }

        "workspace_read_file", "workspace_write_file", "workspace_edit_file" -> {
            val path = obj?.get("path")?.jsonPrimitiveOrNull?.contentOrNull
            if (!path.isNullOrBlank()) rendererTitle else null
        }

        "calendar_create", "chart_display" -> {
            val title = obj?.get("title")?.jsonPrimitiveOrNull?.contentOrNull
            if (!title.isNullOrBlank()) rendererTitle else null
        }

        "phone_use" -> {
            val action = obj?.get("action")?.jsonPrimitiveOrNull?.contentOrNull
            if (!action.isNullOrBlank() && rendererTitle != toolName) rendererTitle else null
        }

        "use_skill" -> {
            val name = obj?.get("name")?.jsonPrimitiveOrNull?.contentOrNull
            if (!name.isNullOrBlank()) rendererTitle else null
        }

        // Canonical status formatter handles Calendar Query, Screen Time, JavaScript,
        // Clipboard, Time, TTS, Scrape Web, Recent Chats, Conversation Search, and MCP tools.
        "calendar_query",
        "get_screen_time",
        "eval_javascript",
        "clipboard_tool",
        "get_time_info",
        "text_to_speech",
        "scrape_web",
        "recent_chats",
        "conversation_search",
        -> null

        else -> {
            // Preserve custom titles for registered renderers (e.g. memory_* tools),
            // while letting unregistered/MCP tools use "Querying MCP…" / "Queried MCP".
            val isMemoryTool = toolName.startsWith("memory_")
            if (isMemoryTool) rendererTitle else null
        }
    }
}

/**
 * 工具执行耗时；执行中随时间刷新，没有计时（拒绝、问答、旧消息）时为 null
 */
@Composable
private fun rememberToolDuration(tool: UIMessagePart.Tool, loading: Boolean): Duration? {
    val startedAt = tool.startedAt
    val finishedAt = tool.finishedAt
    val running = loading && startedAt != null && finishedAt == null
    val now by produceState(Clock.System.now(), running) {
        while (running) {
            value = Clock.System.now()
            delay(100)
        }
    }
    return when {
        startedAt == null -> null
        finishedAt != null -> finishedAt - startedAt
        running -> now - startedAt
        else -> null
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChainOfThoughtScope.AskUserToolStep(
    tool: UIMessagePart.Tool,
    loading: Boolean,
    onToolAnswer: ((toolCallId: String, answer: String) -> Unit)?,
) {
    val isPending = tool.isPending
    val isAnswered = tool.approvalState is ToolApprovalState.Answered
    val arguments = tool.inputAsJson()

    // Parse questions from arguments
    val questions = remember(arguments) {
        runCatching {
            arguments.jsonObject["questions"]?.jsonArray?.map { q ->
                val obj = q.jsonObject
                AskUserQuestion(
                    id = obj["id"]?.jsonPrimitive?.contentOrNull ?: "",
                    question = obj["question"]?.jsonPrimitive?.contentOrNull ?: "",
                    options = obj["options"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList(),
                    selectionType = obj["selection_type"]?.jsonPrimitive?.contentOrNull ?: "text"
                )
            } ?: emptyList()
        }.getOrElse { emptyList() }
    }

    // Track answers for text/single questions
    val answers = remember { mutableStateMapOf<String, String>() }
    // Track selected options for multi questions
    val multiAnswers = remember { mutableStateMapOf<String, Set<String>>() }

    val firstQuestion = questions.firstOrNull()?.question ?: "..."

    // 等待回答时必须展开，否则看不到问题和输入框
    var expanded by remember { mutableStateOf(style == ChainOfThoughtStyle.CARD || isPending) }

    ControlledChainOfThoughtStep(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        icon = {
            val motionScheme = MaterialTheme.motionScheme
            AnimatedContent(
                targetState = loading,
                transitionSpec = {
                    (fadeIn(motionScheme.defaultEffectsSpec()) + scaleIn(motionScheme.defaultSpatialSpec(), initialScale = 0.75f)) togetherWith
                        (fadeOut(motionScheme.fastEffectsSpec()) + scaleOut(motionScheme.defaultSpatialSpec(), targetScale = 0.75f))
                },
                label = "ask_user_loading_icon",
            ) { isLoading ->
                if (isLoading) {
                    DotLoading(size = 10.dp)
                } else {
                    Icon(
                        imageVector = HugeIcons.BubbleChatQuestion,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = stepIconTint(),
                    )
                }
            }
        },
        label = {
            Text(
                text = if (questions.size <= 1) firstQuestion else stringResource(
                    R.string.chat_message_tool_ask_questions,
                    questions.size
                ),
                style = stepLabelTextStyle,
                color = stepLabelColor(),
                modifier = Modifier.shimmer(isLoading = loading),
                maxLines = stepLabelMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
        },
        content = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                questions.forEach { q ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = q.question,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        if (isPending && onToolAnswer != null) {
                            if (q.options.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    q.options.forEach { option ->
                                        val selectedOptions = multiAnswers[q.id] ?: emptySet()
                                        FilterChip(
                                            selected = if (q.selectionType == "multi") {
                                                option in selectedOptions
                                            } else {
                                                answers[q.id] == option
                                            },
                                            onClick = {
                                                if (q.selectionType == "multi") {
                                                    multiAnswers[q.id] = if (option in selectedOptions) {
                                                        selectedOptions - option
                                                    } else {
                                                        selectedOptions + option
                                                    }
                                                } else {
                                                    answers[q.id] = option
                                                }
                                            },
                                            label = {
                                                Text(
                                                    text = option,
                                                    style = MaterialTheme.typography.labelSmall,
                                                )
                                            },
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = answers[q.id] ?: "",
                                onValueChange = { answers[q.id] = it },
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = MaterialTheme.typography.bodySmall,
                                singleLine = false,
                                minLines = 1,
                                maxLines = 3,
                            )
                        } else if (isAnswered) {
                            // Show the user's answer
                            val answeredState = tool.approvalState as ToolApprovalState.Answered
                            val answerJson = runCatching {
                                JsonInstant.parseToJsonElement(answeredState.answer)
                            }.getOrNull()
                            val answerText = answerJson?.jsonObject?.get("answers")
                                ?.jsonObject?.get(q.id)?.jsonPrimitive?.contentOrNull
                                ?: answeredState.answer
                            Text(
                                text = answerText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                // Submit button
                if (isPending && onToolAnswer != null) {
                    FilledTonalButton(
                        onClick = {
                            val answerPayload = buildJsonObject {
                                put("answers", buildJsonObject {
                                    questions.forEach { q ->
                                        when (q.selectionType) {
                                            "multi" -> put(q.id, JsonPrimitive(
                                                (multiAnswers[q.id].orEmpty().toList() +
                                                    listOfNotNull(answers[q.id]?.takeIf { it.isNotBlank() }))
                                                    .joinToString(", ")
                                            ))
                                            else -> put(q.id, JsonPrimitive(answers[q.id] ?: ""))
                                        }
                                    }
                                })
                            }
                            onToolAnswer(tool.toolCallId, answerPayload.toString())
                        },
                        enabled = questions.all { q ->
                            when (q.selectionType) {
                                "multi" -> !multiAnswers[q.id].isNullOrEmpty() || !answers[q.id].isNullOrBlank()
                                else -> !answers[q.id].isNullOrBlank()
                            }
                        },
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Icon(
                            imageVector = HugeIcons.Tick01,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.chat_message_tool_submit),
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }
            }
        },
    )
}

private data class AskUserQuestion(
    val id: String,
    val question: String,
    val options: List<String>,
    val selectionType: String = "text", // "text" | "single" | "multi"
)

@Composable
private fun ToolDenyReasonDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.chat_message_tool_deny_dialog_title))
        },
        text = {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text(stringResource(R.string.chat_message_tool_deny_dialog_hint)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                minLines = 2,
                maxLines = 4
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(reason) }) {
                Text(stringResource(R.string.chat_message_tool_deny))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}
