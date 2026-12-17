package com.pvlm.av.downloader.ui.page

import android.content.Intent
import android.media.MediaPlayer
import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pvlm.av.downloader.ui.component.OneUIEasing
import com.pvlm.av.downloader.database.objects.DownloadedVideoInfo
import com.pvlm.av.downloader.ui.component.AdBanner
import com.pvlm.av.downloader.ui.component.OneUIConfirmDialog
import com.pvlm.av.downloader.ui.component.OneUIGroupCard
import com.pvlm.av.downloader.ui.component.OneUIGroupTitle
import com.pvlm.av.downloader.ui.component.OneUIPaginationBar
import com.pvlm.av.downloader.ui.component.OneUIRow
import com.pvlm.av.downloader.ui.component.iosRubberBand
import com.pvlm.av.downloader.ui.component.oneUILazyItemShape
import com.pvlm.av.downloader.ui.theme.LocalOneUIExtras
import com.pvlm.av.downloader.ui.theme.LocalPvlmLayoutPadding
import com.pvlm.av.downloader.util.DatabaseUtil
import com.pvlm.av.downloader.util.FileUtil
import com.pvlm.av.downloader.util.makeToast
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private val AUDIO_EXTS = setOf("MP3", "M4A", "OPUS", "WAV", "FLAC", "OGG", "AAC")

