package com.junkfood.seal.ui.page

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.junkfood.seal.download.DownloaderV2
import com.junkfood.seal.download.Task.DownloadState
import com.junkfood.seal.ui.common.Route
import com.junkfood.seal.ui.common.animatedComposable
import com.junkfood.seal.ui.component.AdBanner
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.junkfood.seal.ui.page.settings.directory.DownloadDirectoryPreferences
import com.junkfood.seal.ui.page.videolist.VideoListPage
import org.koin.compose.koinInject

private data class NavTab(val route: String, val label: String, val icon: ImageVector)

private val PvlmTabs =
    listOf(
        NavTab(Route.HOME, "Download", Icons.Outlined.Download),
        NavTab(Route.DOWNLOADS, "Files", Icons.Outlined.Folder),
        NavTab(Route.SETTINGS_PAGE, "Settings", Icons.Outlined.Settings),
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

    val hasActiveDownloads =
        downloader.getTaskStateMap().values.any {
            it.downloadState is DownloadState.Running ||
                it.downloadState is DownloadState.FetchingInfo
        }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            NavHost(
                navController = navController,
                startDestination = Route.HOME,
            ) {
                animatedComposable(Route.HOME) {
                    PvlmDownloadPage(dialogViewModel = dialogViewModel, downloader = downloader)
                }
                animatedComposable(Route.DOWNLOADS) {
                    VideoListPage {
                        navController.navigate(Route.HOME) {
                            launchSingleTop = true
                            popUpTo(Route.HOME)
                        }
                    }
                }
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

        // Bottom 3-tab LocalDrop navigation bar
        if (currentRoute in PvlmTabs.map { it.route }) {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .then(if (hasActiveDownloads) Modifier.navigationBarsPadding() else Modifier),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PvlmTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color =
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                else Color.Transparent,
                            modifier =
                                Modifier.weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (!selected) {
                                            navController.navigate(tab.route) {
                                                launchSingleTop = true
                                                popUpTo(Route.HOME) { saveState = true }
                                                restoreState = true
                                            }
                                        }
                                    },
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint =
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = tab.label,
                                    fontSize = 11.sp,
                                    fontWeight =
                                        if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color =
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // AdMob banner at bottom (hidden during active downloads)
        if (!hasActiveDownloads) {
            AdBanner()
        }
    }
}
