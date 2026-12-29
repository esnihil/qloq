package io.github.esnihil.qloq.ui.pages.translator

import android.content.ClipData
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import kotlinx.coroutines.launch
import io.github.esnihil.qloq.ai.provider.ModelType
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.ArrowDataTransferVertical
import me.rerere.hugeicons.stroke.ArrowDown01
import me.rerere.hugeicons.stroke.Cancel01
import me.rerere.hugeicons.stroke.ClipboardPaste
import me.rerere.hugeicons.stroke.Copy01
import me.rerere.hugeicons.stroke.LanguageCircle
import me.rerere.hugeicons.stroke.Share08
import me.rerere.hugeicons.stroke.Stop
import me.rerere.hugeicons.stroke.Translate
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.data.datastore.findModelById
import io.github.esnihil.qloq.ui.components.ai.ModelSelector
import io.github.esnihil.qloq.ui.components.ai.TranslationLanguages
import io.github.esnihil.qloq.ui.components.ai.translationLanguageName
import io.github.esnihil.qloq.ui.components.nav.BackButton
import io.github.esnihil.qloq.ui.components.richtext.MarkdownBlock
import io.github.esnihil.qloq.ui.components.richtext.SelectableContent
import io.github.esnihil.qloq.ui.context.LocalToaster
import io.github.esnihil.qloq.ui.theme.GeistSansFontFamily
import io.github.esnihil.qloq.utils.getText
import io.github.esnihil.qloq.ui.toast.ToastType
import org.koin.androidx.compose.koinViewModel
import java.util.Locale

@Composable
fun TranslatorPage(vm: TranslatorVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val inputText by vm.inputText.collectAsStateWithLifecycle()
    val translatedText by vm.translatedText.collectAsStateWithLifecycle()
    val targetLanguage by vm.targetLanguage.collectAsStateWithLifecycle()
    val translating by vm.translating.collectAsStateWithLifecycle()
    val history = vm.history.collectAsLazyPagingItems()
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val toaster = LocalToaster.current
    val scope = rememberCoroutineScope()
    val copiedText = stringResource(R.string.copied)
    val errorText = stringResource(R.string.translator_page_error)

    // settings.init 为 true 时设置还没加载完，这时不提示没选模型
    val modelMissing = !settings.init && settings.providers.findModelById(settings.translateModeId) == null

    LaunchedEffect(Unit) {
        vm.errorFlow.collect { error ->
            toaster.show(error.message ?: errorText, type = ToastType.Error)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.translator_page_title),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = GeistSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                },
                navigationIcon = {
                    BackButton()
                },
                actions = {
                    ModelSelector(
                        modelId = settings.translateModeId,
                        onSelect = {
                            vm.updateSettings { latest -> latest.copy(translateModeId = it.id) }
                        },
                        providers = settings.providers,
                        type = ModelType.CHAT,
                        onlyIcon = true,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (modelMissing) {
                    item(key = "model_missing") {
                        ModelMissingTip(modifier = Modifier.animateItem())
                    }
                }

                item(key = "input") {
                    InputCard(
                        text = inputText,
                        onTextChange = vm::updateInputText,
                        onPaste = {
                            scope.launch {
                                clipboard.getClipEntry()?.clipData?.getText()?.let(vm::updateInputText)
                            }
                        },
                    )
                }

                item(key = "result") {
                    ResultCard(
                        text = translatedText,
                        targetLanguage = targetLanguage,
                        translating = translating,
                        onCopy = {
                            scope.launch {
                                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(null, translatedText)))
                                toaster.show(copiedText, type = ToastType.Success)
                            }
                        },
                        onShare = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, translatedText)
                            }
                            context.startActivity(Intent.createChooser(intent, null))
                        },
                        onUseAsInput = vm::useResultAsInput,
                    )
                }

                if (history.itemCount > 0) {
                    item(key = "history_header") {
                        TranslationHistoryHeader(
                            onClear = vm::clearHistory,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }

                items(
                    count = history.itemCount,
                    key = history.itemKey { it.id },
                ) { index ->
                    val entry = history[index] ?: return@items
                    TranslationHistoryItem(
                        entry = entry,
                        onClick = {
                            vm.restoreHistory(entry)
                            scope.launch { listState.animateScrollToItem(0) }
                        },
                        onDelete = { vm.deleteHistory(entry) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }

            TranslateToolbar(
                targetLanguage = targetLanguage,
                onLanguageSelected = vm::updateTargetLanguage,
                translating = translating,
                canTranslate = inputText.isNotBlank() && !modelMissing,
                onTranslate = vm::translate,
                onCancel = vm::cancelTranslation,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

// 短文本用大字号，长文本降下来，避免一屏只放得下几行
@Composable
private fun adaptiveTextStyle(text: String): TextStyle =
    if (text.length <= 80) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.bodyLarge

@Composable
private fun ModelMissingTip(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.translator_page_model_missing),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun InputCard(
    text: String,
    onTextChange: (String) -> Unit,
    onPaste: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.animateContentSize()) {
            TextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.translator_page_input_placeholder)) },
                textStyle = adaptiveTextStyle(text),
                minLines = 3,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                ),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.translator_page_char_count, text.length),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                AnimatedVisibility(
                    visible = text.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    IconButton(onClick = { onTextChange("") }) {
                        Icon(HugeIcons.Cancel01, contentDescription = stringResource(R.string.translator_page_clear_input))
                    }
                }
                FilledTonalIconButton(
                    onClick = onPaste,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Icon(HugeIcons.ClipboardPaste, contentDescription = stringResource(R.string.translator_page_paste))
                }
            }
        }
    }
}