@Composable
fun PvlmFilesPage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extras = LocalOneUIExtras.current
    val history by DatabaseUtil.getDownloadHistoryFlow().collectAsStateWithLifecycle(emptyList())
    var filterTab by rememberSaveable { mutableIntStateOf(0) }
    var page by rememberSaveable { mutableIntStateOf(0) }
    var confirmDeleteInfo by remember { mutableStateOf<DownloadedVideoInfo?>(null) }

    // Built-in Audio Player state
    var playingInfo by remember { mutableStateOf<DownloadedVideoInfo?>(null) }
    var expandPlayer by remember { mutableStateOf(false) }
    var repeatOne by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(1) }
    val mediaPlayer = remember { MediaPlayer() }

    val audioLibrary =
        remember(history) {
            history.reversed().filter { File(it.videoPath).extension.uppercase() in AUDIO_EXTS }
        }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                if (mediaPlayer.isPlaying) mediaPlayer.stop()
                mediaPlayer.release()
            }
        }
    }

    LaunchedEffect(playingInfo, isPlaying) {
        while (playingInfo != null && isPlaying) {
            runCatching {
                currentPosMs = mediaPlayer.currentPosition
                durationMs = mediaPlayer.duration.coerceAtLeast(1)
            }
            delay(400)
        }
    }

    fun playAudioInApp(info: DownloadedVideoInfo) {
        val f = File(info.videoPath)
        if (!f.exists()) {
            context.makeToast("Audio file not found")
            return
        }
        runCatching {
            mediaPlayer.reset()
            mediaPlayer.setDataSource(info.videoPath)
            mediaPlayer.prepare()
            mediaPlayer.isLooping = repeatOne
            mediaPlayer.setOnCompletionListener {
                if (!repeatOne) isPlaying = false
            }
            mediaPlayer.start()
            playingInfo = info
            expandPlayer = true
            durationMs = mediaPlayer.duration.coerceAtLeast(1)
            currentPosMs = 0
            isPlaying = true
        }.onFailure { context.makeToast("Cannot play audio") }
    }
    val hPad = LocalPvlmLayoutPadding.current

    val filtered =
        history.reversed().filter { info ->
            val ext = File(info.videoPath).extension.uppercase()
            val isAudio = ext in AUDIO_EXTS
            when (filterTab) {
                1 -> !isAudio
                2 -> isAudio
                else -> true
            }
        }
    val pageSize = 20
    val totalPages = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    val safePage = page.coerceIn(0, totalPages - 1)
    val pageItems = filtered.drop(safePage * pageSize).take(pageSize)

    LazyColumn(
        modifier =
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .iosRubberBand(),
        contentPadding = PaddingValues(start = hPad, end = hPad, top = 12.dp, bottom = 150.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 14.dp)) {
                Text(
                    text = "Files",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    lineHeight = 38.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${filtered.size} item${if (filtered.size == 1) "" else "s"}",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // One UI Pill Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("All", "Video", "Audio").forEachIndexed { idx, label ->
                    val selected = filterTab == idx
                    val bg by
                        animateColorAsState(
                            targetValue =
                                if (selected) extras.accentSoft
                                else MaterialTheme.colorScheme.surface,
                            animationSpec = tween(200, easing = OneUIEasing),
                            label = "fileFilterBg",
                        )
                    val fg by
                        animateColorAsState(
                            targetValue =
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = tween(200, easing = OneUIEasing),
                            label = "fileFilterFg",
                        )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = bg,
                        modifier =
                            Modifier.clip(RoundedCornerShape(999.dp))
                                .clickable { filterTab = idx },
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = fg,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                OneUIGroupCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(30.dp),
                        )
                        Text(
                            text = "No files yet",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Downloaded videos and audio will appear here",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            item(key = "files_header") { OneUIGroupTitle("Downloaded (${filtered.size})") }
            itemsIndexed(items = pageItems, key = { _, info -> info.id }) { index, info ->
                val file = File(info.videoPath)
                val ext = file.extension.uppercase().ifBlank { "MEDIA" }
                val isAudio = ext in AUDIO_EXTS
                val sizeText =
                    if (file.exists()) Formatter.formatShortFileSize(context, file.length())
                    else "Missing"
                val dateText =
                    if (file.exists()) {
                        DateFormat.getDateInstance(DateFormat.MEDIUM)
                            .format(Date(file.lastModified()))
                    } else ""
                val subtitle =
                    listOfNotNull(ext, sizeText, dateText.ifBlank { null }).joinToString(" · ")
                val shape = oneUILazyItemShape(index, pageItems.lastIndex)

                Box(
                    modifier =
                        Modifier.fillMaxWidth()
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surface)
                ) {
                    OneUIRow(
                        title = info.videoTitle.ifBlank { file.name },
                        subtitle = subtitle,
                        icon = {
                            Icon(
                                imageVector =
                                    if (isAudio) Icons.Outlined.AudioFile
                                    else Icons.Outlined.VideoFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        isLast = index == pageItems.lastIndex,
                        onClick = {
                            if (isAudio) {
                                playAudioInApp(info)
                            } else {
                                FileUtil.openFile(info.videoPath) {
                                    context.makeToast("File not found")
                                }
                            }
                        },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        FileUtil.createIntentForSharingFile(info.videoPath)
                                            ?.let { intent ->
                                                context.startActivity(
                                                    Intent.createChooser(intent, "Share file")
                                                )
                                            } ?: context.makeToast("File not found")
                                    }
                                ) {
                                    Icon(
                                        Icons.Outlined.Share,
                                        contentDescription = "Share",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                IconButton(onClick = { confirmDeleteInfo = info }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        },
                    )
                }
            }
            item(key = "files_pager") {
                OneUIPaginationBar(
                    currentPage = safePage,
                    totalPages = totalPages,
                    onPrev = { page = (safePage - 1).coerceAtLeast(0) },
                    onNext = { page = (safePage + 1).coerceAtMost(totalPages - 1) },
                )
            }
            item(key = "files_ad") {
                AdBanner(applyNavBarsPadding = false)
            }
        }
    }

    // Built-in Mini Audio Player Bar (tap to expand full Spotify-style player + lyrics)
    playingInfo?.let { info ->
        if (expandPlayer) {
            val idx = audioLibrary.indexOfFirst { it.id == info.id }
            FullScreenMusicPlayerDialog(
                info = info,
                isPlaying = isPlaying,
                currentPosMs = currentPosMs,
                durationMs = durationMs,
                repeatOne = repeatOne,
                hasPrev = idx > 0,
                hasNext = idx >= 0 && idx < audioLibrary.lastIndex,
                onTogglePlay = {
                    runCatching {
                        if (mediaPlayer.isPlaying) {
                            mediaPlayer.pause()
                            isPlaying = false
                        } else {
                            mediaPlayer.start()
                            isPlaying = true
                        }
                    }
                },
                onSeek = { pos ->
                    currentPosMs = pos
                    runCatching { mediaPlayer.seekTo(pos) }
                },
                onPrev = { if (idx > 0) playAudioInApp(audioLibrary[idx - 1]) },
                onNext = {
                    if (idx >= 0 && idx < audioLibrary.lastIndex) {
                        playAudioInApp(audioLibrary[idx + 1])
                    }
                },
                onToggleRepeat = {
                    repeatOne = !repeatOne
                    runCatching { mediaPlayer.isLooping = repeatOne }
                },
                onMinimize = { expandPlayer = false },
            )
        } else {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 6.dp,
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 104.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { expandPlayer = true },
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        IconButton(
                            onClick = {
                                runCatching {
                                    if (mediaPlayer.isPlaying) {
                                        mediaPlayer.pause()
                                        isPlaying = false
                                    } else {
                                        mediaPlayer.start()
                                        isPlaying = true
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector =
                                    if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = info.videoTitle.ifBlank { File(info.videoPath).name },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val curSec = currentPosMs / 1000
                            val totSec = durationMs / 1000
                            Text(
                                text = "%d:%02d / %d:%02d".format(curSec / 60, curSec % 60, totSec / 60, totSec % 60),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                runCatching { mediaPlayer.stop() }
                                isPlaying = false
                                playingInfo = null
                            }
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close player")
                        }
                    }
                    Slider(
                        value = currentPosMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                        onValueChange = { pos ->
                            currentPosMs = pos.toInt()
                            runCatching { mediaPlayer.seekTo(pos.toInt()) }
                        },
                        valueRange = 0f..durationMs.toFloat(),
                        colors =
                            SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                        modifier = Modifier.height(24.dp),
                    )
                }
            }
        }
        }
    }

    confirmDeleteInfo?.let { info ->
        OneUIConfirmDialog(
            title = "Delete file?",
            message = "Permanently delete \"${info.videoTitle.ifBlank { File(info.videoPath).name }}\" from your device?",
            confirmLabel = "Delete",
            onConfirm = {
                scope.launch(Dispatchers.IO) {
                    DatabaseUtil.deleteInfoList(listOf(info), deleteFile = true)
                }
                context.makeToast("Deleted")
            },
            onDismiss = { confirmDeleteInfo = null },
        )
    }
}
