package com.pvlm.av.downloader.ui.page

import android.text.format.Formatter
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pvlm.av.downloader.download.DownloaderV2
import com.pvlm.av.downloader.download.TaskFactory
import com.pvlm.av.downloader.ui.component.OneUIGroupCard
import com.pvlm.av.downloader.ui.component.OneUIGroupTitle
import com.pvlm.av.downloader.ui.component.OneUIRow
import com.pvlm.av.downloader.ui.component.oneUILazyItemShape
import com.pvlm.av.downloader.ui.component.showDownloadPopupNotification
import com.pvlm.av.downloader.util.DownloadUtil
import com.pvlm.av.downloader.util.Format
import com.pvlm.av.downloader.util.VideoInfo
import org.koin.compose.koinInject

@Composable
fun PvlmLoadingDialog(message: String = "Loading formats…", onCancel: () -> Unit) {
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(36.dp),
                )
                Text(
                    text = message,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TextButton(onClick = onCancel) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun PvlmFormatPage(
    videoInfo: VideoInfo,
    audioOnly: Boolean,
    onDismiss: () -> Unit,
    downloader: DownloaderV2 = koinInject(),
) {
    val context = LocalContext.current
    val allFormats = videoInfo.formats.orEmpty()

    val audioFormats =
        allFormats
            .filter { it.vcodec == "none" && it.acodec != "none" && !it.formatId.isNullOrBlank() }
            .sortedByDescending { it.tbr ?: it.abr ?: 0.0 }
            .distinctBy { "${it.ext}-${it.abr?.toInt()}" }

    val videoFormats =
        allFormats
            .filter { it.vcodec != "none" && !it.formatId.isNullOrBlank() }
            .sortedByDescending { (it.height ?: 0.0) * 1000 + (it.tbr ?: 0.0) }
            .distinctBy { "${it.height?.toInt()}-${it.ext}" }

    fun startFormatDownload(format: Format, isAudio: Boolean) {
        val fid = format.formatId ?: return
        val prefs =
            DownloadUtil.DownloadPreferences.createFromPreferences().copy(
                extractAudio = isAudio,
                formatIdString = if (!isAudio && format.acodec == "none") "$fid+bestaudio/best" else fid,
            )
        showDownloadPopupNotification(context, isAudio)
        val taskWithState =
            TaskFactory.createWithConfigurations(
                videoInfo = videoInfo,
                formatList = listOf(format),
                videoClips = emptyList(),
                splitByChapter = false,
                newTitle = videoInfo.title.replace("/", "-"),
                selectedSubtitles = emptyList(),
                selectedAutoCaptions = emptyList(),
            )
        downloader.enqueue(taskWithState)
        onDismiss()
    }

    LazyColumn(
        modifier =
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Select format",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = videoInfo.title.replace("/", "-"),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (!audioOnly && videoFormats.isNotEmpty()) {
            item(key = "vid_header") {
                Spacer(Modifier.height(10.dp))
                OneUIGroupTitle("Video")
            }
            itemsIndexed(
                items = videoFormats,
                key = { idx, fmt -> "v_${idx}_${fmt.formatId}" },
            ) { idx, fmt ->
                val res = fmt.height?.toInt()?.let { "${it}p" } ?: fmt.resolution ?: "Video"
                val ext = (fmt.ext ?: "mp4").uppercase()
                val sizeBytes = fmt.fileSize ?: fmt.fileSizeApprox
                val sizeStr =
                    sizeBytes?.toLong()?.takeIf { it > 0 }?.let {
                        Formatter.formatShortFileSize(context, it)
                    }
                val sub =
                    listOfNotNull(ext, sizeStr, fmt.fps?.toInt()?.let { "${it}fps" })
                        .joinToString(" · ")
                val shape = oneUILazyItemShape(idx, videoFormats.lastIndex)

                Box(
                    modifier =
                        Modifier.fillMaxWidth()
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surface)
                ) {
                    OneUIRow(
                        title = res,
                        subtitle = sub,
                        icon = {
                            Icon(
                                Icons.Outlined.VideoFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        trailing = {
                            Icon(
                                Icons.Outlined.Download,
                                contentDescription = "Download",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        isLast = idx == videoFormats.lastIndex,
                        onClick = { startFormatDownload(fmt, isAudio = false) },
                    )
                }
            }
        }

        if (audioFormats.isNotEmpty()) {
            item(key = "aud_header") {
                Spacer(Modifier.height(22.dp))
                OneUIGroupTitle("Audio")
            }
            itemsIndexed(
                items = audioFormats,
                key = { idx, fmt -> "a_${idx}_${fmt.formatId}" },
            ) { idx, fmt ->
                val kbps = (fmt.abr ?: fmt.tbr)?.toInt()?.let { "${it} kbps" } ?: "Audio"
                val ext = (fmt.ext ?: "m4a").uppercase()
                val sizeBytes = fmt.fileSize ?: fmt.fileSizeApprox
                val sizeStr =
                    sizeBytes?.toLong()?.takeIf { it > 0 }?.let {
                        Formatter.formatShortFileSize(context, it)
                    }
                val sub = listOfNotNull(ext, sizeStr).joinToString(" · ")
                val shape = oneUILazyItemShape(idx, audioFormats.lastIndex)

                Box(
                    modifier =
                        Modifier.fillMaxWidth()
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surface)
                ) {
                    OneUIRow(
                        title = kbps,
                        subtitle = sub,
                        icon = {
                            Icon(
                                Icons.Outlined.AudioFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        trailing = {
                            Icon(
                                Icons.Outlined.Download,
                                contentDescription = "Download",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        isLast = idx == audioFormats.lastIndex,
                        onClick = { startFormatDownload(fmt, isAudio = true) },
                    )
                }
            }
        }
    }
}
