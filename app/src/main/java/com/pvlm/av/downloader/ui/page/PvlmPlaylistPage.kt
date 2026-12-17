package com.pvlm.av.downloader.ui.page

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pvlm.av.downloader.download.DownloaderV2
import com.pvlm.av.downloader.download.TaskFactory
import com.pvlm.av.downloader.ui.component.OneUIEasing
import com.pvlm.av.downloader.ui.component.OneUIFloatingPaginationFab
import com.pvlm.av.downloader.ui.component.OneUIGroupTitle
import com.pvlm.av.downloader.ui.component.OneUIRow
import com.pvlm.av.downloader.ui.component.iosRubberBand
import com.pvlm.av.downloader.ui.component.oneUILazyItemShape
import com.pvlm.av.downloader.ui.component.showDownloadPopupNotification
import com.pvlm.av.downloader.ui.theme.LocalOneUIExtras
import com.pvlm.av.downloader.ui.theme.LocalPvlmLayoutPadding
import com.pvlm.av.downloader.util.CONVERT_MP3
import com.pvlm.av.downloader.util.DownloadUtil
import com.pvlm.av.downloader.util.FORMAT_COMPATIBILITY
import com.pvlm.av.downloader.util.PlaylistResult
import com.pvlm.av.downloader.util.makeToast
import org.koin.compose.koinInject

@Composable
fun PvlmPlaylistPage(
    result: PlaylistResult,
    defaultAudio: Boolean = false,
    onDismiss: () -> Unit,
    downloader: DownloaderV2 = koinInject(),
) {
    val context = LocalContext.current
    val extras = LocalOneUIExtras.current
    val entries = result.entries.orEmpty()
    var selectedSet by remember(result) { mutableStateOf((1..entries.size).toSet()) }
    var isAudio by rememberSaveable { mutableStateOf(defaultAudio) }
    var page by rememberSaveable { mutableIntStateOf(0) }
    val hPad = LocalPvlmLayoutPadding.current
    val pageSize = 25
    val totalPages = ((entries.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    val safePage = page.coerceIn(0, totalPages - 1)
    val startIdx = safePage * pageSize
    val pageEntries = entries.drop(startIdx).take(pageSize)
    val listState = rememberLazyListState()
    LaunchedEffect(safePage) { listState.scrollToItem(0) }

    fun formatDuration(seconds: Double?): String? {
        val s = seconds?.toInt()?.takeIf { it > 0 } ?: return null
        return "%d:%02d".format(s / 60, s % 60)
    }

    Column(
        modifier =
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onDismiss) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = result.title?.ifBlank { "Playlist" } ?: "Playlist",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "${selectedSet.size} of ${entries.size} selected",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Controls row: Select All / Clear All + MP4 / MP3
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val allSelected = entries.isNotEmpty() && selectedSet.size == entries.size
            PlaylistPill(
                label = if (allSelected) "Clear all" else "Select all",
                selected = allSelected,
                accentSoft = extras.accentSoft,
                onClick = {
                    selectedSet = if (allSelected) emptySet() else (1..entries.size).toSet()
                },
            )
            Spacer(Modifier.weight(1f))
            PlaylistPill(
                label = "MP4",
                selected = !isAudio,
                accentSoft = extras.accentSoft,
                onClick = { isAudio = false },
            )
            PlaylistPill(
                label = "MP3",
                selected = isAudio,
                accentSoft = extras.accentSoft,
                onClick = { isAudio = true },
            )
        }

        // 100% Lazy + Paginated One UI 9.5 List with Floating Pagination FAB
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().iosRubberBand(),
            contentPadding = PaddingValues(start = hPad, end = hPad, top = 12.dp, bottom = 76.dp),
        ) {
            item(key = "pl_header") { OneUIGroupTitle("Tracks (${entries.size})") }
            itemsIndexed(
                items = pageEntries,
                key = { idx, e -> "${startIdx + idx}_${e.id ?: e.url ?: idx}" },
            ) { idx, entry ->
                val oneBased = startIdx + idx + 1
                val checked = oneBased in selectedSet
                val shape = oneUILazyItemShape(idx, pageEntries.lastIndex)
                val meta =
                    listOfNotNull(
                            entry.uploader?.takeIf { it.isNotBlank() },
                            formatDuration(entry.duration),
                        )
                        .joinToString(" · ")
                        .ifBlank { "Item #$oneBased" }

                Box(
                    modifier =
                        Modifier.fillMaxWidth()
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surface)
                ) {
                    OneUIRow(
                        title = entry.title?.ifBlank { "Track #$oneBased" } ?: "Track #$oneBased",
                        subtitle = meta,
                        icon = {
                            Text(
                                text = "$oneBased",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color =
                                    if (checked) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailing = {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isNowChecked ->
                                    selectedSet =
                                        if (isNowChecked) selectedSet + oneBased
                                        else selectedSet - oneBased
                                },
                                colors =
                                    CheckboxDefaults.colors(
                                        checkedColor = MaterialTheme.colorScheme.primary
                                    ),
                            )
                        },
                        isLast = idx == pageEntries.lastIndex,
                        onClick = {
                            selectedSet =
                                if (checked) selectedSet - oneBased else selectedSet + oneBased
                        },
                    )
                }
            }
        }
        OneUIFloatingPaginationFab(
            currentPage = safePage,
            totalPages = totalPages,
            onPrev = { page = (safePage - 1).coerceAtLeast(0) },
            onNext = { page = (safePage + 1).coerceAtMost(totalPages - 1) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 12.dp),
        )
        }

        // Bottom Download Bar
        HorizontalDivider(thickness = 1.dp, color = extras.divider)
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier =
                    Modifier.fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = {
                        if (selectedSet.isEmpty()) {
                            context.makeToast("Select at least one item")
                            return@Button
                        }
                        val playlistUrl = result.webpageUrl ?: result.originalUrl ?: ""
                        val prefs =
                            DownloadUtil.DownloadPreferences.createFromPreferences().copy(
                                extractAudio = isAudio,
                                videoFormat = FORMAT_COMPATIBILITY,
                                convertAudio = isAudio,
                                audioConvertFormat = CONVERT_MP3,
                                downloadPlaylist = true,
                            )
                        val tasks =
                            TaskFactory.createWithPlaylistResult(
                                playlistUrl = playlistUrl,
                                indexList = selectedSet.sorted(),
                                playlistResult = result,
                                preferences = prefs,
                            )
                        showDownloadPopupNotification(context, isAudio)
                        tasks.forEach { downloader.enqueue(it) }
                        onDismiss()
                    },
                    enabled = selectedSet.isNotEmpty(),
                    shape = CircleShape,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                        ),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Outlined.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Download (${selectedSet.size})",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistPill(
    label: String,
    selected: Boolean,
    accentSoft: Color,
    onClick: () -> Unit,
) {
    val bg by
        animateColorAsState(
            targetValue = if (selected) accentSoft else MaterialTheme.colorScheme.surface,
            animationSpec = tween(180, easing = OneUIEasing),
            label = "plPillBg",
        )
    val fg by
        animateColorAsState(
            targetValue =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = tween(180, easing = OneUIEasing),
            label = "plPillFg",
        )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}
