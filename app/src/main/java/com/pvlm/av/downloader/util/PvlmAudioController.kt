package com.pvlm.av.downloader.util

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pvlm.av.downloader.database.objects.DownloadedVideoInfo
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object PvlmAudioController {
    val AUDIO_EXTS = setOf("MP3", "M4A", "OPUS", "WAV", "FLAC", "OGG", "AAC")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null

    var currentTrack by mutableStateOf<DownloadedVideoInfo?>(null)
        private set

    var queue by mutableStateOf<List<DownloadedVideoInfo>>(emptyList())
        private set

    var isPlaying by mutableStateOf(false)
        private set

    var isExpanded by mutableStateOf(false)
        private set

    var repeatOne by mutableStateOf(false)
        private set

    var currentPosMs by mutableIntStateOf(0)
        private set

    var durationMs by mutableIntStateOf(1)
        private set

    fun isAudioPath(path: String): Boolean = File(path).extension.uppercase() in AUDIO_EXTS

    private fun ensurePlayer(): MediaPlayer {
        return mediaPlayer ?: MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mediaPlayer = this
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob =
            scope.launch {
                while (currentTrack != null && isPlaying) {
                    runCatching {
                        mediaPlayer?.let { mp ->
                            currentPosMs = mp.currentPosition
                            durationMs = mp.duration.coerceAtLeast(1)
                        }
                    }
                    delay(250)
                }
            }
    }

    fun playTrack(
        context: Context,
        track: DownloadedVideoInfo,
        library: List<DownloadedVideoInfo> = emptyList(),
        expand: Boolean = true,
    ) {
        val f = File(track.videoPath)
        if (!f.exists()) {
            context.makeToast("Audio file not found")
            return
        }
        if (library.isNotEmpty()) queue = library
        runCatching {
            val mp = ensurePlayer()
            mp.reset()
            mp.setDataSource(track.videoPath)
            mp.isLooping = repeatOne
            mp.setOnCompletionListener {
                if (!repeatOne) {
                    if (hasNext()) playNext(context)
                    else {
                        isPlaying = false
                        tickerJob?.cancel()
                    }
                }
            }
            mp.prepare()
            mp.start()
            currentTrack = track
            durationMs = mp.duration.coerceAtLeast(1)
            currentPosMs = 0
            isPlaying = true
            isExpanded = expand
            startTicker()
        }.onFailure { context.makeToast("Cannot play audio") }
    }

    fun playExternalUri(context: Context, uri: Uri) {
        val name =
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
                }
            }.getOrNull() ?: uri.lastPathSegment ?: "Audio Track"

        val externalInfo =
            DownloadedVideoInfo(
                id = uri.hashCode(),
                videoTitle = name.substringBeforeLast('.'),
                videoAuthor = "Local Audio",
                videoUrl = "",
                thumbnailUrl = "",
                videoPath = uri.toString(),
            )
        runCatching {
            val mp = ensurePlayer()
            mp.reset()
            mp.setDataSource(context, uri)
            mp.isLooping = repeatOne
            mp.setOnCompletionListener {
                if (!repeatOne) {
                    isPlaying = false
                    tickerJob?.cancel()
                }
            }
            mp.prepare()
            mp.start()
            currentTrack = externalInfo
            queue = listOf(externalInfo)
            durationMs = mp.duration.coerceAtLeast(1)
            currentPosMs = 0
            isPlaying = true
            isExpanded = true
            startTicker()
        }.onFailure { context.makeToast("Cannot open audio file") }
    }

    fun togglePlay() {
        val mp = mediaPlayer ?: return
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
                tickerJob?.cancel()
            } else {
                mp.start()
                isPlaying = true
                startTicker()
            }
        }
    }

    fun pause() {
        runCatching {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
                isPlaying = false
                tickerJob?.cancel()
            }
        }
    }

    fun seekTo(ms: Int) {
        currentPosMs = ms.coerceIn(0, durationMs)
        runCatching { mediaPlayer?.seekTo(currentPosMs) }
    }

    fun toggleRepeat() {
        repeatOne = !repeatOne
        runCatching { mediaPlayer?.isLooping = repeatOne }
    }

    fun expand() {
        if (currentTrack != null) isExpanded = true
    }

    fun minimize() {
        isExpanded = false
    }

    fun stopAndClose() {
        tickerJob?.cancel()
        runCatching {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.stop()
        }
        isPlaying = false
        isExpanded = false
        currentTrack = null
    }

    fun hasPrev(): Boolean {
        val cur = currentTrack ?: return false
        return queue.indexOfFirst { it.id == cur.id } > 0
    }

    fun hasNext(): Boolean {
        val cur = currentTrack ?: return false
        val idx = queue.indexOfFirst { it.id == cur.id }
        return idx >= 0 && idx < queue.lastIndex
    }

    fun playPrev(context: Context) {
        val cur = currentTrack ?: return
        val idx = queue.indexOfFirst { it.id == cur.id }
        if (idx > 0) playTrack(context, queue[idx - 1], queue, expand = isExpanded)
    }

    fun playNext(context: Context) {
        val cur = currentTrack ?: return
        val idx = queue.indexOfFirst { it.id == cur.id }
        if (idx >= 0 && idx < queue.lastIndex) {
            playTrack(context, queue[idx + 1], queue, expand = isExpanded)
        }
    }
}
