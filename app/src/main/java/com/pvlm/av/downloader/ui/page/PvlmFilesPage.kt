package com.pvlm.av.downloader.ui.page

import android.content.Intent
import android.provider.MediaStore
import android.text.format.Formatter
import kotlinx.coroutines.withContext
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.LaunchedEffect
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
import com.pvlm.av.downloader.ui.component.OneUIFloatingPaginationFab
import com.pvlm.av.downloader.ui.component.OneUIGroupCard
import com.pvlm.av.downloader.ui.component.OneUIGroupTitle
import com.pvlm.av.downloader.ui.component.OneUIRow
import com.pvlm.av.downloader.ui.component.iosRubberBand
import com.pvlm.av.downloader.ui.component.oneUILazyItemShape
import com.pvlm.av.downloader.ui.theme.LocalOneUIExtras
import com.pvlm.av.downloader.ui.theme.LocalPvlmLayoutPadding
import com.pvlm.av.downloader.util.DatabaseUtil
import com.pvlm.av.downloader.util.FileUtil
import com.pvlm.av.downloader.util.PvlmAudioController
import com.pvlm.av.downloader.util.makeToast
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private val AUDIO_EXTS = setOf("MP3", "M4A", "OPUS", "WAV", "FLAC", "OGG", "AAC")

private suspend fun scanDeviceMusic(context: android.content.Context): List<DownloadedVideoInfo> =
    withContext(Dispatchers.IO) {
        val list = mutableListOf<DownloadedVideoInfo>()
        runCatching {
            val projection =
                arrayOf(
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.DATA,
                )
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
            val sort = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            context.contentResolver
                .query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, projection, selection, null, sort)
                ?.use { c ->
                    val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val dataCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                    while (c.moveToNext()) {
                        val path = c.getString(dataCol) ?: continue
                        if (!File(path).exists()) continue
                        val id = -(c.getLong(idCol).toInt().let { if (it == 0) 1 else kotlin.math.abs(it) })
                        val title = c.getString(titleCol)?.takeIf { it.isNotBlank() } ?: File(path).nameWithoutExtension
                        val artist = c.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Local Music"
                        list.add(
                            DownloadedVideoInfo(
                                id = id,
                                videoTitle = title,
                                videoAuthor = artist,
                                videoUrl = "",
                                thumbnailUrl = "",
                                videoPath = path,
                                extractor = "Local",
                            )
                        )
                    }
                }
        }
        list
    }

@Composable
fun PvlmFilesPage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extras = LocalOneUIExtras.current
    val history by DatabaseUtil.getDownloadHistoryFlow().collectAsStateWithLifecycle(emptyList())
    var deviceMusic by remember { mutableStateOf<List<DownloadedVideoInfo>>(emptyList()) }
    LaunchedEffect(Unit) { deviceMusic = scanDeviceMusic(context) }

    var filterTab by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=Video, 2=Music (All Device + Downloaded)
    var page by rememberSaveable { mutableIntStateOf(0) }
    var confirmDeleteInfo by remember { mutableStateOf<DownloadedVideoInfo?>(null) }

    val audioLibrary =
        remember(history, deviceMusic) {
            val seen = HashSet<String>()
            val merged = mutableListOf<DownloadedVideoInfo>()
            history.reversed().forEach { info ->
                if (PvlmAudioController.isAudioPath(info.videoPath) && seen.add(info.videoPath)) {
                    merged.add(info)
                }
            }
            deviceMusic.forEach { info ->
                if (seen.add(info.videoPath)) merged.add(info)
            }
            merged
        }
    val hPad = LocalPvlmLayoutPadding.current

    val filtered =
        remember(history, deviceMusic, filterTab) {
            when (filterTab) {
                2 -> audioLibrary
                1 ->
                    history.reversed().filter { info ->
                        File(info.videoPath).extension.uppercase() !in AUDIO_EXTS
                    }
                else -> {
                    val seen = HashSet<String>()
                    val merged = mutableListOf<DownloadedVideoInfo>()
                    history.reversed().forEach { if (seen.add(it.videoPath)) merged.add(it) }
                    deviceMusic.forEach { if (seen.add(it.videoPath)) merged.add(it) }
                    merged
                }
            }
        }
    val pageSize = 10
    val totalPages = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    val safePage = page.coerceIn(0, totalPages - 1)
    val pageItems = remember(filtered, safePage) { filtered.drop(safePage * pageSize).take(pageSize) }
    val listState = rememberLazyListState()
    LaunchedEffect(safePage, filterTab) { listState.scrollToItem(0) }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    LazyColumn(
        state = listState,
        modifier =
            Modifier.fillMaxSize()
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
                listOf("All", "Video", "Music").forEachIndexed { idx, label ->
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
                                .clickable {
                                    filterTab = idx
                                    page = 0
                                },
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
            item(key = "files_header") {
                OneUIGroupTitle(
                    if (totalPages > 1) "Downloaded (${filtered.size}) · Page ${safePage + 1}/$totalPages"
                    else "Downloaded (${filtered.size})"
                )
            }
            itemsIndexed(items = pageItems, key = { _, info -> info.id }) { index, info ->
                val meta =
                    remember(info.id, info.videoPath) {
                        val file = File(info.videoPath)
                        val ext = file.extension.uppercase().ifBlank { "MEDIA" }
                        val exists = file.exists()
                        val sizeText =
                            if (exists) Formatter.formatShortFileSize(context, file.length())
                            else "Missing"
                        val dateText =
                            if (exists) {
                                DateFormat.getDateInstance(DateFormat.MEDIUM)
                                    .format(Date(file.lastModified()))
                            } else ""
                        Triple(
                            ext in AUDIO_EXTS,
                            info.videoTitle.ifBlank { file.name },
                            listOfNotNull(ext, sizeText, dateText.ifBlank { null }).joinToString(" · "),
                        )
                    }
                val (isAudio, displayTitle, subtitle) = meta
                val shape = oneUILazyItemShape(index, pageItems.lastIndex)

                Box(
                    modifier =
                        Modifier.fillMaxWidth()
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surface)
                ) {
                    OneUIRow(
                        title = displayTitle,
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
                                PvlmAudioController.playTrack(context, info, audioLibrary)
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
                if (index == 4 && pageItems.size > 5) {
                    Spacer(Modifier.height(8.dp))
                    AdBanner(applyNavBarsPadding = false)
                    Spacer(Modifier.height(8.dp))
                }
            }
            item(key = "files_ad") {
                Spacer(Modifier.height(10.dp))
                AdBanner(applyNavBarsPadding = false)
            }
        }
    }

    OneUIFloatingPaginationFab(
        currentPage = safePage,
        totalPages = totalPages,
        onPrev = { page = (safePage - 1).coerceAtLeast(0) },
        onNext = { page = (safePage + 1).coerceAtMost(totalPages - 1) },
        modifier =
            Modifier.align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 96.dp),
    )
    }

    confirmDeleteInfo?.let { info ->
        OneUIConfirmDialog(
            title = "Delete file?",
            message = "Permanently delete \"${info.videoTitle.ifBlank { File(info.videoPath).name }}\" from your device?",
            confirmLabel = "Delete",
            onConfirm = {
                scope.launch(Dispatchers.IO) {
                    if (info.id > 0) {
                        DatabaseUtil.deleteInfoList(listOf(info), deleteFile = true)
                    } else {
                        runCatching { File(info.videoPath).delete() }
                        deviceMusic = deviceMusic.filterNot { it.videoPath == info.videoPath }
                    }
                }
                context.makeToast("Deleted")
            },
            onDismiss = { confirmDeleteInfo = null },
        )
    }
}
