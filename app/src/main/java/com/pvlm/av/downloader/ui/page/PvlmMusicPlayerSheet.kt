package com.pvlm.av.downloader.ui.page

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pvlm.av.downloader.database.objects.DownloadedVideoInfo
import com.pvlm.av.downloader.util.PvlmAudioController
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

private data class SyncedLyricLine(val timeMs: Int, val text: String)

private data class LyricsResult(
    val synced: List<SyncedLyricLine> = emptyList(),
    val plain: String? = null,
)

private fun parseLrc(lrc: String): List<SyncedLyricLine> {
    val regex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)""")
    return lrc.lines()
        .mapNotNull { line ->
            val m = regex.find(line.trim()) ?: return@mapNotNull null
            val min = m.groupValues[1].toIntOrNull() ?: 0
            val sec = m.groupValues[2].toIntOrNull() ?: 0
            val fracStr = m.groupValues[3]
            val ms =
                when (fracStr.length) {
                    1 -> fracStr.toInt() * 100
                    2 -> fracStr.toInt() * 10
                    3 -> fracStr.toInt()
                    else -> 0
                }
            val text = m.groupValues[4].trim()
            if (text.isEmpty()) null else SyncedLyricLine((min * 60 + sec) * 1000 + ms, text)
        }
        .sortedBy { it.timeMs }
}

private suspend fun fetchOnlineLyrics(rawTitle: String): LyricsResult =
    withContext(Dispatchers.IO) {
        try {
            val cleaned =
                rawTitle
                    .replace(Regex("""\([^)]*\)|\[[^]]*]"""), "")
                    .replace(Regex("""(?i)official\s*(music\s*)?video|audio|lyrics|hd|4k|mv"""), "")
                    .trim()
            if (cleaned.isBlank()) return@withContext LyricsResult()
            val q = URLEncoder.encode(cleaned, "UTF-8")
            val conn =
                (URL("https://lrclib.net/api/search?q=$q").openConnection() as HttpURLConnection)
                    .apply {
                        requestMethod = "GET"
                        connectTimeout = 8_000
                        readTimeout = 8_000
                        setRequestProperty("User-Agent", "PVLM-AV-Downloader/2.0")
                    }
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONArray(body)
                var bestPlain: String? = null
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    val syncedStr = item.optString("syncedLyrics", "").trim()
                    if (syncedStr.isNotBlank()) {
                        val parsed = parseLrc(syncedStr)
                        if (parsed.isNotEmpty()) {
                            return@withContext LyricsResult(
                                synced = parsed,
                                plain = item.optString("plainLyrics", "").trim().ifBlank { null },
                            )
                        }
                    }
                    if (bestPlain == null) {
                        val p = item.optString("plainLyrics", "").trim()
                        if (p.isNotBlank()) bestPlain = p
                    }
                }
                return@withContext LyricsResult(plain = bestPlain)
            }
            LyricsResult()
        } catch (_: Exception) {
            LyricsResult()
        }
    }

/** Global Mini-Player + Full-Screen Spotify-Style Music Player with Live Synced Lyrics */
@Composable
fun GlobalMusicPlayerOverlay(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val track = PvlmAudioController.currentTrack ?: return

    if (PvlmAudioController.isExpanded) {
        FullScreenMusicPlayerDialog(
            info = track,
            isPlaying = PvlmAudioController.isPlaying,
            currentPosMs = PvlmAudioController.currentPosMs,
            durationMs = PvlmAudioController.durationMs,
            repeatOne = PvlmAudioController.repeatOne,
            hasPrev = PvlmAudioController.hasPrev(),
            hasNext = PvlmAudioController.hasNext(),
            onTogglePlay = { PvlmAudioController.togglePlay() },
            onSeek = { PvlmAudioController.seekTo(it) },
            onPrev = { PvlmAudioController.playPrev(context) },
            onNext = { PvlmAudioController.playNext(context) },
            onToggleRepeat = { PvlmAudioController.toggleRepeat() },
            onMinimize = { PvlmAudioController.minimize() },
        )
    } else {
        // Solid opaque floating Mini-Player above bottom nav
        Box(
            modifier = modifier.fillMaxSize().navigationBarsPadding(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 20.dp,
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 88.dp)
                        .shadow(
                            elevation = 24.dp,
                            shape = RoundedCornerShape(22.dp),
                            ambientColor = Color.Black.copy(alpha = 0.75f),
                            spotColor = Color.Black.copy(alpha = 0.85f),
                        )
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { PvlmAudioController.expand() },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { PvlmAudioController.togglePlay() }) {
                        Icon(
                            imageVector =
                                if (PvlmAudioController.isPlaying) Icons.Outlined.Pause
                                else Icons.Outlined.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.videoTitle.ifBlank { File(track.videoPath).nameWithoutExtension },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val cur = PvlmAudioController.currentPosMs / 1000
                        val tot = PvlmAudioController.durationMs / 1000
                        Text(
                            text = "%d:%02d / %d:%02d · Tap for Live Lyrics".format(cur / 60, cur % 60, tot / 60, tot % 60),
                            fontSize = 11.sp,
                            maxLines = 1,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { PvlmAudioController.stopAndClose() }) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FullScreenMusicPlayerDialog(
    info: DownloadedVideoInfo,
    isPlaying: Boolean,
    currentPosMs: Int,
    durationMs: Int,
    repeatOne: Boolean,
    hasPrev: Boolean,
    hasNext: Boolean,
    onTogglePlay: () -> Unit,
    onSeek: (Int) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleRepeat: () -> Unit,
    onMinimize: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val title = info.videoTitle.ifBlank { File(info.videoPath).nameWithoutExtension }
    val artist = info.videoAuthor.ifBlank { "PVLM Audio" }

    var showLyrics by remember { mutableStateOf(false) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var lyricsResult by remember(info.id) { mutableStateOf<LyricsResult?>(null) }
    val lyricsListState = rememberLazyListState()

    LaunchedEffect(info.id, showLyrics) {
        if (showLyrics && lyricsResult == null && !lyricsLoading) {
            lyricsLoading = true
            lyricsResult = fetchOnlineLyrics(title)
            lyricsLoading = false
        }
    }

    val syncedLines = lyricsResult?.synced.orEmpty()
    val activeLineIdx =
        remember(currentPosMs, syncedLines) {
            if (syncedLines.isEmpty()) -1
            else syncedLines.indexOfLast { it.timeMs <= currentPosMs }.coerceAtLeast(0)
        }

    LaunchedEffect(activeLineIdx, showLyrics) {
        if (showLyrics && activeLineIdx >= 0 && syncedLines.isNotEmpty()) {
            lyricsListState.animateScrollToItem((activeLineIdx - 1).coerceAtLeast(0))
        }
    }

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val animDragY by
        animateFloatAsState(
            targetValue = dragOffsetY,
            animationSpec = spring(stiffness = 500f),
            label = "playerSwipeY",
        )

    Dialog(
        onDismissRequest = onMinimize,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // Spotify-inspired deep accent gradient backdrop + swipe-down to follow finger & minimize
        val spotifyBackdrop =
            Brush.verticalGradient(
                colors =
                    listOf(
                        accent.copy(alpha = 0.55f),
                        Color(0xFF141418),
                        Color(0xFF09090B),
                    )
            )
        Box(
            modifier =
                Modifier.fillMaxSize()
                    .graphicsLayer { translationY = animDragY }
                    .background(spotifyBackdrop)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffsetY > 140f) {
                                    dragOffsetY = 0f
                                    onMinimize()
                                } else {
                                    dragOffsetY = 0f
                                }
                            },
                            onDragCancel = { dragOffsetY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                            },
                        )
                    }
                    .statusBarsPadding()
                    .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onMinimize) {
                        Icon(
                            Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Minimize",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (showLyrics) "LIVE LYRICS" else "PLAYING FROM LIBRARY",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                        Text(
                            text = "PVLM Music",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                    IconButton(onClick = { showLyrics = !showLyrics }) {
                        Icon(
                            Icons.Outlined.Lyrics,
                            contentDescription = "Lyrics",
                            tint = if (showLyrics) accent else Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                // Center: Solid Album Card OR Live Synced Spotify-Style Lyrics
                if (showLyrics) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 14.dp),
                    ) {
                        when {
                            lyricsLoading -> {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        CircularProgressIndicator(color = accent)
                                        Text(
                                            "Fetching live lyrics…",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            syncedLines.isNotEmpty() -> {
                                LazyColumn(
                                    state = lyricsListState,
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    itemsIndexed(syncedLines, key = { idx, l -> "${idx}_${l.timeMs}" }) {
                                        idx,
                                        line ->
                                        val isActive = idx == activeLineIdx
                                        val textColor by
                                            animateColorAsState(
                                                targetValue =
                                                    if (isActive) MaterialTheme.colorScheme.onSurface
                                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                                                animationSpec = tween(220),
                                                label = "lyricColor",
                                            )
                                        Text(
                                            text = line.text,
                                            fontSize = if (isActive) 22.sp else 18.sp,
                                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            lineHeight = 30.sp,
                                            color = textColor,
                                            modifier =
                                                Modifier.fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onSeek(line.timeMs) }
                                                    .padding(vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            !lyricsResult?.plain.isNullOrBlank() -> {
                                Column(
                                    modifier =
                                        Modifier.fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .padding(22.dp)
                                ) {
                                    Text(
                                        text = lyricsResult?.plain ?: "",
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 30.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            else -> {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "No lyrics found for \"$title\".",
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier =
                                Modifier.size(260.dp)
                                    .shadow(
                                        elevation = 28.dp,
                                        shape = RoundedCornerShape(24.dp),
                                        ambientColor = Color.Black,
                                        spotColor = Color.Black,
                                    )
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(accent, Color(0xFF1A1A22))
                                        )
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.MusicNote,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(96.dp),
                            )
                        }
                        Spacer(Modifier.height(22.dp))
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier.clip(CircleShape).clickable { showLyrics = true },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Lyrics,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Live Lyrics",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                // Track Info + Spotify-style White Scrubber & Controls
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Color.White,
                    )
                    Text(
                        text = artist,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                    Slider(
                        value = currentPosMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                        onValueChange = { onSeek(it.toInt()) },
                        valueRange = 0f..durationMs.toFloat(),
                        colors =
                            SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                            ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val cur = currentPosMs / 1000
                        val tot = durationMs / 1000
                        Text(
                            "%d:%02d".format(cur / 60, cur % 60),
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.7f),
                        )
                        Text(
                            "%d:%02d".format(tot / 60, tot % 60),
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.7f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onToggleRepeat) {
                            Icon(
                                Icons.Outlined.Repeat,
                                contentDescription = "Repeat",
                                tint = if (repeatOne) accent else Color.White.copy(alpha = 0.65f),
                            )
                        }
                        IconButton(onClick = onPrev, enabled = hasPrev) {
                            Icon(
                                Icons.Outlined.SkipPrevious,
                                contentDescription = "Previous",
                                tint =
                                    if (hasPrev) Color.White
                                    else Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(36.dp),
                            )
                        }
                        Box(
                            modifier =
                                Modifier.size(68.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .clickable(onClick = onTogglePlay),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.Black,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                        IconButton(onClick = onNext, enabled = hasNext) {
                            Icon(
                                Icons.Outlined.SkipNext,
                                contentDescription = "Next",
                                tint =
                                    if (hasNext) Color.White
                                    else Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(36.dp),
                            )
                        }
                        IconButton(onClick = { showLyrics = !showLyrics }) {
                            Icon(
                                Icons.Outlined.Lyrics,
                                contentDescription = "Lyrics",
                                tint = if (showLyrics) accent else Color.White.copy(alpha = 0.65f),
                            )
                        }
                    }
                }
            }
        }
    }
}
