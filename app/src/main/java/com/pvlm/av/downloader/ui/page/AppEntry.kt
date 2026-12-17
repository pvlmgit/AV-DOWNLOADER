package com.pvlm.av.downloader.ui.page

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Queue
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pvlm.av.downloader.download.DownloaderV2
import com.pvlm.av.downloader.download.Task.DownloadState
import com.pvlm.av.downloader.ui.common.Route
import com.pvlm.av.downloader.ui.common.animatedComposable
import com.pvlm.av.downloader.ui.component.AdBanner
import com.pvlm.av.downloader.ui.component.DnsBlockerGuard
import com.pvlm.av.downloader.ui.component.FeedbackRatingDialog
import com.pvlm.av.downloader.ui.component.FirstTimeIntroGate
import com.pvlm.av.downloader.ui.component.OneUIFloatingTabBar
import com.pvlm.av.downloader.ui.component.OneUITabItem
import com.pvlm.av.downloader.ui.component.PermissionGate
import com.tencent.mmkv.MMKV
import com.pvlm.av.downloader.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.pvlm.av.downloader.util.RemoteConfigManager
import com.pvlm.av.downloader.util.RemoteUpdateDialog
import org.koin.compose.koinInject

private const val ROUTE_YOUTUBE = "pvlm_youtube"

private val OneUiTabs =
    listOf(
        OneUITabItem(Route.HOME, "Home", Icons.Outlined.Download, Icons.Filled.Download),
        OneUITabItem(ROUTE_YOUTUBE, "YouTube", Icons.Outlined.PlayCircle, Icons.Filled.PlayCircle),
        OneUITabItem(Route.TASK_LIST, "Queue", Icons.Outlined.Queue, Icons.Filled.Queue),
        OneUITabItem(Route.DOWNLOADS, "Files", Icons.Outlined.Folder, Icons.Filled.Folder),
        OneUITabItem(Route.SETTINGS_PAGE, "Settings", Icons.Outlined.Settings, Icons.Filled.Settings),
    )

@Composable
fun AppEntry(
    dialogViewModel: DownloadDialogViewModel,
    downloader: DownloaderV2 = koinInject(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Route.HOME
    val selectionState by dialogViewModel.selectionStateFlow.collectAsStateWithLifecycle()

    // Fetch Supabase remote config on launch & whenever app returns to foreground
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                RemoteConfigManager.fetchAsync(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val navigateToTab: (String) -> Unit = { route ->
        if (currentRoute != route) {
            navController.navigate(route) {
                launchSingleTop = true
                popUpTo(Route.HOME) { saveState = true }
                restoreState = true
            }
        }
    }

    val activeQueueCount =
        downloader.getTaskStateMap().values.count {
            it.downloadState is DownloadState.Running ||
                it.downloadState is DownloadState.FetchingInfo ||
                it.downloadState is DownloadState.Idle ||
                it.downloadState is DownloadState.ReadyWithInfo
        }

    FirstTimeIntroGate {
        PermissionGate {
            var hasOpenedYouTube by rememberSaveable { mutableStateOf(false) }
            val isYouTubeActive = currentRoute == ROUTE_YOUTUBE
            if (isYouTubeActive && !hasOpenedYouTube) hasOpenedYouTube = true

            // Occasional feedback prompt (every 6th launch)
            var showRandomFeedback by rememberSaveable {
                val kv = MMKV.defaultMMKV()
                val launches = kv.decodeInt("pvlm_launch_count", 0) + 1
                kv.encode("pvlm_launch_count", launches)
                mutableStateOf(launches > 1 && launches % 6 == 0)
            }

        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            NavHost(
                navController = navController,
                startDestination = Route.HOME,
                modifier = Modifier.fillMaxSize(),
            ) {
                animatedComposable(Route.HOME) {
                    PvlmDownloadPage(
                        dialogViewModel = dialogViewModel,
                        onSeeAllFiles = { navigateToTab(Route.DOWNLOADS) },
                        downloader = downloader,
                    )
                }
                animatedComposable(ROUTE_YOUTUBE) {
                    Box(modifier = Modifier.fillMaxSize())
                }
                animatedComposable(Route.TASK_LIST) {
                    PvlmQueuePage(
                        downloader = downloader,
                        dialogViewModel = dialogViewModel,
                        onOpenFormats = { navigateToTab(Route.HOME) },
                    )
                }
                animatedComposable(Route.DOWNLOADS) { PvlmFilesPage() }
                animatedComposable(Route.SETTINGS_PAGE) { PvlmSettingsPage() }
            }

            // Keep YouTube WebView mounted once opened so state persists across tabs, auto-pausing audio/video when inactive
            if (hasOpenedYouTube) {
                Box(
                    modifier =
                        Modifier.fillMaxSize()
                            .zIndex(if (isYouTubeActive) 1f else -1f)
                            .graphicsLayer { alpha = if (isYouTubeActive) 1f else 0f }
                ) {
                    PvlmYouTubePage(
                        dialogViewModel = dialogViewModel,
                        isActive = isYouTubeActive,
                    )
                }
            }

            // Global background Music Player (hidden while on YouTube tab; visible on all other tabs)
            if (!isYouTubeActive) {
                GlobalMusicPlayerOverlay(modifier = Modifier.zIndex(1.5f))
            }

            // Hide floating bottom nav while Playlist / Format overlay is open; restore on back
            if (
                currentRoute in OneUiTabs.map { it.route } &&
                    selectionState is DownloadDialogViewModel.SelectionState.Idle
            ) {
                OneUIFloatingTabBar(
                    items = OneUiTabs,
                    currentRoute = currentRoute,
                    onSelect = navigateToTab,
                    badgeCounts = mapOf(Route.TASK_LIST to activeQueueCount),
                    modifier = Modifier.align(Alignment.BottomCenter).zIndex(2f),
                )
            }

            YtdlpUpdater()
            RemoteUpdateDialog()
            DnsBlockerGuard()
            if (showRandomFeedback) {
                FeedbackRatingDialog(onDismiss = { showRandomFeedback = false })
            }
        }
        }
    }
}
