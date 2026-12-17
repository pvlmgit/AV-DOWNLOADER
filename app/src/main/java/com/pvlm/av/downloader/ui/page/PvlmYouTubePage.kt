package com.pvlm.av.downloader.ui.page

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pvlm.av.downloader.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.pvlm.av.downloader.ui.page.downloadv2.configure.DownloadDialogViewModel.Action
import com.pvlm.av.downloader.ui.theme.LocalOneUIExtras
import com.pvlm.av.downloader.util.DownloadUtil
import com.pvlm.av.downloader.util.makeToast

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PvlmYouTubePage(dialogViewModel: DownloadDialogViewModel) {
    val context = LocalContext.current
    val extras = LocalOneUIExtras.current

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf("https://m.youtube.com") }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }

    val selectionState by dialogViewModel.selectionStateFlow.collectAsStateWithLifecycle()
    val sheetState by dialogViewModel.sheetStateFlow.collectAsStateWithLifecycle()

    val isVideoOrPlaylist =
        currentUrl.contains("/watch?v=", ignoreCase = true) ||
            currentUrl.contains("/shorts/", ignoreCase = true) ||
            currentUrl.contains("/playlist?list=", ignoreCase = true)

    BackHandler(enabled = canGoBack) { webViewRef?.goBack() }

    Box(
        modifier =
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact One UI top bar: Prev, Next, Reload, Copy URL (no URL editor)
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { webViewRef?.goBack() },
                            enabled = canGoBack,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Previous",
                                tint =
                                    if (canGoBack) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = { webViewRef?.goForward() },
                            enabled = canGoForward,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = "Next",
                                tint =
                                    if (canGoForward) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = { webViewRef?.reload() }) {
                            Icon(
                                Icons.Outlined.Refresh,
                                contentDescription = "Reload",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Text(
                        text = "YouTube",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    IconButton(
                        onClick = {
                            val cm =
                                context.getSystemService(Context.CLIPBOARD_SERVICE)
                                    as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("URL", currentUrl))
                            context.makeToast("Link copied")
                        }
                    ) {
                        Icon(
                            Icons.Outlined.ContentCopy,
                            contentDescription = "Copy URL",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = extras.divider)

            // YouTube WebView
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        webChromeClient = WebChromeClient()
                        webViewClient =
                            object : WebViewClient() {
                                override fun doUpdateVisitedHistory(
                                    view: WebView?,
                                    url: String?,
                                    isReload: Boolean,
                                ) {
                                    super.doUpdateVisitedHistory(view, url, isReload)
                                    if (!url.isNullOrBlank()) currentUrl = url
                                    canGoBack = view?.canGoBack() == true
                                    canGoForward = view?.canGoForward() == true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    if (!url.isNullOrBlank()) currentUrl = url
                                    canGoBack = view?.canGoBack() == true
                                    canGoForward = view?.canGoForward() == true
                                }
                            }
                        loadUrl("https://m.youtube.com")
                        webViewRef = this
                    }
                },
            )
        }

        // Floating Download FAB when playing a video / short / playlist
        AnimatedVisibility(
            visible =
                isVideoOrPlaylist &&
                    selectionState is DownloadDialogViewModel.SelectionState.Idle,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier =
                Modifier.align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = 92.dp),
        ) {
            ExtendedFloatingActionButton(
                onClick = {
                    val isPlaylist = currentUrl.contains("/playlist?list=", ignoreCase = true)
                    val prefs = DownloadUtil.DownloadPreferences.createFromPreferences()
                    if (isPlaylist) {
                        dialogViewModel.postAction(
                            Action.FetchPlaylist(
                                url = currentUrl,
                                preferences = prefs.copy(downloadPlaylist = true),
                            )
                        )
                    } else {
                        dialogViewModel.postAction(
                            Action.FetchFormats(
                                url = currentUrl,
                                audioOnly = false,
                                preferences = prefs,
                            )
                        )
                    }
                },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
            ) {
                Icon(Icons.Outlined.Download, contentDescription = "Download", modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }

        if (selectionState is DownloadDialogViewModel.SelectionState.Idle) {
            when (val ss = sheetState) {
                is DownloadDialogViewModel.SheetState.Loading -> {
                    PvlmLoadingDialog(
                        message = "Loading formats…",
                        onCancel = {
                            dialogViewModel.postAction(Action.Cancel)
                            dialogViewModel.postAction(Action.Reset)
                        },
                    )
                }
                is DownloadDialogViewModel.SheetState.Error -> {
                    androidx.compose.runtime.LaunchedEffect(ss) {
                        context.makeToast(ss.throwable.message ?: "Failed to load")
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
                    audioOnly = false,
                    onDismiss = { dialogViewModel.postAction(Action.Reset) },
                )
            }
            is DownloadDialogViewModel.SelectionState.PlaylistSelection -> {
                PvlmPlaylistPage(
                    result = sel.result,
                    defaultAudio = false,
                    onDismiss = { dialogViewModel.postAction(Action.Reset) },
                )
            }
            else -> Unit
        }
    }
}
