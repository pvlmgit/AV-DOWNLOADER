package com.pvlm.av.downloader.ui.page

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.SystemUpdate
import com.pvlm.av.downloader.ui.component.DonateDialog
import com.pvlm.av.downloader.ui.component.FeedbackRatingDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pvlm.av.downloader.App
import com.pvlm.av.downloader.BuildConfig
import com.pvlm.av.downloader.ui.common.LocalDarkTheme
import com.pvlm.av.downloader.ui.component.AdBanner
import com.pvlm.av.downloader.ui.component.OneUIChevron
import com.pvlm.av.downloader.ui.component.OneUIEasing
import com.pvlm.av.downloader.ui.component.OneUIGroupCard
import com.pvlm.av.downloader.ui.component.OneUIGroupTitle
import com.pvlm.av.downloader.ui.component.OneUIRow
import com.pvlm.av.downloader.ui.component.OneUISwitch
import com.pvlm.av.downloader.ui.component.iosRubberBand
import com.pvlm.av.downloader.ui.page.settings.directory.Directory
import com.pvlm.av.downloader.ui.theme.LocalOneUIExtras
import com.pvlm.av.downloader.ui.theme.LocalPvlmLayoutPadding
import com.pvlm.av.downloader.ui.theme.PvlmAccentPresets
import com.pvlm.av.downloader.ui.theme.PvlmUiPrefs
import com.pvlm.av.downloader.util.DarkThemePreference
import com.pvlm.av.downloader.util.FileUtil
import com.pvlm.av.downloader.util.PreferenceUtil
import com.pvlm.av.downloader.util.RemoteConfigManager
import com.pvlm.av.downloader.util.makeToast

