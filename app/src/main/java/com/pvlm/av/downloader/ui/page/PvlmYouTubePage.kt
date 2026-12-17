package com.pvlm.av.downloader.ui.page

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.pvlm.av.downloader.ui.common.LocalDarkTheme
import com.pvlm.av.downloader.ui.theme.PvlmUiPrefs
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pvlm.av.downloader.ui.component.OneUIEasing
import com.pvlm.av.downloader.ui.component.showDownloadPopupNotification
import com.pvlm.av.downloader.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.pvlm.av.downloader.ui.page.downloadv2.configure.DownloadDialogViewModel.Action
import com.pvlm.av.downloader.ui.theme.LocalOneUIExtras
import com.pvlm.av.downloader.util.CONVERT_MP3
import com.pvlm.av.downloader.util.DownloadUtil
import com.pvlm.av.downloader.util.FORMAT_COMPATIBILITY
import com.pvlm.av.downloader.util.HIGH
import com.pvlm.av.downloader.util.LOW
import com.pvlm.av.downloader.util.MEDIUM
import com.pvlm.av.downloader.util.PvlmAudioController
import com.pvlm.av.downloader.util.RES_1080P
import com.pvlm.av.downloader.util.RES_480P
import com.pvlm.av.downloader.util.RES_720P
import com.pvlm.av.downloader.util.RES_HIGHEST
import com.pvlm.av.downloader.util.makeToast
import java.io.ByteArrayInputStream

private val YT_AD_URL_PATTERNS =
    listOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.",
        "/pagead/",
        "/api/stats/ads",
        "/ptracking",
        "/get_midroll_info",
        "youtube.com/youtubei/v1/log_event",
        "googleads.g.doubleclick.net",
        "static.doubleclick.net",
    )

private const val YT_ADBLOCK_JS =
    """
    (function() {
      if (!document.getElementById('pvlm-yt-adblock-css')) {
        var style = document.createElement('style');
        style.id = 'pvlm-yt-adblock-css';
        style.textContent =
          'ytm-promoted-sparkles-web-renderer, ytm-promoted-video-renderer, ' +
          'ytm-companion-ad-renderer, ytm-ad-slot-renderer, ad-slot-renderer, ' +
          '.ytp-ad-module, .ytp-ad-overlay-container, .ytp-ad-player-overlay, ' +
          '.ad-interrupting .video-ads, ytm-mealbar-promo-renderer { display: none !important; }';
        (document.head || document.documentElement).appendChild(style);
      }
      if (!window.__pvlmPlayHook) {
        window.__pvlmPlayHook = true;
        document.addEventListener('play', function(e) {
          try {
            if (e && e.target && (e.target.tagName === 'VIDEO' || e.target.tagName === 'AUDIO')) {
              if (window.PvlmYt && window.PvlmYt.onVideoPlay) window.PvlmYt.onVideoPlay();
            }
          } catch (err) {}
        }, true);
      }
      if (!window.__pvlmAdBlockerRunning) {
        window.__pvlmAdBlockerRunning = true;
        setInterval(function() {
          try {
            var skip = document.querySelector('.ytp-ad-skip-button, .ytp-skip-ad-button, .ytp-ad-skip-button-modern');
            if (skip) skip.click();
            var adShowing = document.querySelector('.ad-showing, .ad-interrupting');
            if (adShowing) {
              var v = document.querySelector('video');
              if (v && isFinite(v.duration) && v.duration > 0) {
                v.muted = true;
                v.currentTime = v.duration;
              }
            }
          } catch (e) {}
        }, 450);
      }
    })();
    """

