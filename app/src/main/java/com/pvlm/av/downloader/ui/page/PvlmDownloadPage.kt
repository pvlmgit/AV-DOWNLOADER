package com.pvlm.av.downloader.ui.page

import android.app.Activity
import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Canvas
import com.pvlm.av.downloader.ui.theme.PvlmUiPrefs
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pvlm.av.downloader.database.objects.DownloadedVideoInfo
import com.pvlm.av.downloader.download.DownloaderV2
import com.pvlm.av.downloader.download.Task
import com.pvlm.av.downloader.download.Task.DownloadState
import com.pvlm.av.downloader.ui.common.LocalDarkTheme
import com.pvlm.av.downloader.ui.component.AdBanner
import com.pvlm.av.downloader.ui.component.AdManager
import com.pvlm.av.downloader.util.DarkThemePreference
import com.pvlm.av.downloader.util.PreferenceUtil
import com.pvlm.av.downloader.ui.component.OneUIEasing
import com.pvlm.av.downloader.ui.component.OneUIGroupCard
import com.pvlm.av.downloader.ui.component.OneUIGroupTitle
import com.pvlm.av.downloader.ui.component.OneUIRow
import com.pvlm.av.downloader.ui.component.iosRubberBand
import com.pvlm.av.downloader.ui.component.showDownloadPopupNotification
import com.pvlm.av.downloader.ui.theme.LocalOneUIExtras
import com.pvlm.av.downloader.ui.theme.LocalPvlmLayoutPadding
import com.pvlm.av.downloader.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.pvlm.av.downloader.ui.page.downloadv2.configure.DownloadDialogViewModel.Action
import com.pvlm.av.downloader.ui.page.downloadv2.configure.FormatPage
import com.pvlm.av.downloader.ui.page.downloadv2.configure.PlaylistSelectionPage
import com.pvlm.av.downloader.util.CONVERT_MP3
import com.pvlm.av.downloader.util.DatabaseUtil
import com.pvlm.av.downloader.util.DownloadUtil
import com.pvlm.av.downloader.util.FORMAT_COMPATIBILITY
import com.pvlm.av.downloader.util.FileUtil
import com.pvlm.av.downloader.util.HIGH
import com.pvlm.av.downloader.util.LOW
import com.pvlm.av.downloader.util.MEDIUM
import com.pvlm.av.downloader.util.RES_1080P
import com.pvlm.av.downloader.util.RES_480P
import com.pvlm.av.downloader.util.RES_720P
import com.pvlm.av.downloader.util.RES_HIGHEST
import com.pvlm.av.downloader.util.PvlmAudioController
import com.pvlm.av.downloader.util.makeToast
import java.io.File
import org.koin.compose.koinInject

