package io.github.esnihil.qloq.ui.pages.webview

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.core.content.FileProvider
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.ArrowRight01
import me.rerere.hugeicons.stroke.Bug01
import me.rerere.hugeicons.stroke.Earth
import me.rerere.hugeicons.stroke.Refresh01
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import me.rerere.hugeicons.stroke.MoreVertical
import io.github.esnihil.qloq.ui.components.nav.BackButton
import io.github.esnihil.qloq.ui.context.LocalToaster
import io.github.esnihil.qloq.ui.theme.JetbrainsMono
import io.github.esnihil.qloq.ui.toast.ToastType
import io.github.esnihil.qloq.ui.webview.WEB_VIEW_BASE_URL
import io.github.esnihil.qloq.ui.webview.WebView
import io.github.esnihil.qloq.ui.webview.WebViewContentCache
import io.github.esnihil.qloq.ui.webview.rememberWebViewState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebViewPage(url: String, contentId: String) {
    val context = LocalContext.current
    val toaster = LocalToaster.current
    val cachedContent = remember(url, contentId) {
        if (url.isEmpty() && contentId.isNotEmpty()) {
            WebViewContentCache.load(context.cacheDir, contentId).orEmpty()
        } else {
            null
        }
    }
    val state = if (url.isNotEmpty()) {
        rememberWebViewState(
            url = url,
            settings = {
                builtInZoomControls = true
                displayZoomControls = false
                useWideViewPort = true
                loadWithOverviewMode = true
            })
    } else {
        rememberWebViewState(
            data = cachedContent.orEmpty(),
            baseUrl = WEB_VIEW_BASE_URL,
            mimeType = "text/html",
            settings = {
                builtInZoomControls = true
                displayZoomControls = false
                useWideViewPort = true
                loadWithOverviewMode = true
            }
        )
    }
    val isLocalContent = (url.isEmpty() && contentId.isNotEmpty()) ||
        state.currentUrl?.startsWith(WEB_VIEW_BASE_URL) == true
    val referencesLocalAssets = cachedContent?.contains("qloq.local/assets/") == true ||
        state.currentUrl?.contains("qloq.local/assets/") == true
    val showOpenInBrowser = !referencesLocalAssets && (
        (!isLocalContent && !state.currentUrl.isNullOrBlank()) ||
            (isLocalContent && !cachedContent.isNullOrEmpty())
        )

    var showDropdown by remember { mutableStateOf(false) }
    var showConsoleSheet by remember { mutableStateOf(false) }
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)

    BackHandler(state.canGoBack) {
        state.goBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.pageTitle?.takeIf { it.isNotEmpty() } ?: state.currentUrl
                        ?: "",
                        maxLines = 1,
                        style = MaterialTheme.typography.titleSmall
                    )
                },
                navigationIcon = {
                    BackButton()
                },
                actions = {
                    IconButton(onClick = { state.reload() }) {
                        Icon(HugeIcons.Refresh01, contentDescription = "Refresh")
                    }

                    IconButton(
                        onClick = { state.goForward() },
                        enabled = state.canGoForward
                    ) {
                        Icon(HugeIcons.ArrowRight01, contentDescription = "Forward")
                    }

                    val urlHandler = LocalUriHandler.current
                    IconButton(
                        onClick = { showDropdown = true }
                    ) {
                        Icon(HugeIcons.MoreVertical, contentDescription = "More options")

                        DropdownMenu(
                            expanded = showDropdown,
                            onDismissRequest = { showDropdown = false }
                        ) {
                            if (showOpenInBrowser) {
                                DropdownMenuItem(
                                    text = { Text("Open in Browser") },
                                    leadingIcon = { Icon(HugeIcons.Earth, contentDescription = null) },
                                    onClick = {
                                        showDropdown = false
                                        if (isLocalContent) {
                                            val htmlOrSvg = cachedContent.orEmpty()
                                            val trimmed = htmlOrSvg.trimStart()
                                            val isSvg = trimmed.startsWith("<svg", ignoreCase = true) ||
                                                (trimmed.startsWith("<?xml", ignoreCase = true) &&
                                                    trimmed.contains("<svg", ignoreCase = true) &&
                                                    !trimmed.contains("<html", ignoreCase = true))
                                            val fileName = if (isSvg) "qloq_preview.svg" else "qloq_preview.html"
                                            val mimeType = if (isSvg) "image/svg+xml" else "text/html"
                                            try {
                                                val file = File(context.cacheDir, fileName).apply {
                                                    writeText(htmlOrSvg)
                                                }
                                                val uri = FileProvider.getUriForFile(
                                                    context,
                                                    "${context.packageName}.fileprovider",
                                                    file,
                                                )
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(uri, mimeType)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(intent)
                                            } catch (_: Exception) {
                                                toaster.show(
                                                    message = "No app found to open this file",
                                                    type = ToastType.Error,
                                                )
                                            }
                                        } else {
                                            state.currentUrl?.let { currentUrl ->
                                                if (currentUrl.isNotBlank()) {
                                                    urlHandler.openUri(currentUrl)
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Console Logs") },
                                leadingIcon = { Icon(HugeIcons.Bug01, contentDescription = null) },
                                onClick = {
                                    showDropdown = false
                                    showConsoleSheet = true
                                }
                            )
                        }
                    }
                }
            )
        }
    ) {
        WebView(
            state = state,
            modifier = Modifier
                .fillMaxSize()
                .padding(it),
        )
    }

    if (showConsoleSheet) {
        ModalBottomSheet(
            onDismissRequest = { showConsoleSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Console Logs",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                SelectionContainer {
                    LazyColumn {
                        items(state.consoleMessages) { message ->
                            Text(
                                text = "${message.messageLevel().name}: ${message.message()}\n" +
                                    "Source: ${message.sourceId()}:${message.lineNumber()}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetbrainsMono,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                color = when (message.messageLevel().name) {
                                    "ERROR" -> MaterialTheme.colorScheme.error
                                    "WARNING" -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }

                if (state.consoleMessages.isEmpty()) {
                    Text(
                        text = "No console messages",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}