@Composable
fun PvlmSettingsPage() {
    val context = LocalContext.current
    val darkThemePref = LocalDarkTheme.current
    val isDark = darkThemePref.isDarkTheme()
    val followSystem = darkThemePref.darkThemeValue == DarkThemePreference.FOLLOW_SYSTEM
    val extras = LocalOneUIExtras.current
    val hPad = LocalPvlmLayoutPadding.current
    var currentDir by remember { mutableStateOf(App.videoDownloadDir) }
    var showDonate by remember { mutableStateOf(false) }
    var showFeedback by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }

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
                .statusBarsPadding()
                .iosRubberBand(),
        contentPadding = PaddingValues(start = hPad, end = hPad, top = 12.dp, bottom = 150.dp),
    ) {
        // Header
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
            Spacer(Modifier.height(6.dp))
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

        // Theme Color, Font Size & Layout Size Group
        item {
            Spacer(Modifier.height(22.dp))
            OneUIGroupTitle("Personalization")
            OneUIGroupCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Accent Color Swatches
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Theme color · ${PvlmUiPrefs.currentAccent.name}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            PvlmAccentPresets.forEachIndexed { idx, preset ->
                                val selected = PvlmUiPrefs.accentIndex == idx
                                val swatchColor = if (isDark) preset.darkColor else preset.lightColor
                                Box(
                                    modifier =
                                        Modifier.size(38.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .then(
                                                if (selected)
                                                    Modifier.border(
                                                        2.5.dp,
                                                        MaterialTheme.colorScheme.onSurface,
                                                        CircleShape,
                                                    )
                                                else Modifier
                                            )
                                            .clickable { PvlmUiPrefs.updateAccent(idx) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = preset.name,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Font Size Selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Font size",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(0.9f to "Small", 1.0f to "Normal", 1.12f to "Large").forEach {
                                (scale, label) ->
                                val selected = kotlin.math.abs(PvlmUiPrefs.fontScale - scale) < 0.03f
                                SettingPill(
                                    label = label,
                                    selected = selected,
                                    accentSoft = extras.accentSoft,
                                    modifier = Modifier.weight(1f),
                                    onClick = { PvlmUiPrefs.updateFontScale(scale) },
                                )
                            }
                        }
                    }

                    // Layout Density Selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Layout size",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(0 to "Compact", 1 to "Standard", 2 to "Large").forEach {
                                (sz, label) ->
                                SettingPill(
                                    label = label,
                                    selected = PvlmUiPrefs.layoutSize == sz,
                                    accentSoft = extras.accentSoft,
                                    modifier = Modifier.weight(1f),
                                    onClick = { PvlmUiPrefs.updateLayoutSize(sz) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Storage Group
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

        // Community & Support Group
        item {
            Spacer(Modifier.height(22.dp))
            OneUIGroupTitle("Support & Feedback")
            OneUIGroupCard {
                OneUIRow(
                    title = "Buy me a coffee / Donate",
                    subtitle = "Support Prince Vic Lacson Mayordo",
                    icon = {
                        Icon(
                            Icons.Outlined.Coffee,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    trailing = { OneUIChevron() },
                    onClick = { showDonate = true },
                )
                OneUIRow(
                    title = "Rate & send feedback",
                    subtitle = "Star on GitHub or report suggestions",
                    icon = {
                        Icon(
                            Icons.Outlined.Feedback,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    isLast = true,
                    trailing = { OneUIChevron() },
                    onClick = { showFeedback = true },
                )
            }
        }

        // About & Open-Source Attribution Group (Clean, Simplified, In-App License List)
        item {
            Spacer(Modifier.height(22.dp))
            OneUIGroupTitle("About")
            OneUIGroupCard {
                OneUIRow(
                    title = "PVLM AV DOWNLOADER",
                    subtitle = "v2.0 · Prince Vic Lacson Mayordo",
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
                    title = "Check for updates",
                    subtitle = "Check for newer releases",
                    icon = {
                        Icon(
                            Icons.Outlined.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    trailing = { OneUIChevron() },
                    onClick = {
                        context.makeToast("Checking for updates…")
                        RemoteConfigManager.fetchAsync(context, manual = true) { msg ->
                            msg?.let { context.makeToast(it) }
                        }
                    },
                )
                OneUIRow(
                    title = "Open-source licenses",
                    subtitle = "GPL-3.0 · View all credits & libraries",
                    icon = {
                        Icon(
                            Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    isLast = true,
                    trailing = { OneUIChevron() },
                    onClick = { showLicenses = true },
                )
            }
        }

        item(key = "settings_ad") {
            Spacer(Modifier.height(16.dp))
            AdBanner(applyNavBarsPadding = false)
        }
    }

    if (showDonate) DonateDialog(onDismiss = { showDonate = false })
    if (showFeedback) FeedbackRatingDialog(onDismiss = { showFeedback = false })
    if (showLicenses) {
        Dialog(onDismissRequest = { showLicenses = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Open-Source Licenses",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Column(
                        modifier =
                            Modifier.fillMaxWidth()
                                .height(260.dp)
                                .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        listOf(
                            "PVLM AV DOWNLOADER" to "Created by Prince Vic Lacson Mayordo · Licensed under GNU GPL-3.0.",
                            "Seal (JunkFood02/Seal)" to "Upstream Android downloader foundation · GNU GPL-3.0.",
                            "yt-dlp" to "Video & audio extraction engine · The Unlicense.",
                            "youtubedl-android" to "Android yt-dlp & FFmpeg wrapper · GNU GPL-3.0.",
                            "Jetpack Compose & AndroidX" to "UI & core Android libraries · Apache License 2.0.",
                            "Room, Koin, Coil, OkHttp, MMKV" to "Database, DI, networking & storage · Apache 2.0 / BSD.",
                            "LRCLIB" to "Public synced lyrics API for built-in music player.",
                        ).forEach { (name, desc) ->
                            Column {
                                Text(
                                    text = name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = desc,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    TextButton(
                        onClick = { showLicenses = false },
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text("Close", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingPill(
    label: String,
    selected: Boolean,
    accentSoft: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg by
        animateColorAsState(
            targetValue =
                if (selected) accentSoft else MaterialTheme.colorScheme.surfaceContainerHigh,
            animationSpec = tween(180, easing = OneUIEasing),
            label = "setPillBg",
        )
    val fg by
        animateColorAsState(
            targetValue =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = tween(180, easing = OneUIEasing),
            label = "setPillFg",
        )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        modifier = modifier.clip(RoundedCornerShape(999.dp)).clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
            Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = fg)
        }
    }
}