private fun isAdRequest(url: String): Boolean {
    val lower = url.lowercase()
    return YT_AD_URL_PATTERNS.any { lower.contains(it) }
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PvlmYouTubePage(
    dialogViewModel: DownloadDialogViewModel,
    isActive: Boolean = true,
) {
    val context = LocalContext.current
    val extras = LocalOneUIExtras.current
    val isDark = LocalDarkTheme.current.isDarkTheme()

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(PvlmUiPrefs.lastYouTubeUrl) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var showSaveSheet by rememberSaveable { mutableStateOf(false) }

    var isAudio by rememberSaveable { mutableStateOf(PvlmUiPrefs.defaultAudioOnly) }
    var videoRes by rememberSaveable { mutableIntStateOf(RES_HIGHEST) }
    var audioQual by rememberSaveable { mutableIntStateOf(HIGH) }
    var customTitle by rememberSaveable { mutableStateOf("") }

    // Sync default format preference when changed in Settings
    LaunchedEffect(PvlmUiPrefs.defaultAudioOnly) {
        isAudio = PvlmUiPrefs.defaultAudioOnly
    }

    // Pause YouTube playback when leaving tab; do NOT stop app music just for opening YouTube (stops only when a YT video plays)
    LaunchedEffect(isActive, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isActive) {
            wv.onResume()
        } else {
            wv.evaluateJavascript(
                "document.querySelectorAll('video,audio').forEach(function(e){try{e.pause();}catch(x){}});",
                null,
            )
            wv.onPause()
        }
    }

    // Auto-sync YouTube Dark / Light theme whenever app theme changes
    var lastAppliedDark by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(isDark, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        val prefCookie =
            if (isDark) "PREF=f6=400; domain=.youtube.com; path=/"
            else "PREF=f6=80000; domain=.youtube.com; path=/"
        CookieManager.getInstance().setCookie("https://m.youtube.com", prefCookie)
        CookieManager.getInstance().setCookie("https://www.youtube.com", prefCookie)
        CookieManager.getInstance().flush()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            wv.settings.isAlgorithmicDarkeningAllowed = isDark
        }
        val js =
            if (isDark) {
                "document.documentElement.setAttribute('dark','');document.documentElement.style.colorScheme='dark';"
            } else {
                "document.documentElement.removeAttribute('dark');document.documentElement.style.colorScheme='light';"
            }
        wv.evaluateJavascript(js, null)
        if (lastAppliedDark != null && lastAppliedDark != isDark) {
            wv.reload()
        }
        lastAppliedDark = isDark
    }

    val selectionState by dialogViewModel.selectionStateFlow.collectAsStateWithLifecycle()
    val sheetState by dialogViewModel.sheetStateFlow.collectAsStateWithLifecycle()
    val modalSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val isVideoOrPlaylist =
        currentUrl.contains("/watch?v=", ignoreCase = true) ||
            currentUrl.contains("/shorts/", ignoreCase = true) ||
            currentUrl.contains("/playlist?list=", ignoreCase = true)

    fun buildPrefs() =
        DownloadUtil.DownloadPreferences.createFromPreferences().copy(
            extractAudio = isAudio,
            videoFormat = FORMAT_COMPATIBILITY,
            videoResolution = videoRes,
            convertAudio = isAudio,
            audioConvertFormat = CONVERT_MP3,
            audioQuality = audioQual,
        )

    BackHandler(enabled = isActive && canGoBack) { webViewRef?.goBack() }

    Box(
        modifier =
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
    ) {
        // Space at bottom (92dp + navBarsPadding) separates YouTube's bottom bar from our floating nav
        Column(
            modifier =
                Modifier.fillMaxSize()
                    .navigationBarsPadding()
                    .padding(bottom = 92.dp)
        ) {
            // Compact One UI top bar: Prev, Next, Reload, Copy URL (no URL editor)
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { webViewRef?.goBack() }, enabled = canGoBack) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Previous",
                                tint =
                                    if (canGoBack) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = { webViewRef?.goForward() }, enabled = canGoForward) {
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
                        text = "YouTube · Ad-Free",
                        fontSize = 14.sp,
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

            // Ad-Blocked YouTube WebView
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        addJavascriptInterface(
                            object {
                                @JavascriptInterface
                                fun onVideoPlay() {
                                    Handler(Looper.getMainLooper()).post {
                                        if (PvlmAudioController.isPlaying) {
                                            PvlmAudioController.pause()
                                        }
                                    }
                                }
                            },
                            "PvlmYt",
                        )
                        webChromeClient = WebChromeClient()
                        webViewClient =
                            object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): WebResourceResponse? {
                                    val url = request?.url?.toString() ?: return null
                                    if (isAdRequest(url)) {
                                        return WebResourceResponse(
                                            "text/plain",
                                            "utf-8",
                                            ByteArrayInputStream(ByteArray(0)),
                                        )
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }

                                override fun doUpdateVisitedHistory(
                                    view: WebView?,
                                    url: String?,
                                    isReload: Boolean,
                                ) {
                                    super.doUpdateVisitedHistory(view, url, isReload)
                                    if (!url.isNullOrBlank()) {
                                        currentUrl = url
                                        PvlmUiPrefs.updateLastYouTubeUrl(url)
                                    }
                                    canGoBack = view?.canGoBack() == true
                                    canGoForward = view?.canGoForward() == true
                                    view?.evaluateJavascript(YT_ADBLOCK_JS, null)
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    if (!url.isNullOrBlank()) {
                                        currentUrl = url
                                        PvlmUiPrefs.updateLastYouTubeUrl(url)
                                    }
                                    canGoBack = view?.canGoBack() == true
                                    canGoForward = view?.canGoForward() == true
                                    view?.evaluateJavascript(YT_ADBLOCK_JS, null)
                                }
                            }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            settings.isAlgorithmicDarkeningAllowed = isDark
                        }
                        val prefCookie =
                            if (isDark) "PREF=f6=400; domain=.youtube.com; path=/"
                            else "PREF=f6=80000; domain=.youtube.com; path=/"
                        CookieManager.getInstance().setCookie("https://m.youtube.com", prefCookie)
                        CookieManager.getInstance().setCookie("https://www.youtube.com", prefCookie)
                        CookieManager.getInstance().flush()
                        loadUrl(PvlmUiPrefs.lastYouTubeUrl)
                        webViewRef = this
                    }
                },
            )
        }

        // Floating FAB Stack with clear text labels: Format Default Toggle + Quick Download + Save
        AnimatedVisibility(
            visible =
                isVideoOrPlaylist &&
                    selectionState is DownloadDialogViewModel.SelectionState.Idle,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier =
                Modifier.align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = 104.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Default Format Settings Pill FAB (MP4 / MP3)
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shadowElevation = 4.dp,
                    modifier =
                        Modifier.clip(CircleShape).clickable {
                            val next = !PvlmUiPrefs.defaultAudioOnly
                            PvlmUiPrefs.updateDefaultAudioOnly(next)
                            isAudio = next
                            context.makeToast(
                                if (next) "Quick format: Audio (MP3)" else "Quick format: Video (MP4)"
                            )
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Settings,
                            contentDescription = "Default format",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (isAudio) "MP3" else "MP4",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                // Quick Download Labeled Pill FAB
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    shadowElevation = 4.dp,
                    modifier =
                        Modifier.clip(CircleShape).clickable {
                            showDownloadPopupNotification(context, isAudio)
                            context.makeToast("Quick Download (${if (isAudio) "MP3" else "MP4"}) added to Queue")
                            dialogViewModel.postAction(
                                Action.DownloadWithPreset(
                                    urlList = listOf(currentUrl),
                                    preferences = buildPrefs(),
                                )
                            )
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Bolt,
                            contentDescription = "Quick Download",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Quick",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                // Save FAB (opens One UI 9.5 Bottom Sheet only)
                ExtendedFloatingActionButton(
                    onClick = { showSaveSheet = true },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                ) {
                    Icon(
                        Icons.Outlined.Download,
                        contentDescription = "Save",
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Save", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
        }

        // Save Bottom Sheet (never leaves YouTube unless user picks Formats/Playlist)
        if (showSaveSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSaveSheet = false },
                sheetState = modalSheetState,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                dragHandle = null,
            ) {
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "SAVE VIDEO / AUDIO",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        IconButton(onClick = { showSaveSheet = false }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close")
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = currentUrl,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }

                    // Optional custom title field
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        placeholder = {
                            Text(
                                "Custom title (optional)",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors =
                            OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            ),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        YtModeCard(
                            title = "Video",
                            subtitle = "MP4 · Quality",
                            icon = Icons.Outlined.VideoFile,
                            selected = !isAudio,
                            accentSoft = extras.accentSoft,
                            modifier = Modifier.weight(1f),
                            onClick = { isAudio = false },
                        )
                        YtModeCard(
                            title = "Audio",
                            subtitle = "MP3 · Quality",
                            icon = Icons.Outlined.AudioFile,
                            selected = isAudio,
                            accentSoft = extras.accentSoft,
                            modifier = Modifier.weight(1f),
                            onClick = { isAudio = true },
                        )
                    }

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
                                YtQualityChip(
                                    label = label,
                                    selected = videoRes == res,
                                    modifier = Modifier.weight(1f),
                                    onClick = { videoRes = res },
                                )
                            }
                        } else {
                            listOf(HIGH to "High", MEDIUM to "Medium", LOW to "Low").forEach {
                                (q, label) ->
                                YtQualityChip(
                                    label = label,
                                    selected = audioQual == q,
                                    modifier = Modifier.weight(1f),
                                    onClick = { audioQual = q },
                                )
                            }
                        }
                    }

                    val isPlaylistUrl =
                        currentUrl.contains("/playlist", ignoreCase = true) ||
                            (currentUrl.contains("list=", ignoreCase = true) &&
                                !currentUrl.contains("list=RD", ignoreCase = true))
                    if (isPlaylistUrl) {
                        Button(
                            onClick = {
                                showSaveSheet = false
                                dialogViewModel.postAction(
                                    Action.FetchPlaylist(
                                        url = currentUrl,
                                        preferences = buildPrefs().copy(downloadPlaylist = true),
                                    )
                                )
                            },
                            shape = CircleShape,
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = extras.accentSoft,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Playlist Detected · Scan & Select Items",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                showSaveSheet = false
                                dialogViewModel.postAction(
                                    Action.FetchFormats(
                                        url = currentUrl,
                                        audioOnly = isAudio,
                                        preferences = buildPrefs(),
                                    )
                                )
                            },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        ) {
                            Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Formats", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = {
                                showSaveSheet = false
                                showDownloadPopupNotification(context, isAudio)
                                context.makeToast("Added to Queue")
                                val cleanTitle = customTitle.trim().replace("/", "-")
                                val prefs =
                                    if (cleanTitle.isNotEmpty()) {
                                        buildPrefs().copy(outputTemplate = "$cleanTitle.%(ext)s")
                                    } else buildPrefs()
                                dialogViewModel.postAction(
                                    Action.DownloadWithPreset(
                                        urlList = listOf(currentUrl),
                                        preferences = prefs,
                                    )
                                )
                                customTitle = ""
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
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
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
                    LaunchedEffect(ss) {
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
private fun YtModeCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentSoft: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg by
        animateColorAsState(
            targetValue = if (selected) accentSoft else MaterialTheme.colorScheme.surfaceContainerHigh,
            animationSpec = tween(200, easing = OneUIEasing),
            label = "ytModeBg",
        )
    val border by
        animateColorAsState(
            targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
            animationSpec = tween(200, easing = OneUIEasing),
            label = "ytModeBorder",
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
            Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun YtQualityChip(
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
            animationSpec = tween(180, easing = OneUIEasing),
            label = "ytChipBg",
        )
    val fg by
        animateColorAsState(
            targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = tween(180, easing = OneUIEasing),
            label = "ytChipFg",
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
