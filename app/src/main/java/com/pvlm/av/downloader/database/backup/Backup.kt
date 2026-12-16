package com.pvlm.av.downloader.database.backup

import com.pvlm.av.downloader.database.objects.CommandTemplate
import com.pvlm.av.downloader.database.objects.DownloadedVideoInfo
import com.pvlm.av.downloader.database.objects.OptionShortcut
import kotlinx.serialization.Serializable

@Serializable
data class Backup(
    val templates: List<CommandTemplate>? = null,
    val shortcuts: List<OptionShortcut>? = null,
    val downloadHistory: List<DownloadedVideoInfo>? = null,
)