@Composable
private fun ResultCard(
    text: String,
    targetLanguage: Locale,
    translating: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onUseAsInput: () -> Unit,
) {
    val hasResult = text.isNotBlank()
    val containerColor by animateColorAsState(
        targetValue = if (hasResult) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        label = "ResultCardContainer",
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .animateContentSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = translationLanguageName(targetLanguage),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = GeistSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            AnimatedVisibility(translating) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.onSurface,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }

            if (hasResult) {
                SelectableContent {
                    MarkdownBlock(
                        content = text,
                        style = adaptiveTextStyle(text),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else if (!translating) {
                Text(
                    text = stringResource(R.string.translator_page_result_placeholder),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(
                visible = hasResult && !translating,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                ) {
                    IconButton(onClick = onUseAsInput) {
                        Icon(HugeIcons.ArrowDataTransferVertical, contentDescription = stringResource(R.string.translator_page_use_as_input))
                    }
                    IconButton(onClick = onShare) {
                        Icon(HugeIcons.Share08, contentDescription = stringResource(R.string.share))
                    }
                    FilledTonalIconButton(
                        onClick = onCopy,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Icon(HugeIcons.Copy01, contentDescription = stringResource(R.string.copy))
                    }
                }
            }
        }
    }
}

@Composable
private fun TranslateToolbar(
    targetLanguage: Locale,
    onLanguageSelected: (Locale) -> Unit,
    translating: Boolean,
    canTranslate: Boolean,
    onTranslate: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box {
                Surface(
                    onClick = { menuExpanded = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = HugeIcons.LanguageCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = translationLanguageName(targetLanguage),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = GeistSansFontFamily,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                        Icon(
                            imageVector = HugeIcons.ArrowDown01,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    TranslationLanguages.forEach { language ->
                        DropdownMenuItem(
                            text = { Text(translationLanguageName(language)) },
                            onClick = {
                                onLanguageSelected(language)
                                menuExpanded = false
                            },
                        )
                    }
                }
            }

            Button(
                onClick = {
                    when {
                        translating -> onCancel()
                        canTranslate -> onTranslate()
                    }
                },
                enabled = translating || canTranslate,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (translating) {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    contentColor = if (translating) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                AnimatedContent(translating, label = "TranslateActionIcon") { isTranslating ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isTranslating) HugeIcons.Stop else HugeIcons.Translate,
                            contentDescription = stringResource(
                                if (isTranslating) R.string.translator_page_cancel else R.string.translator_page_translate
                            ),
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text(
                            text = stringResource(
                                if (isTranslating) R.string.translator_page_cancel else R.string.translator_page_translate
                            )
                        )
                    }
                }
            }
        }
    }
}