@Composable
fun PvlmDownloadPage(
    dialogViewModel: DownloadDialogViewModel,
    onSeeAllFiles: () -> Unit,
    downloader: DownloaderV2 = koinInject(),
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val taskMap = downloader.getTaskStateMap()

    var urlText by rememberSaveable { mutableStateOf("") }
    var isAudio by rememberSaveable { mutableStateOf(PvlmUiPrefs.defaultAudioOnly) }
    var videoRes by rememberSaveable { mutableIntStateOf(RES_HIGHEST) }
    var audioQual by rememberSaveable { mutableIntStateOf(HIGH) }
    var isPlaylistMode by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(PvlmUiPrefs.defaultAudioOnly) {
        isAudio = PvlmUiPrefs.defaultAudioOnly
    }

    val selectionState by dialogViewModel.selectionStateFlow.collectAsStateWithLifecycle()
    val sheetState by dialogViewModel.sheetStateFlow.collectAsStateWithLifecycle()
    val history by DatabaseUtil.getDownloadHistoryFlow().collectAsStateWithLifecycle(emptyList())

    LaunchedEffect(sheetState) {
        if (sheetState is DownloadDialogViewModel.SheetState.Configure) {
            val urls = (sheetState as DownloadDialogViewModel.SheetState.Configure).urlList
            if (urls.isNotEmpty()) urlText = urls.first()
            dialogViewModel.postAction(Action.HideSheet)
        }
    }

    val trimmedUrl = urlText.trim()
    val isUrlValid =
        trimmedUrl.startsWith("http://", ignoreCase = true) ||
            trimmedUrl.startsWith("https://", ignoreCase = true)
    val isPlaylistUrl =
        isUrlValid &&
            (trimmedUrl.contains("list=", ignoreCase = true) ||
                trimmedUrl.contains("/playlist", ignoreCase = true) ||
                trimmedUrl.contains("/sets/", ignoreCase = true) ||
                trimmedUrl.contains("/album/", ignoreCase = true) ||
                trimmedUrl.contains("/albums/", ignoreCase = true))

    LaunchedEffect(trimmedUrl) {
        if (isPlaylistUrl) isPlaylistMode = true
        else if (trimmedUrl.isEmpty()) isPlaylistMode = false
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

    val activeTasks = taskMap.entries.toList().sortedByDescending { it.key.timeCreated }
    val hasActiveDownloads =
        activeTasks.any { (_, st) ->
            st.downloadState is DownloadState.Running ||
                st.downloadState is DownloadState.FetchingInfo ||
                st.downloadState is DownloadState.Idle
        }
    val completedIds =
        activeTasks
            .filter { (_, st) -> st.downloadState is DownloadState.Completed }
            .map { it.key.id }
            .toSet()
    val shownCompletedIds = androidx.compose.runtime.remember { mutableSetOf<String>() }
    LaunchedEffect(completedIds, hasActiveDownloads) {
        val newlyCompleted = completedIds - shownCompletedIds
        if (newlyCompleted.isNotEmpty() && !hasActiveDownloads) {
            shownCompletedIds.addAll(newlyCompleted)
            (context as? Activity)?.let { AdManager.showInterstitial(it) }
        }
    }
    val recentFiles = history.reversed().take(4)

    Box(
        modifier =
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
    ) {
        val hPad = LocalPvlmLayoutPadding.current
        LazyColumn(
            modifier = Modifier.fillMaxSize().iosRubberBand(),
            contentPadding = PaddingValues(start = hPad, end = hPad, top = 14.dp, bottom = 150.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Clean Brand Header: Logo (42dp) | Upper: PVLM AV DOWNLOADER + Bottom: Prince Vic Lacson Mayordo | Far-right: Dark/Light toggle
            item {
                val isDark = LocalDarkTheme.current.isDarkTheme()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        // Professional custom geometric brand emblem (46dp)
                        val accentColor = MaterialTheme.colorScheme.primary
                        Box(
                            modifier =
                                Modifier.size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors =
                                                listOf(
                                                    accentColor,
                                                    accentColor.copy(
                                                        red = (accentColor.red * 0.7f),
                                                        green = (accentColor.green * 0.75f),
                                                        blue = (accentColor.blue * 0.95f).coerceAtMost(1f),
                                                    ),
                                                )
                                        )
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.size(26.dp)) {
                                val w = size.width
                                val h = size.height
                                // Crisp geometric downward arrow + base bar
                                val arrow = Path().apply {
                                    moveTo(w * 0.5f, h * 0.14f)
                                    lineTo(w * 0.5f, h * 0.64f)
                                    moveTo(w * 0.26f, h * 0.44f)
                                    lineTo(w * 0.5f, h * 0.68f)
                                    lineTo(w * 0.74f, h * 0.44f)
                                }
                                drawPath(
                                    path = arrow,
                                    color = Color.White,
                                    style =
                                        Stroke(
                                            width = w * 0.11f,
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round,
                                        ),
                                )
                                drawLine(
                                    color = Color.White.copy(alpha = 0.92f),
                                    start = androidx.compose.ui.geometry.Offset(w * 0.22f, h * 0.86f),
                                    end = androidx.compose.ui.geometry.Offset(w * 0.78f, h * 0.86f),
                                    strokeWidth = w * 0.11f,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.height(46.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "PVLM AV DOWNLOADER",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp,
                                lineHeight = 22.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Prince Vic Lacson Mayordo",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier =
                            Modifier.size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable {
                                    PreferenceUtil.modifyDarkThemePreference(
                                        darkThemeValue =
                                            if (isDark) DarkThemePreference.OFF
                                            else DarkThemePreference.ON
                                    )
                                },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector =
                                if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = "Toggle theme",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // URL Input + Paste Row (One UI 9.5 18dp Card)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().animateContentSize(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = urlText,
                                onValueChange = { urlText = it },
                                placeholder = {
                                    Text(
                                        "Paste a link here",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 14.sp,
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors =
                                    OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor =
                                            MaterialTheme.colorScheme.surfaceContainer,
                                        unfocusedContainerColor =
                                            MaterialTheme.colorScheme.surfaceContainer,
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor =
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                alpha = 0.4f
                                            ),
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
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier =
                                    Modifier.height(54.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            clipboard.getText()?.text?.trim()?.let {
                                                if (it.isNotEmpty()) urlText = it
                                                else context.makeToast("Clipboard is empty")
                                            } ?: context.makeToast("Clipboard is empty")
                                        },
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Paste",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = trimmedUrl.isNotEmpty() && !isUrlValid,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            Text(
                                text = "Enter a valid http:// or https:// link",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }

                        // Video / Audio Two-Card Selector (One UI Concept)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ModeOptionCard(
                                title = "Video",
                                subtitle = "MP4 · Quality",
                                icon = Icons.Outlined.VideoFile,
                                selected = !isAudio,
                                modifier = Modifier.weight(1f),
                                onClick = { isAudio = false },
                            )
                            ModeOptionCard(
                                title = "Audio",
                                subtitle = "MP3 · Quality",
                                icon = Icons.Outlined.AudioFile,
                                selected = isAudio,
                                modifier = Modifier.weight(1f),
                                onClick = { isAudio = true },
                            )
                        }

                        // Quality Selector Pills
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
                                    OneUiQualityChip(
                                        label = label,
                                        selected = videoRes == res,
                                        modifier = Modifier.weight(1f),
                                        onClick = { videoRes = res },
                                    )
                                }
                            } else {
                                listOf(HIGH to "High", MEDIUM to "Medium", LOW to "Low").forEach {
                                    (q, label) ->
                                    OneUiQualityChip(
                                        label = label,
                                        selected = audioQual == q,
                                        modifier = Modifier.weight(1f),
                                        onClick = { audioQual = q },
                                    )
                                }
                            }
                        }

                        // Single clean Playlist checkbox (no redundant second Scan button)
                        Row(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { isPlaylistMode = !isPlaylistMode }
                                    .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = isPlaylistMode,
                                onCheckedChange = { isPlaylistMode = it },
                                colors =
                                    CheckboxDefaults.colors(
                                        checkedColor = MaterialTheme.colorScheme.primary
                                    ),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Playlist mode",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text =
                                        if (isPlaylistUrl) "Playlist detected · tap Scan Playlist below"
                                        else "Check to scan & pick multiple tracks",
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color =
                                        if (isPlaylistUrl) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        // Primary Download Button + Formats Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!isUrlValid) {
                                        context.makeToast("Paste a valid link first")
                                    } else {
                                        dialogViewModel.postAction(
                                            Action.FetchFormats(
                                                url = trimmedUrl,
                                                audioOnly = isAudio,
                                                preferences = buildPreferences(),
                                            )
                                        )
                                    }
                                },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Tune,
                                    contentDescription = "Formats",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Formats",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                )
                            }

                            Button(
                                onClick = {
                                    if (!isUrlValid) {
                                        context.makeToast("Paste a valid link first")
                                    } else if (isPlaylistMode) {
                                        dialogViewModel.postAction(
                                            Action.FetchPlaylist(
                                                url = trimmedUrl,
                                                preferences =
                                                    buildPreferences().copy(downloadPlaylist = true),
                                            )
                                        )
                                    } else {
                                        showDownloadPopupNotification(context, isAudio)
                                        context.makeToast("Added to Queue")
                                        dialogViewModel.postAction(
                                            Action.DownloadWithPreset(
                                                urlList = listOf(trimmedUrl),
                                                preferences = buildPreferences(),
                                            )
                                        )
                                        urlText = ""
                                    }
                                },
                                shape = CircleShape,
                                colors =
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White,
                                    ),
                                contentPadding = PaddingValues(vertical = 14.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    Icons.Outlined.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isPlaylistMode) "Scan Playlist" else "Download",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                )
                            }
                        }
                    }
                }
            }

            // Inline AdBanner inside the list (not floating over bottom nav)
            if (!hasActiveDownloads) {
                item(key = "dl_ad_banner") {
                    AdBanner(applyNavBarsPadding = false)
                }
            }

            // Recent Downloads Section (all active progress lives cleanly in Queue tab)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Recent downloads",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (history.isNotEmpty()) {
                        Text(
                            text = "See all",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier =
                                Modifier.clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onSeeAllFiles)
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (recentFiles.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "No recent downloads",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Completed videos and audio will appear here",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(recentFiles, key = { it.id }) { info ->
                    RecentFileRow(
                        info = info,
                        onOpen = {
                            if (PvlmAudioController.isAudioPath(info.videoPath)) {
                                val audioList =
                                    history.reversed().filter {
                                        PvlmAudioController.isAudioPath(it.videoPath)
                                    }
                                PvlmAudioController.playTrack(context, info, audioList)
                            } else {
                                FileUtil.openFile(info.videoPath) {
                                    context.makeToast("File not found")
                                }
                            }
                        },
                    )
                }
            }
        }

        if (selectionState is DownloadDialogViewModel.SelectionState.Idle) {
            when (val ss = sheetState) {
                is DownloadDialogViewModel.SheetState.Loading -> {
                    PvlmLoadingDialog(
                        message = if (isPlaylistMode) "Scanning playlist…" else "Loading formats…",
                        onCancel = {
                            dialogViewModel.postAction(Action.Cancel)
                            dialogViewModel.postAction(Action.Reset)
                        },
                    )
                }
                is DownloadDialogViewModel.SheetState.Error -> {
                    LaunchedEffect(ss) {
                        context.makeToast(ss.throwable.message ?: "Failed to fetch formats")
                        dialogViewModel.postAction(Action.Reset)
                    }
                }
                else -> Unit
            }
        }

        when (val sel = selectionState) {
            is DownloadDialogViewModel.SelectionState.FormatSelection -> {
                PvlmFormatPage(
                    videoInfo = sel.info,
                    audioOnly = isAudio,
                    onDismiss = { dialogViewModel.postAction(Action.Reset) },
                )
            }
            is DownloadDialogViewModel.SelectionState.PlaylistSelection -> {
                PvlmPlaylistPage(
                    result = sel.result,
                    defaultAudio = isAudio,
                    onDismiss = { dialogViewModel.postAction(Action.Reset) },
                )
            }
            else -> Unit
        }
    }
}

