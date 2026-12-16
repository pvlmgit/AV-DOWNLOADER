package com.pvlm.av.downloader.ui.page

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.pvlm.av.downloader.App
import com.pvlm.av.downloader.ui.page.settings.directory.Directory
import com.pvlm.av.downloader.util.FileUtil
import com.pvlm.av.downloader.util.makeToast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pvlm.av.downloader.BuildConfig
import com.pvlm.av.downloader.ui.common.LocalDarkTheme
import com.pvlm.av.downloader.ui.component.OneUIChevron
import com.pvlm.av.downloader.ui.component.OneUIGroupCard
import com.pvlm.av.downloader.ui.component.OneUIGroupTitle
import com.pvlm.av.downloader.ui.component.OneUIRow
import com.pvlm.av.downloader.ui.component.OneUISwitch
import com.pvlm.av.downloader.util.DarkThemePreference
import com.pvlm.av.downloader.util.PreferenceUtil

@Composable
fun PvlmSettingsPage() {
    val context = LocalContext.current
    val darkThemePref = LocalDarkTheme.current
    val isDark = darkThemePref.isDarkTheme()
    val followSystem = darkThemePref.darkThemeValue == DarkThemePreference.FOLLOW_SYSTEM
    var currentDir by remember { mutableStateOf(App.videoDownloadDir) }

    val folderPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            uri?.let {
                App.updateDownloadDir(it, Directory.VIDEO)
                App.updateDownloadDir(it, Directory.AUDIO)
                currentDir = FileUtil.getRealPath(it)
                context.makeToast("Download folder updated")
            }
        }

    LazyColumn(
        modifier =
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    ) {
        // One UI 9.5 Display Header (32sp / 700 / -0.5sp) + 40dp Circle Theme Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Settings",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    lineHeight = 38.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Box(
                    modifier =
                        Modifier.size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable {
                                PreferenceUtil.modifyDarkThemePreference(
                                    darkThemeValue =
                                        if (isDark) DarkThemePreference.OFF
                                        else DarkThemePreference.ON
                                )
                            },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector =
                            if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = "Toggle theme",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // Appearance Group
        item {
            Spacer(Modifier.height(8.dp))
            OneUIGroupTitle("Appearance")
            OneUIGroupCard {
                OneUIRow(
                    title = "Dark mode",
                    subtitle = if (isDark) "True black AMOLED theme" else "Light theme",
                    icon = {
                        Icon(
                            Icons.Outlined.DarkMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailing = {
                        OneUISwitch(
                            checked = isDark,
                            onCheckedChange = { checked ->
                                PreferenceUtil.modifyDarkThemePreference(
                                    darkThemeValue =
                                        if (checked) DarkThemePreference.ON
                                        else DarkThemePreference.OFF
                                )
                            },
                        )
                    },
                )
                OneUIRow(
                    title = "System default",
                    subtitle = "Match device dark/light theme automatically",
                    icon = {
                        Icon(
                            Icons.Outlined.SettingsBrightness,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    isLast = true,
                    trailing = {
                        OneUISwitch(
                            checked = followSystem,
                            onCheckedChange = { checked ->
                                PreferenceUtil.modifyDarkThemePreference(
                                    darkThemeValue =
                                        if (checked) DarkThemePreference.FOLLOW_SYSTEM
                                        else if (isDark) DarkThemePreference.ON
                                        else DarkThemePreference.OFF
                                )
                            },
                        )
                    },
                )
            }
        }

        // Storage Group (Own clean folder picker — no Seal settings)
        item {
            Spacer(Modifier.height(22.dp))
            OneUIGroupTitle("Storage")
            OneUIGroupCard {
                OneUIRow(
                    title = "Download folder",
                    subtitle = currentDir.ifBlank { "Default Downloads folder" },
                    icon = {
                        Icon(
                            Icons.Outlined.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    isLast = true,
                    trailing = { OneUIChevron() },
                    onClick = { folderPicker.launch(null) },
                )
            }
        }

        // About Group
        item {
            Spacer(Modifier.height(22.dp))
            OneUIGroupTitle("About")
            OneUIGroupCard {
                OneUIRow(
                    title = "PVLM AV DOWNLOADER",
                    subtitle = "Version ${BuildConfig.VERSION_NAME}",
                    icon = {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailing = {},
                )
                OneUIRow(
                    title = "Open-source licenses",
                    subtitle = "GNU GPL-3.0 · yt-dlp · youtubedl-android",
                    icon = {
                        Icon(
                            Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    isLast = true,
                    trailing = {},
                )
            }
        }
    }
}
