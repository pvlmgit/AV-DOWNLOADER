package com.pvlm.av.downloader.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.media.AudioAttributes
import android.media.MediaMetadata
import android.media.MediaPlayer
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.toArgb
import com.pvlm.av.downloader.MainActivity
import com.pvlm.av.downloader.MusicNotificationReceiver
import com.pvlm.av.downloader.R
import com.pvlm.av.downloader.ui.theme.PvlmUiPrefs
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
    private const val MUSIC_NOTIF_CHANNEL = "pvlm_music_player"
    private const val MUSIC_NOTIF_ID = 9955

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var mediaSession: MediaSession? = null
    private var tickerJob: Job? = null
    private var appContext: Context? = null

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

    private fun ensureMediaSession(context: Context): MediaSession {
        return mediaSession ?: MediaSession(context.applicationContext, "PVLM_AV_MUSIC").apply {
            setCallback(
                object : MediaSession.Callback() {
                    override fun onPlay() {
                        if (!isPlaying) togglePlay(context)
                    }

                    override fun onPause() {
                        if (isPlaying) togglePlay(context)
                    }

                    override fun onSkipToNext() {
                        playNext(context)
                    }

                    override fun onSkipToPrevious() {
                        playPrev(context)
                    }

                    override fun onSeekTo(pos: Long) {
                        seekTo(pos.toInt())
                        updateMediaNotification(context)
                    }

                    override fun onStop() {
                        stopAndClose(context)
                    }
                }
            )
            isActive = true
            mediaSession = this
        }
    }

    private fun createArtworkBitmap(accentArgb: Int): Bitmap {
        val sz = 256
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader =
                    LinearGradient(
                        0f,
                        0f,
                        sz.toFloat(),
                        sz.toFloat(),
                        accentArgb,
                        0xFF0A0E17.toInt(),
                        Shader.TileMode.CLAMP,
                    )
            }
        c.drawRect(0f, 0f, sz.toFloat(), sz.toFloat(), paint)
        val notePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                strokeWidth = 14f
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
            }
        c.drawCircle(96f, 168f, 22f, notePaint)
        c.drawLine(118f, 168f, 118f, 80f, notePaint)
        c.drawLine(118f, 80f, 178f, 96f, notePaint)
        return bmp
    }

    private fun updateMediaNotification(ctx: Context? = appContext) {
        val context = ctx ?: return
        val track = currentTrack ?: return
        try {
            val accentArgb = PvlmUiPrefs.currentAccent.darkColor.toArgb()
            val session = ensureMediaSession(context)
            val title = track.videoTitle.ifBlank { File(track.videoPath).nameWithoutExtension }
            val artist = track.videoAuthor.ifBlank { "PVLM AV DOWNLOADER" }

            // Update MediaSession Metadata & PlaybackState (powers Samsung Now Bar & Live Media Player!)
            session.setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, durationMs.toLong())
                    .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, createArtworkBitmap(accentArgb))
                    .build()
            )
            session.setPlaybackState(
                PlaybackState.Builder()
                    .setActions(
                        PlaybackState.ACTION_PLAY or
                            PlaybackState.ACTION_PAUSE or
                            PlaybackState.ACTION_PLAY_PAUSE or
                            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                            PlaybackState.ACTION_SKIP_TO_NEXT or
                            PlaybackState.ACTION_SEEK_TO or
                            PlaybackState.ACTION_STOP
                    )
                    .setState(
                        if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                        currentPosMs.toLong(),
                        if (isPlaying) 1f else 0f,
                    )
                    .build()
            )
            session.isActive = true

            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        MUSIC_NOTIF_CHANNEL,
                        "Music Player",
                        NotificationManager.IMPORTANCE_LOW,
                    )
                )
            }

            fun actionPi(action: String, reqCode: Int): PendingIntent {
                val i = Intent(context, MusicNotificationReceiver::class.java).apply { this.action = action }
                return PendingIntent.getBroadcast(
                    context,
                    reqCode,
                    i,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }

            val openIntent =
                PendingIntent.getActivity(
                    context,
                    90,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

            val builder =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    Notification.Builder(context, MUSIC_NOTIF_CHANNEL)
                } else {
                    @Suppress("DEPRECATION") Notification.Builder(context)
                }

            val notif =
                builder
                    .setSmallIcon(R.drawable.ic_stat_seal)
                    .setContentTitle(title)
                    .setContentText(artist)
                    .setContentIntent(openIntent)
                    .setOngoing(isPlaying)
                    .setColor(accentArgb)
                    .setColorized(true)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setStyle(
                        Notification.MediaStyle()
                            .setMediaSession(session.sessionToken)
                            .setShowActionsInCompactView(0, 1, 2)
                    )
                    .addAction(
                        Notification.Action.Builder(
                            android.R.drawable.ic_media_previous,
                            "Previous",
                            actionPi(MusicNotificationReceiver.ACTION_PREV, 91),
                        ).build()
                    )
                    .addAction(
                        Notification.Action.Builder(
                            if (isPlaying) android.R.drawable.ic_media_pause
                            else android.R.drawable.ic_media_play,
                            if (isPlaying) "Pause" else "Play",
                            actionPi(MusicNotificationReceiver.ACTION_PLAY_PAUSE, 92),
                        ).build()
                    )
                    .addAction(
                        Notification.Action.Builder(
                            android.R.drawable.ic_media_next,
                            "Next",
                            actionPi(MusicNotificationReceiver.ACTION_NEXT, 93),
                        ).build()
                    )
                    .build()
            manager.notify(MUSIC_NOTIF_ID, notif)
        } catch (_: Exception) {}
    }

    private fun cancelMediaNotification(ctx: Context? = appContext) {
        val context = ctx ?: return
        runCatching {
            mediaSession?.isActive = false
            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.cancel(MUSIC_NOTIF_ID)
        }
    }

    fun playTrack(
        context: Context,
        track: DownloadedVideoInfo,
        library: List<DownloadedVideoInfo> = emptyList(),
        expand: Boolean = true,
    ) {
        appContext = context.applicationContext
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
            updateMediaNotification(context)
        }.onFailure { context.makeToast("Cannot play audio") }
    }

    fun playExternalUri(context: Context, uri: Uri) {
        appContext = context.applicationContext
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
            updateMediaNotification(context)
        }.onFailure { context.makeToast("Cannot open audio file") }
    }

    fun togglePlay(context: Context? = appContext) {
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
            updateMediaNotification(context)
        }
    }

    fun pause() {
        runCatching {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
                isPlaying = false
                tickerJob?.cancel()
                updateMediaNotification()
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

    fun stopAndClose(context: Context? = appContext) {
        tickerJob?.cancel()
        runCatching {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.stop()
        }
        isPlaying = false
        isExpanded = false
        currentTrack = null
        cancelMediaNotification(context)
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
