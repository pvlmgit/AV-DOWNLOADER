package com.pvlm.av.downloader.ui.page

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pvlm.av.downloader.download.DownloaderV2
import com.pvlm.av.downloader.download.Task.DownloadState
import com.pvlm.av.downloader.ui.common.Route
import com.pvlm.av.downloader.ui.common.animatedComposable
import com.pvlm.av.downloader.ui.component.AdBanner
import com.pvlm.av.downloader.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.pvlm.av.downloader.ui.page.settings.directory.DownloadDirectoryPreferences
import org.koin.compose.koinInject

private data class OneUiTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

private val OneUiTabs =
    listOf(
        OneUiTab(Route.HOME, "Downloads", Icons.Outlined.Download, Icons.Filled.Download),
        OneUiTab(Route.DOWNLOADS, "Files", Icons.Outlined.Folder, Icons.Filled.Folder),
        OneUiTab(Route.SETTINGS_PAGE, "Settings", Icons.Outlined.Settings, Icons.Filled.Settings),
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

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            NavHost(
                navController = navController,
                startDestination = Route.HOME,
            ) {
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

        // AdMob Banner integrated cleanly above bottom nav (hidden during active downloads)
        if (!hasActiveDownloads) {
            AdBanner(applyNavBarsPadding = false)
        }

        // Compact Samsung One UI 9.5 Bottom Navigation fixed to bottom safe area
        if (currentRoute in OneUiTabs.map { it.route }) {
            HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                            .navigationBarsPadding()
                            .height(58.dp)
                            .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OneUiTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        val tint by
                            animateColorAsState(
                                targetValue =
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                animationSpec = tween(160),
                                label = "navTint",
                            )

                        Column(
                            modifier =
                                Modifier.weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { navigateToTab(tab.route) },
                                    )
                                    .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.icon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(21.dp),
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                fontWeight =
                                    if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = tint,
                            )
                        }
                    }
                }
            }
        }
    }
}