@Composable
private fun ModeOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val extras = LocalOneUIExtras.current
    val bg by
        animateColorAsState(
            targetValue =
                if (selected) extras.accentSoft
                else MaterialTheme.colorScheme.surfaceContainerHigh,
            animationSpec = tween(220, easing = OneUIEasing),
            label = "modeBg",
        )
    val border by
        animateColorAsState(
            targetValue =
                if (selected) MaterialTheme.colorScheme.primary
                else Color.Transparent,
            animationSpec = tween(220, easing = OneUIEasing),
            label = "modeBorder",
        )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(1.5.dp, border),
        modifier = modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OneUiQualityChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg by
        animateColorAsState(
            targetValue =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainer,
            animationSpec = tween(160),
            label = "chipBg",
        )
    val fg by
        animateColorAsState(
            targetValue =
                if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = tween(160),
            label = "chipFg",
        )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = fg)
        }
    }
}

@Composable
private fun OneUiActiveTaskCard(
    task: Task,
    state: Task.State,
    onCancel: () -> Unit,
    onRestart: () -> Unit,
    onRemove: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val ds = state.downloadState
    val title = state.viewState.title.ifBlank { task.url }
    val rawProgress = if (ds is DownloadState.Running) ds.progress.coerceIn(0f, 1f) else 0f
    val animProgress by
        animateFloatAsState(
            targetValue = rawProgress,
            animationSpec = tween(220, easing = FastOutSlowInEasing),
            label = "dlProgress",
        )

    val statusText =
        when (ds) {
            is DownloadState.Running -> {
                val pct = (rawProgress * 100).toInt()
                if (rawProgress > 0f) "Downloading · $pct%" else "Downloading…"
            }
            is DownloadState.FetchingInfo -> "Extracting formats…"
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
        modifier = Modifier.fillMaxWidth().animateContentSize(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = statusText,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color =
                            when (ds) {
                                is DownloadState.Error -> MaterialTheme.colorScheme.error
                                is DownloadState.Completed -> MaterialTheme.colorScheme.tertiary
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
                if (rawProgress > 0f) {
                    LinearProgressIndicator(
                        progress = { animProgress },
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

@Composable
private fun RecentFileRow(info: DownloadedVideoInfo, onOpen: () -> Unit) {
    val context = LocalContext.current
    val file = File(info.videoPath)
    val ext = file.extension.uppercase().ifBlank { "MEDIA" }
    val isAudioFile = ext in setOf("MP3", "M4A", "OPUS", "WAV", "FLAC", "OGG", "AAC")
    val sizeText =
        if (file.exists()) Formatter.formatShortFileSize(context, file.length()) else ext
    val typeLabel = if (isAudioFile) "Audio" else "Video"

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier =
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onOpen),
    ) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier.size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector =
                        if (isAudioFile) Icons.Outlined.AudioFile else Icons.Outlined.VideoFile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = info.videoTitle.ifBlank { file.name },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$typeLabel · $sizeText",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
