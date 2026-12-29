package io.github.esnihil.qloq.ui.pages.mediacreation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Add01
import me.rerere.hugeicons.stroke.Delete01
import me.rerere.hugeicons.stroke.ImageToVideo
import me.rerere.hugeicons.stroke.PencilEdit01
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.Screen
import io.github.esnihil.qloq.data.model.MediaCreationSession
import io.github.esnihil.qloq.ui.components.nav.BackButton
import io.github.esnihil.qloq.ui.components.ui.ItemAction
import io.github.esnihil.qloq.ui.components.ui.ItemActionMenu
import io.github.esnihil.qloq.ui.context.LocalNavController
import io.github.esnihil.qloq.ui.hooks.heroContainer
import io.github.esnihil.qloq.ui.theme.GeistSansFontFamily
import io.github.esnihil.qloq.utils.plus
import io.github.esnihil.qloq.utils.toMessageTimeString
import io.github.esnihil.qloq.ui.components.QloqConfirmDialog
import org.koin.androidx.compose.koinViewModel
import java.io.File
import java.time.ZoneId
import kotlin.uuid.Uuid

/**
 * 媒体创作的入口：列出所有会话，点进去是这个会话的创作页（[MediaCreationPage]）。
 */
@Composable
fun MediaCreationSessionsPage(vm: MediaCreationSessionsVM = koinViewModel()) {
    val navController = LocalNavController.current
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var renaming by remember { mutableStateOf<MediaCreationSession?>(null) }
    var deleting by remember { mutableStateOf<MediaCreationSession?>(null) }
    val listState = rememberLazyListState()
    // 列表滚动后把按钮收成只剩图标，少挡一点内容
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }

    val open: (Uuid) -> Unit = { id ->
        navController.navigate(Screen.MediaCreation(id.toString())) { launchSingleTop = true }
    }

    Scaffold(
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.media_creation_title),
                        fontFamily = GeistSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = { BackButton() },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text(stringResource(R.string.media_creation_page_new_session)) },
                icon = { Icon(HugeIcons.Add01, contentDescription = null) },
                onClick = { vm.newSession(open) },
                expanded = fabExpanded,
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.onSurface,
                contentColor = MaterialTheme.colorScheme.surface,
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            // 底部留出悬浮按钮的位置，最后一项的菜单才点得到
            contentPadding = innerPadding + PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
            // 会话之间互不相关，各自一张卡片，不做成分组
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (sessions?.isEmpty() == true) {
                item {
                    EmptySessionsState(modifier = Modifier.fillParentMaxHeight(0.7f))
                }
            }

            items(sessions.orEmpty(), key = { it.id.toString() }) { session ->
                SessionItem(
                    session = session,
                    resolve = vm::resolve,
                    onOpen = { open(session.id) },
                    onRename = { renaming = session },
                    onDelete = { deleting = session },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    renaming?.let { session ->
        RenameSessionDialog(
            initialTitle = session.title,
            onConfirm = { title ->
                vm.rename(session.id, title)
                renaming = null
            },
            onDismiss = { renaming = null },
        )
    }

    QloqConfirmDialog(
        show = deleting != null,
        title = stringResource(R.string.confirm_delete),
        confirmText = stringResource(R.string.delete),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
            deleting?.let { vm.delete(it.id) }
            deleting = null
        },
        onDismiss = { deleting = null },
    ) {
        val session = deleting
        Text(
            stringResource(
                if ((session?.activeCount ?: 0) > 0) {
                    R.string.media_creation_page_delete_session_active_text
                } else {
                    R.string.media_creation_page_delete_session_text
                },
                session?.title?.ifBlank { null } ?: stringResource(R.string.media_creation_page_new_session),
                session?.nodeCount ?: 0,
            )
        )
    }
}

@Composable
private fun EmptySessionsState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = 16.dp)
                .size(112.dp)
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(16.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = HugeIcons.ImageToVideo,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(R.string.media_creation_page_sessions_empty),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = GeistSansFontFamily,
                fontWeight = FontWeight.SemiBold,
            ),
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.media_creation_page_sessions_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private val SessionItemShape = RoundedCornerShape(16.dp)
private val SessionLeadingSize = 48.dp
private val SessionLeadingShape = RoundedCornerShape(12.dp)

@Composable
private fun SessionItem(
    session: MediaCreationSession,
    resolve: (String) -> File,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onOpen,
        shape = SessionItemShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .heroContainer(mediaCreationHeroKey(session.id.toString()), SessionItemShape),
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val shape = SessionLeadingShape
            val cover = session.cover
            when {
                session.activeCount > 0 -> Box(
                    modifier = Modifier
                        .size(SessionLeadingSize)
                        .background(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = shape),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                cover != null -> MediaThumbnail(
                    file = remember(cover.path) { resolve(cover.path) },
                    isVideo = cover.isVideo,
                    poster = cover.posterPath?.let(resolve),
                    playIconSize = 8.dp,
                    modifier = Modifier
                        .size(SessionLeadingSize)
                        .clip(shape),
                )

                else -> Box(
                    modifier = Modifier
                        .size(SessionLeadingSize)
                        .background(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = shape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = HugeIcons.ImageToVideo,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = session.title.ifBlank { stringResource(R.string.media_creation_page_new_session) },
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = GeistSansFontFamily,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val time = remember(session.updateAt) {
                    session.updateAt.atZone(ZoneId.systemDefault()).toLocalDateTime().toMessageTimeString()
                }
                Text(
                    text = listOfNotNull(
                        stringResource(R.string.media_creation_page_record_count, session.nodeCount),
                        stringResource(R.string.media_creation_page_active_count, session.activeCount)
                            .takeIf { session.activeCount > 0 },
                        time,
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            ItemActionMenu(
                actions = listOf(
                    ItemAction(
                        text = stringResource(R.string.common_rename),
                        icon = HugeIcons.PencilEdit01,
                        onClick = onRename,
                    ),
                    ItemAction(
                        text = stringResource(R.string.delete),
                        icon = HugeIcons.Delete01,
                        destructive = true,
                        onClick = onDelete,
                    ),
                )
            )
        }
    }
}
