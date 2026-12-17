package com.pvlm.av.downloader.ui.page

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Queue
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pvlm.av.downloader.download.DownloaderV2
import com.pvlm.av.downloader.download.Task
import com.pvlm.av.downloader.download.Task.DownloadState
import com.pvlm.av.downloader.ui.component.OneUIConfirmDialog
import com.pvlm.av.downloader.ui.component.OneUIGroupCard
import com.pvlm.av.downloader.ui.component.OneUIGroupTitle
import com.pvlm.av.downloader.ui.component.OneUIPaginationBar
import com.pvlm.av.downloader.ui.component.iosRubberBand
import com.pvlm.av.downloader.ui.component.oneUILazyItemShape
import com.pvlm.av.downloader.ui.theme.LocalOneUIExtras
import com.pvlm.av.downloader.ui.theme.LocalPvlmLayoutPadding
import com.pvlm.av.downloader.util.FileUtil
import com.pvlm.av.downloader.util.makeToast
import org.koin.compose.koinInject

private const val QUEUE_PAGE_SIZE = 15

@Composable
fun PvlmQueuePage(downloader: DownloaderV2 = koinInject()) {
    val context = LocalContext.current
    val extras = LocalOneUIExtras.current
    val hPad = LocalPvlmLayoutPadding.current
    val allTasks = downloader.getTaskStateMap().entries.toList().sortedByDescending { it.key.timeCreated }

    var page by rememberSaveable { mutableIntStateOf(0) }
    var confirmCancelTask by remember { mutableStateOf<Task?>(null) }
    var confirmRemoveTask by remember { mutableStateOf<Task?>(null) }
    var confirmClearDone by remember { mutableStateOf(false) }
    val totalPages = ((allTasks.size + QUEUE_PAGE_SIZE - 1) / QUEUE_PAGE_SIZE).coerceAtLeast(1)
    val safePage = page.coerceIn(0, totalPages - 1)
    val pageItems = allTasks.drop(safePage * QUEUE_PAGE_SIZE).take(QUEUE_PAGE_SIZE)

    LazyColumn(
        modifier =
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .iosRubberBand(),
        contentPadding = PaddingValues(start = hPad, end = hPad, top = 12.dp, bottom = 150.dp),
    ) {
        item(key = "q_title") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Queue",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                        lineHeight = 38.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${allTasks.size} task${if (allTasks.size == 1) "" else "s"}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val removable = allTasks.filter { (_, st) ->
                    st.downloadState is DownloadState.Completed ||
                        st.downloadState is DownloadState.Error ||
                        st.downloadState is DownloadState.Canceled
                }
                if (removable.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = extras.accentSoft,
                        modifier =
                            Modifier.clip(RoundedCornerShape(999.dp)).clickable {
                                confirmClearDone = true
                            },
                    ) {
                        Text(
                            text = "Clear done",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }

        if (pageItems.isEmpty()) {
            item(key = "q_empty") {
                OneUIGroupCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Queue,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(30.dp),
                        )
                        Text(
                            text = "Queue is empty",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Active and finished download jobs appear here",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            item(key = "q_group") { OneUIGroupTitle("All tasks") }
            itemsIndexed(items = pageItems, key = { _, e -> e.key.id }) { idx, (task, state) ->
                val ds = state.downloadState
                val shape = oneUILazyItemShape(idx, pageItems.lastIndex)
                val title = state.viewState.title.ifBlank { task.url }
                val progress = if (ds is DownloadState.Running) ds.progress.coerceIn(0f, 1f) else 0f
                val status =
                    when (ds) {
                        is DownloadState.Running ->
                            if (progress > 0f) "Downloading · ${(progress * 100).toInt()}%"
                            else "Downloading…"
                        is DownloadState.FetchingInfo -> "Extracting…"
                        is DownloadState.ReadyWithInfo -> "Ready"
                        is DownloadState.Completed -> "Completed"
                        is DownloadState.Canceled -> "Canceled"
                        is DownloadState.Error -> "Failed: ${ds.throwable.message ?: "Error"}"
                        DownloadState.Idle -> "Queued…"
                    }

                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = status,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color =
                                    when (ds) {
                                        is DownloadState.Error -> MaterialTheme.colorScheme.error
                                        is DownloadState.Completed -> extras.success
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                        }
                        when (ds) {
                            is DownloadState.Running,
                            is DownloadState.FetchingInfo -> {
                                IconButton(onClick = { confirmCancelTask = task }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Cancel")
                                }
                            }
                            is DownloadState.Completed -> {
                                ds.filePath?.let { path ->
                                    IconButton(
                                        onClick = {
                                            FileUtil.openFile(path) {
                                                context.makeToast("Cannot open file")
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Outlined.PlayArrow,
                                            contentDescription = "Open",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                IconButton(onClick = { confirmRemoveTask = task }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove")
                                }
                            }
                            is DownloadState.Error,
                            is DownloadState.Canceled -> {
                                IconButton(onClick = { downloader.restart(task) }) {
                                    Icon(
                                        Icons.Outlined.Refresh,
                                        contentDescription = "Retry",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(onClick = { confirmRemoveTask = task }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove")
                                }
                            }
                            else -> {
                                IconButton(onClick = { confirmRemoveTask = task }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove")
                                }
                            }
                        }
                    }
                    if (ds is DownloadState.Running) {
                        if (progress > 0f) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            )
                        }
                    }
                }
            }
            item(key = "q_pager") {
                OneUIPaginationBar(
                    currentPage = safePage,
                    totalPages = totalPages,
                    onPrev = { page = (safePage - 1).coerceAtLeast(0) },
                    onNext = { page = (safePage + 1).coerceAtMost(totalPages - 1) },
                )
            }
        }
    }

    confirmCancelTask?.let { task ->
        OneUIConfirmDialog(
            title = "Cancel download?",
            message = "Stop this active download task now?",
            confirmLabel = "Stop",
            onConfirm = { downloader.cancel(task) },
            onDismiss = { confirmCancelTask = null },
        )
    }

    confirmRemoveTask?.let { task ->
        OneUIConfirmDialog(
            title = "Remove from queue?",
            message = "Remove this task from your queue list?",
            confirmLabel = "Remove",
            onConfirm = { downloader.remove(task) },
            onDismiss = { confirmRemoveTask = null },
        )
    }

    if (confirmClearDone) {
        OneUIConfirmDialog(
            title = "Clear finished tasks?",
            message = "Remove all completed, canceled, and failed items from the queue?",
            confirmLabel = "Clear",
            onConfirm = {
                allTasks
                    .filter { (_, st) ->
                        st.downloadState is DownloadState.Completed ||
                            st.downloadState is DownloadState.Error ||
                            st.downloadState is DownloadState.Canceled
                    }
                    .forEach { (t, _) -> downloader.remove(t) }
            },
            onDismiss = { confirmClearDone = false },
        )
    }
}
