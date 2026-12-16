package com.pvlm.av.downloader.ui.page

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pvlm.av.downloader.download.DownloaderV2
import com.pvlm.av.downloader.download.Task.DownloadState
import com.pvlm.av.downloader.ui.common.Route
import com.pvlm.av.downloader.ui.common.animatedComposable
import com.pvlm.av.downloader.ui.component.AdBanner
import com.pvlm.av.downloader.ui.component.OneUIFloatingTabBar
import com.pvlm.av.downloader.ui.component.OneUITabItem
import com.pvlm.av.downloader.ui.component.PermissionGate
import com.pvlm.av.downloader.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.pvlm.av.downloader.ui.page.settings.directory.DownloadDirectoryPreferences
import org.koin.compose.koinInject

private val OneUiTabs =
    listOf(
        OneUITabItem(Route.HOME, "Downloads", Icons.Outlined.Download, Icons.Filled.Download),
        OneUITabItem(Route.DOWNLOADS, "Files", Icons.Outlined.Folder, Icons.Filled.Folder),
        OneUITabItem(Route.SETTINGS_PAGE, "Settings", Icons.Outlined.Settings, Icons.Filled.Settings),
    )

@Composable
fun AppEntry(
    dialogViewModel: DownloadDialogViewModel,
    downloader: DownloaderV2 = koinInject(),
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Route.HOME

    val onNavigateBack: () -> Unit = {
        if (navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
            navController.popBackStack()
        }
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

    val hasActiveDownloads =
        downloader.getTaskStateMap().values.any {
            it.downloadState is DownloadState.Running ||
                it.downloadState is DownloadState.FetchingInfo
        }

    PermissionGate {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            NavHost(navController = navController, startDestination = Route.HOME) {
                animatedComposable(Route.HOME) {
                    PvlmDownloadPage(
                        dialogViewModel = dialogViewModel,
                        onSeeAllFiles = { navigateToTab(Route.DOWNLOADS) },
                        downloader = downloader,
                    )
                }
                animatedComposable(Route.DOWNLOADS) { PvlmFilesPage() }
                animatedComposable(Route.SETTINGS_PAGE) {
                    PvlmSettingsPage(
                        onOpenStorage = {
                            navController.navigate(Route.DOWNLOAD_DIRECTORY) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
                animatedComposable(Route.DOWNLOAD_DIRECTORY) {
                    DownloadDirectoryPreferences { onNavigateBack() }
                }
            }
            YtdlpUpdater()
        }

        if (!hasActiveDownloads) {
            AdBanner(applyNavBarsPadding = false)
        }

        if (currentRoute in OneUiTabs.map { it.route }) {
            OneUIFloatingTabBar(
                items = OneUiTabs,
                currentRoute = currentRoute,
                onSelect = navigateToTab,
            )
        }
    }
    }
}
