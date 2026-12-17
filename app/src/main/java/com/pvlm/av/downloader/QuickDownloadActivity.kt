package com.pvlm.av.downloader

import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pvlm.av.downloader.ui.common.LocalDarkTheme
import com.pvlm.av.downloader.ui.common.SettingsProvider
import com.pvlm.av.downloader.ui.component.OneUIEasing
import com.pvlm.av.downloader.ui.component.showDownloadPopupNotification
import com.pvlm.av.downloader.ui.page.PvlmFormatPage
import com.pvlm.av.downloader.ui.page.PvlmLoadingDialog
import com.pvlm.av.downloader.ui.page.PvlmPlaylistPage
import com.pvlm.av.downloader.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.pvlm.av.downloader.ui.page.downloadv2.configure.DownloadDialogViewModel.Action
import com.pvlm.av.downloader.ui.page.downloadv2.configure.DownloadDialogViewModel.SelectionState
import com.pvlm.av.downloader.ui.theme.LocalOneUIExtras
import com.pvlm.av.downloader.ui.theme.PvlmUiPrefs
import com.pvlm.av.downloader.ui.theme.SealTheme
import com.pvlm.av.downloader.util.CONVERT_MP3
import com.pvlm.av.downloader.util.DownloadUtil
import com.pvlm.av.downloader.util.FORMAT_COMPATIBILITY
import com.pvlm.av.downloader.util.HIGH
import com.pvlm.av.downloader.util.LOW
import com.pvlm.av.downloader.util.MEDIUM
import com.pvlm.av.downloader.util.PreferenceUtil
import com.pvlm.av.downloader.util.RES_1080P
import com.pvlm.av.downloader.util.RES_480P
import com.pvlm.av.downloader.util.RES_720P
import com.pvlm.av.downloader.util.RES_HIGHEST
import com.pvlm.av.downloader.util.makeToast
import com.pvlm.av.downloader.util.matchUrlFromSharedText
import com.pvlm.av.downloader.util.setLanguage
import kotlinx.coroutines.runBlocking
import org.koin.androidx.viewmodel.ext.android.getViewModel

class QuickDownloadActivity : ComponentActivity() {
    private var sharedUrlCached: String = ""

    private fun Intent.getSharedURL(): String? {
        return when (action) {
            Intent.ACTION_VIEW -> dataString
            Intent.ACTION_SEND -> {
                getStringExtra(Intent.EXTRA_TEXT)?.let { sharedContent ->
                    removeExtra(Intent.EXTRA_TEXT)
                    matchUrlFromSharedText(sharedContent)
                }
            }
            else -> null
        }
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class, ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intent.getSharedURL()?.let { sharedUrlCached = it }

        if (sharedUrlCached.isEmpty()) {
            finish()
            return
        }

        App.startService()
        enableEdgeToEdge()

        window.run {
            setBackgroundDrawable(ColorDrawable(0))
            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
            } else {
                @Suppress("DEPRECATION")
                setType(WindowManager.LayoutParams.TYPE_SYSTEM_ALERT)
            }
        }

        if (Build.VERSION.SDK_INT < 33) {
            runBlocking { setLanguage(PreferenceUtil.getLocaleFromPreference()) }
        }

        val viewModel: DownloadDialogViewModel = getViewModel()

