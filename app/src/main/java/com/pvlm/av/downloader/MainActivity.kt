package com.pvlm.av.downloader

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import com.pvlm.av.downloader.App.Companion.context
import com.pvlm.av.downloader.ui.common.LocalDarkTheme
import com.pvlm.av.downloader.ui.common.SettingsProvider
import com.pvlm.av.downloader.ui.component.AdManager
import com.pvlm.av.downloader.ui.page.AppEntry
import com.pvlm.av.downloader.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.pvlm.av.downloader.ui.theme.SealTheme
import com.pvlm.av.downloader.util.DownloadUtil
import com.pvlm.av.downloader.util.PreferenceUtil
import com.pvlm.av.downloader.util.PvlmAudioController
import com.pvlm.av.downloader.util.matchUrlFromSharedText
import com.pvlm.av.downloader.util.setLanguage
import kotlinx.coroutines.runBlocking
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.compose.KoinContext

class MainActivity : AppCompatActivity() {
    private val dialogViewModel: DownloadDialogViewModel by viewModel()

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT < 33) {
            runBlocking { setLanguage(PreferenceUtil.getLocaleFromPreference()) }
        }
        enableEdgeToEdge()

        context = this.baseContext
        AdManager.init(this)

        handleIncomingIntent(intent)
        setContent {
            KoinContext {
                val windowSizeClass = calculateWindowSizeClass(this)
                SettingsProvider(windowWidthSizeClass = windowSizeClass.widthSizeClass) {
                    SealTheme(
                        darkTheme = LocalDarkTheme.current.isDarkTheme(),
                        isHighContrastModeEnabled = LocalDarkTheme.current.isHighContrastModeEnabled,
                    ) {
                        AppEntry(dialogViewModel = dialogViewModel)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent) {
        val dataUri = intent.data
        if (
            intent.action == Intent.ACTION_VIEW &&
                dataUri != null &&
                (intent.type?.startsWith("audio/") == true ||
                    dataUri.scheme == "content" ||
                    dataUri.scheme == "file")
        ) {
            PvlmAudioController.playExternalUri(this, dataUri)
            return
        }
        val url = intent.getSharedURL()
        if (url != null) {
            dialogViewModel.postAction(
                DownloadDialogViewModel.Action.FetchFormats(
                    url = url,
                    audioOnly = false,
                    preferences = DownloadUtil.DownloadPreferences.createFromPreferences(),
                )
            )
        }
    }

    private fun Intent.getSharedURL(): String? {
        val intent = this

        return when (intent.action) {
            Intent.ACTION_VIEW -> {
                intent.dataString
            }

            Intent.ACTION_SEND -> {
                intent.getStringExtra(Intent.EXTRA_TEXT)?.let { sharedContent ->
                    intent.removeExtra(Intent.EXTRA_TEXT)
                    matchUrlFromSharedText(sharedContent).also { matchedUrl ->
                        if (sharedUrlCached != matchedUrl) {
                            sharedUrlCached = matchedUrl
                        }
                    }
                }
            }

            else -> {
                null
            }
        }
    }

    companion object {
        private const val TAG = "MainActivity"
        private var sharedUrlCached = ""
    }
}
