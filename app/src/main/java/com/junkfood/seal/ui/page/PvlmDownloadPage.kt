package com.junkfood.seal.ui.page

import android.app.Activity
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.junkfood.seal.download.DownloaderV2
import com.junkfood.seal.download.Task
import com.junkfood.seal.download.Task.DownloadState
import com.junkfood.seal.ui.component.AdManager
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialogViewModel.Action
import com.junkfood.seal.ui.page.downloadv2.configure.FormatPage
import com.junkfood.seal.ui.page.downloadv2.configure.PlaylistSelectionPage
import com.junkfood.seal.util.CONVERT_MP3
import com.junkfood.seal.util.DownloadUtil
import com.junkfood.seal.util.FORMAT_COMPATIBILITY
import com.junkfood.seal.util.FileUtil
import com.junkfood.seal.util.HIGH
import com.junkfood.seal.util.LOW
import com.junkfood.seal.util.MEDIUM
import com.junkfood.seal.util.RES_1080P
import com.junkfood.seal.util.RES_480P
import com.junkfood.seal.util.RES_720P
import com.junkfood.seal.util.RES_HIGHEST
import com.junkfood.seal.util.makeToast
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PvlmDownloadPage(
    dialogViewModel: DownloadDialogViewModel,
    downloader: DownloaderV2 = koinInject(),
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val taskMap = downloader.getTaskStateMap()

    var urlText by rememberSaveable { mutableStateOf("") }
    var isAudio by rememberSaveable { mutableStateOf(false) }
    var videoRes by rememberSaveable { mutableIntStateOf(RES_HIGHEST) }
    var audioQual by rememberSaveable { mutableIntStateOf(HIGH) }

    val selectionState by dialogViewModel.selectionStateFlow.collectAsStateWithLifecycle()
    val sheetState by dialogViewModel.sheetStateFlow.collectAsStateWithLifecycle()

    LaunchedEffect(sheetState) {
        if (sheetState is DownloadDialogViewModel.SheetState.Configure) {
            val urls = (sheetState as DownloadDialogViewModel.SheetState.Configure).urlList
            if (urls.isNotEmpty()) {
                urlText = urls.first()
            }
            dialogViewModel.postAction(Action.HideSheet)
        }
    }

    fun buildPreferences(): DownloadUtil.DownloadPreferences {
        return DownloadUtil.DownloadPreferences.createFromPreferences().copy(
            extractAudio = isAudio,
            videoFormat = FORMAT_COMPATIBILITY,
            videoResolution = videoRes,
            convertAudio = isAudio,
            audioConvertFormat = CONVERT_MP3,
            audioQuality = audioQual,
        )
    }

    val tasks = taskMap.entries.toList().sortedByDescending { it.key.timeCreated }
    val hasActiveDownloads =
        tasks.any { (_, st) ->
            st.downloadState is DownloadState.Running ||
                st.downloadState is DownloadState.FetchingInfo ||
                st.downloadState is DownloadState.Idle
        }

    Box(
        modifier =
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top Brand Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier =
                            Modifier.size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "PVLM AV DOWNLOADER",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Fast Video & Audio Downloader",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Main URL & Options Card (LocalDrop Style)
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // URL Input
                        OutlinedTextField(
                            value = urlText,
                            onValueChange = { urlText = it },
                            placeholder = {
                                Text(
                                    "Paste video or audio URL…",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 14.sp,
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors =
                                OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.background,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                ),
                            trailingIcon = {
                                if (urlText.isNotEmpty()) {
                                    IconButton(onClick = { urlText = "" }) {
                                        Icon(
                                            Icons.Outlined.Close,
                                            contentDescription = "Clear",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = {
                                            clipboard.getText()?.text?.trim()?.let {
                                                if (it.isNotEmpty()) urlText = it
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Outlined.ContentPaste,
                                            contentDescription = "Paste",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // Video / Audio Segmented Pill
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(4.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                SegmentPill(
                                    selected = !isAudio,
                                    label = "Video (MP4)",
                                    icon = Icons.Outlined.VideoFile,
                                    modifier = Modifier.weight(1f),
                                    onClick = { isAudio = false },
                                )
                                SegmentPill(
                                    selected = isAudio,
                                    label = "Audio (MP3)",
                                    icon = Icons.Outlined.AudioFile,
                                    modifier = Modifier.weight(1f),
                                    onClick = { isAudio = true },
                                )
                            }
                        }

                        // Quality Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (!isAudio) {
                                listOf(
                                    RES_HIGHEST to "Best",
                                    RES_1080P to "1080p",
                                    RES_720P to "720p",
                                    RES_480P to "480p",
                                ).forEach { (res, label) ->
                                    QualityChip(
                                        label = label,
                                        selected = videoRes == res,
                                        modifier = Modifier.weight(1f),
                                        onClick = { videoRes = res },
                                    )
                                }
                            } else {
                                listOf(
                                    HIGH to "High",
                                    MEDIUM to "Medium",
                                    LOW to "Low",
                                ).forEach { (q, label) ->
                                    QualityChip(
                                        label = label,
                                        selected = audioQual == q,
                                        modifier = Modifier.weight(1f),
                                        onClick = { audioQual = q },
                                    )
                                }
                            }
                        }

                        // Action Buttons Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val cleanUrl = urlText.trim()
                                    if (cleanUrl.isEmpty()) {
                                        context.makeToast("Paste a URL first")
                                    } else {
                                        dialogViewModel.postAction(
                                            Action.FetchFormats(
                                                url = cleanUrl,
                                                audioOnly = isAudio,
                                                preferences = buildPreferences(),
                                            )
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Tune,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Formats", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }

                            Button(
                                onClick = {
                                    val cleanUrl = urlText.trim()
                                    if (cleanUrl.isEmpty()) {
                                        context.makeToast("Paste a URL first")
                                    } else {
                                        if (!hasActiveDownloads) {
                                            (context as? Activity)?.let {
                                                AdManager.showInterstitial(it)
                                            }
                                        }
                                        dialogViewModel.postAction(
                                            Action.DownloadWithPreset(
                                                urlList = listOf(cleanUrl),
                                                preferences = buildPreferences(),
                                            )
                                        )
                                        urlText = ""
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors =
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White,
                                    ),
                                contentPadding = PaddingValues(vertical = 12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    Icons.Outlined.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isAudio) "Download Audio" else "Download Video",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    }
                }
            }

            // Downloads Section Header
            item {
                Text(
                    text = if (tasks.isEmpty()) "RECENT ACTIVITY" else "DOWNLOADS (${tasks.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }

            if (tasks.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Download,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = "No active downloads",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Paste a link above and tap Download",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(tasks, key = { it.key.id }) { (task, state) ->
                    DownloadTaskCard(
                        task = task,
                        state = state,
                        onCancel = { downloader.cancel(task) },
                        onRestart = { downloader.restart(task) },
                        onRemove = { downloader.remove(task) },
                        onOpen = { path -> FileUtil.openFile(path) { context.makeToast("Cannot open file") } },
                    )
                }
            }
        }

        // Preserve existing Seal Format & Playlist selection sheets
        when (val sel = selectionState) {
            is DownloadDialogViewModel.SelectionState.FormatSelection -> {
                FormatPage(
                    state = sel,
                    onDismissRequest = { dialogViewModel.postAction(Action.Reset) },
                )
            }
            is DownloadDialogViewModel.SelectionState.PlaylistSelection -> {
                PlaylistSelectionPage(
                    state = sel,
                    onDismissRequest = { dialogViewModel.postAction(Action.Reset) },
                )
            }
            else -> Unit
        }
    }
}

@Composable
private fun SegmentPill(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(vertical = 9.dp, horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun QualityChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color =
            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            else MaterialTheme.colorScheme.surfaceContainer,
        border =
            BorderStroke(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline,
            ),
        modifier = modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier.padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DownloadTaskCard(
    task: Task,
    state: Task.State,
    onCancel: () -> Unit,
    onRestart: () -> Unit,
    onRemove: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val ds = state.downloadState
    val title = state.viewState.title.ifBlank { task.url }

    val statusText =
        when (ds) {
            is DownloadState.Running -> {
                val pct = (ds.progress * 100).toInt().coerceIn(0, 100)
                if (ds.progress > 0f) "Downloading • $pct%" else "Downloading…"
            }
            is DownloadState.FetchingInfo -> "Fetching info…"
            is DownloadState.ReadyWithInfo -> "Ready"
            is DownloadState.Completed -> "Completed"
            is DownloadState.Canceled -> "Canceled"
            is DownloadState.Error -> "Failed: ${ds.throwable.message ?: "Error"}"
            DownloadState.Idle -> "Queued…"
        }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = statusText,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color =
                            when (ds) {
                                is DownloadState.Error -> MaterialTheme.colorScheme.error
                                is DownloadState.Completed -> Color(0xFF10B981)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                    )
                }

                when (ds) {
                    is DownloadState.Running,
                    is DownloadState.FetchingInfo -> {
                        IconButton(onClick = onCancel) {
                            Icon(Icons.Outlined.Close, contentDescription = "Cancel")
                        }
                    }
                    is DownloadState.Completed -> {
                        ds.filePath?.let { path ->
                            IconButton(onClick = { onOpen(path) }) {
                                Icon(
                                    Icons.Outlined.PlayArrow,
                                    contentDescription = "Open",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        IconButton(onClick = onRemove) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove")
                        }
                    }
                    is DownloadState.Error,
                    is DownloadState.Canceled -> {
                        IconButton(onClick = onRestart) {
                            Icon(
                                Icons.Outlined.Refresh,
                                contentDescription = "Retry",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = onRemove) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove")
                        }
                    }
                    else -> {
                        IconButton(onClick = onRemove) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove")
                        }
                    }
                }
            }

            if (ds is DownloadState.Running) {
                if (ds.progress > 0f) {
                    LinearProgressIndicator(
                        progress = { ds.progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                }
            } else if (ds is DownloadState.FetchingInfo) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )
            }
        }
    }
}