        setContent {
            SettingsProvider(calculateWindowSizeClass(this).widthSizeClass) {
                SealTheme(darkTheme = LocalDarkTheme.current.isDarkTheme()) {
                    val selectionState by viewModel.selectionStateFlow.collectAsStateWithLifecycle()
                    val sheetStateFlowVal by viewModel.sheetStateFlow.collectAsStateWithLifecycle()
                    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

                    val looksLikePlaylist =
                        sharedUrlCached.contains("/playlist", ignoreCase = true) ||
                            (sharedUrlCached.contains("list=", ignoreCase = true) &&
                                !sharedUrlCached.contains("list=RD", ignoreCase = true))
                    var isPlaylist by rememberSaveable { mutableStateOf(looksLikePlaylist) }
                    var isAudio by rememberSaveable { mutableStateOf(PvlmUiPrefs.defaultAudioOnly) }
                    var videoRes by rememberSaveable { mutableIntStateOf(RES_HIGHEST) }
                    var audioQual by rememberSaveable { mutableIntStateOf(HIGH) }

                    fun buildPrefs(audioOverride: Boolean = isAudio, resOverride: Int = videoRes) =
                        DownloadUtil.DownloadPreferences.createFromPreferences().copy(
                            extractAudio = audioOverride,
                            videoFormat = FORMAT_COMPATIBILITY,
                            videoResolution = resOverride,
                            convertAudio = audioOverride,
                            audioConvertFormat = CONVERT_MP3,
                            audioQuality = audioQual,
                            downloadPlaylist = isPlaylist,
                        )

                    fun triggerQuickPreset(audio: Boolean, res: Int = RES_HIGHEST) {
                        showDownloadPopupNotification(this@QuickDownloadActivity, audio)
                        this@QuickDownloadActivity.makeToast(
                            if (audio) "Downloading MP3…" else "Downloading MP4…"
                        )
                        viewModel.postAction(
                            Action.DownloadWithPreset(
                                urlList = listOf(sharedUrlCached),
                                preferences = buildPrefs(audioOverride = audio, resOverride = res).copy(downloadPlaylist = false),
                            )
                        )
                        finish()
                    }

                    when (val sel = selectionState) {
                        is SelectionState.FormatSelection -> {
                            PvlmFormatPage(
                                videoInfo = sel.info,
                                audioOnly = isAudio,
                                onDismiss = {
                                    viewModel.postAction(Action.Reset)
                                    finish()
                                },
                            )
                        }
                        is SelectionState.PlaylistSelection -> {
                            PvlmPlaylistPage(
                                result = sel.result,
                                defaultAudio = isAudio,
                                onDismiss = {
                                    viewModel.postAction(Action.Reset)
                                    finish()
                                },
                            )
                        }
                        SelectionState.Idle -> {
                            when (val ss = sheetStateFlowVal) {
                                is DownloadDialogViewModel.SheetState.Loading -> {
                                    PvlmLoadingDialog(
                                        message = "Loading formats…",
                                        onCancel = {
                                            viewModel.postAction(Action.Cancel)
                                            viewModel.postAction(Action.Reset)
                                        },
                                    )
                                }
                                is DownloadDialogViewModel.SheetState.Error -> {
                                    androidx.compose.runtime.LaunchedEffect(ss) {
                                        this@QuickDownloadActivity.makeToast(
                                            ss.throwable.message ?: "Failed to load formats"
                                        )
                                        viewModel.postAction(Action.Reset)
                                    }
                                }
                                else -> {
                                    ModalBottomSheet(
                                        onDismissRequest = { finish() },
                                        sheetState = sheetState,
                                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        dragHandle = null,
                                    ) {
                                        QuickDownloadOneUiSheet(
                                            url = sharedUrlCached,
                                            isAudio = isAudio,
                                            isPlaylist = isPlaylist,
                                            looksLikePlaylist = looksLikePlaylist,
                                            videoRes = videoRes,
                                            audioQual = audioQual,
                                            onModeChange = { isAudio = it },
                                            onPlaylistChange = { isPlaylist = it },
                                            onVideoResChange = { videoRes = it },
                                            onAudioQualChange = { audioQual = it },
                                            onQuickMp4Best = { triggerQuickPreset(audio = false, res = RES_HIGHEST) },
                                            onQuickMp4720 = { triggerQuickPreset(audio = false, res = RES_720P) },
                                            onQuickMp3 = { triggerQuickPreset(audio = true) },
                                            onFormats = {
                                                viewModel.postAction(
                                                    Action.FetchFormats(
                                                        url = sharedUrlCached,
                                                        audioOnly = isAudio,
                                                        preferences = buildPrefs(),
                                                    )
                                                )
                                            },
                                            onDownload = {
                                                if (isPlaylist) {
                                                    viewModel.postAction(
                                                        Action.FetchPlaylist(
                                                            url = sharedUrlCached,
                                                            preferences = buildPrefs().copy(downloadPlaylist = true),
                                                        )
                                                    )
                                                } else {
                                                    showDownloadPopupNotification(
                                                        this@QuickDownloadActivity,
                                                        isAudio,
                                                    )
                                                    viewModel.postAction(
                                                        Action.DownloadWithPreset(
                                                            urlList = listOf(sharedUrlCached),
                                                            preferences = buildPrefs(),
                                                        )
                                                    )
                                                    finish()
                                                }
                                            },
                                            onClose = { finish() },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickDownloadOneUiSheet(
    url: String,
    isAudio: Boolean,
    isPlaylist: Boolean,
    looksLikePlaylist: Boolean,
    videoRes: Int,
    audioQual: Int,
    onModeChange: (Boolean) -> Unit,
    onPlaylistChange: (Boolean) -> Unit,
    onVideoResChange: (Int) -> Unit,
    onAudioQualChange: (Int) -> Unit,
    onQuickMp4Best: () -> Unit,
    onQuickMp4720: () -> Unit,
    onQuickMp3: () -> Unit,
    onFormats: () -> Unit,
    onDownload: () -> Unit,
    onClose: () -> Unit,
) {
    val extras = LocalOneUIExtras.current

    Column(
        modifier =
            Modifier.fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header: UPPERCASE "QUICK DOWNLOAD"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "PVLM AV DOWNLOADER",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "QUICK DOWNLOAD",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = "Close",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // URL Pill
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = url,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            )
        }

        // Recommended 1-Tap Formats (MP4 / MP3)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "RECOMMENDED · 1-TAP",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "MP4 · Best" to onQuickMp4Best,
                    "MP4 · 720p" to onQuickMp4720,
                    "MP3 · High" to onQuickMp3,
                ).forEach { (label, action) ->
                    Surface(
                        shape = CircleShape,
                        color = extras.accentSoft,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f).clip(CircleShape).clickable { action() },
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        // Playlist Mode Toggle (auto-checked if playlist URL detected)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isPlaylist) extras.accentSoft else MaterialTheme.colorScheme.background,
            border =
                BorderStroke(
                    1.dp,
                    if (isPlaylist) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                ),
            modifier =
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onPlaylistChange(!isPlaylist) },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (looksLikePlaylist) "Playlist detected · Scan all items" else "Download as Playlist",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPlaylist) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Pick songs/videos with checkboxes",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                androidx.compose.material3.Checkbox(
                    checked = isPlaylist,
                    onCheckedChange = onPlaylistChange,
                )
            }
        }

        // Video / Audio Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickModeCard(
                title = "VIDEO",
                subtitle = "MP4 · Quality",
                icon = Icons.Outlined.VideoFile,
                selected = !isAudio,
                accentSoft = extras.accentSoft,
                modifier = Modifier.weight(1f),
                onClick = { onModeChange(false) },
            )
            QuickModeCard(
                title = "AUDIO",
                subtitle = "MP3 · Quality",
                icon = Icons.Outlined.AudioFile,
                selected = isAudio,
                accentSoft = extras.accentSoft,
                modifier = Modifier.weight(1f),
                onClick = { onModeChange(true) },
            )
        }

        // Quality Pills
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
                    QuickChip(
                        label = label,
                        selected = videoRes == res,
                        modifier = Modifier.weight(1f),
                        onClick = { onVideoResChange(res) },
                    )
                }
            } else {
                listOf(HIGH to "High", MEDIUM to "Medium", LOW to "Low").forEach { (q, label) ->
                    QuickChip(
                        label = label,
                        selected = audioQual == q,
                        modifier = Modifier.weight(1f),
                        onClick = { onAudioQualChange(q) },
                    )
                }
            }
        }

        // Actions: Formats + QUICK DOWNLOAD Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onFormats,
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            ) {
                Icon(Icons.Outlined.Tune, contentDescription = "Formats", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Formats", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = onDownload,
                shape = CircleShape,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                    ),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isPlaylist) "SCAN PLAYLIST" else "QUICK DOWNLOAD",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                )
            }
        }
    }
}

@Composable
private fun QuickModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    accentSoft: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg by
        animateColorAsState(
            targetValue = if (selected) accentSoft else MaterialTheme.colorScheme.surfaceContainerHigh,
            animationSpec = tween(220, easing = OneUIEasing),
            label = "qdModeBg",
        )
    val border by
        animateColorAsState(
            targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
            animationSpec = tween(220, easing = OneUIEasing),
            label = "qdModeBorder",
        )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(1.5.dp, border),
        modifier = modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(text = subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun QuickChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg by
        animateColorAsState(
            targetValue =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerHigh,
            animationSpec = tween(200, easing = OneUIEasing),
            label = "qdChipBg",
        )
    val fg by
        animateColorAsState(
            targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = tween(200, easing = OneUIEasing),
            label = "qdChipFg",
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
