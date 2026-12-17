package com.pvlm.av.downloader.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationCompat
import com.pvlm.av.downloader.BuildConfig
import com.pvlm.av.downloader.R
import com.tencent.mmkv.MMKV
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class RemoteAppConfig(
    val appName: String = "PVLM AV DOWNLOADER",
    val packageName: String = BuildConfig.APPLICATION_ID,
    val adsEnabled: Boolean = true,
    val admobAppId: String = "",
    val bannerAdUnitId: String = "",
    val interstitialAdUnitId: String = "",
    val rewardedAdUnitId: String = "",
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val updateUrl: String = "",
    val forceUpdate: Boolean = false,
    val hidePopup: Boolean = false,
    val stopUpdate: Boolean = false,
    val updateNotes: String = "",
)

object RemoteConfigManager {
    private const val SUPABASE_URL = "https://mwbzlmlgwxdrjbfjfguq.supabase.co"
    private const val SUPABASE_KEY = "sb_publishable_s70OdQer2bKBHq4CbOCNHQ_pv7SfbcF"
    private const val KEY_CACHED_JSON = "pvlm_remote_config_json"
    private const val KEY_DISMISSED_VER = "pvlm_dismissed_update_ver"
    private const val KEY_NOTIFIED_VER = "pvlm_notified_update_ver"

    private val kv by lazy { MMKV.defaultMMKV() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    var config by mutableStateOf(loadCached())
        private set

    var showUpdatePopup by mutableStateOf(false)
        private set

    private fun loadCached(): RemoteAppConfig {
        val raw = kv.decodeString(KEY_CACHED_JSON, "") ?: ""
        if (raw.isBlank()) return RemoteAppConfig()
        return runCatching { parseJson(JSONObject(raw)) }.getOrDefault(RemoteAppConfig())
    }

    private fun parseJson(o: JSONObject): RemoteAppConfig =
        RemoteAppConfig(
            appName = o.optString("app_name", "PVLM AV DOWNLOADER"),
            packageName = o.optString("package_name", BuildConfig.APPLICATION_ID),
            adsEnabled = o.optBoolean("ads_enabled", true),
            admobAppId = o.optString("admob_app_id", ""),
            bannerAdUnitId = o.optString("banner_ad_unit_id", ""),
            interstitialAdUnitId = o.optString("interstitial_ad_unit_id", ""),
            rewardedAdUnitId = o.optString("rewarded_ad_unit_id", ""),
            latestVersionCode = o.optInt("latest_version_code", 0),
            latestVersionName = o.optString("latest_version_name", ""),
            updateUrl = o.optString("update_url", ""),
            forceUpdate = o.optBoolean("force_update", false),
            hidePopup = o.optBoolean("hide_popup", false),
            stopUpdate = o.optBoolean("stop_update", false),
            updateNotes = o.optString("update_notes", ""),
        )

    private fun fetchForPackage(pkg: String): JSONObject? {
        val endpoint = "$SUPABASE_URL/rest/v1/app_configs?package_name=eq.$pkg&select=*"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("apikey", SUPABASE_KEY)
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONArray(body)
                if (arr.length() > 0) arr.getJSONObject(0) else null
            } else null
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    fun fetchAsync(context: Context, manual: Boolean = false, onResult: ((String?) -> Unit)? = null) {
        scope.launch {
            val pkg = context.packageName
            val basePkg = pkg.removeSuffix(".debug").removeSuffix(".preview")
            val obj = fetchForPackage(pkg) ?: if (basePkg != pkg) fetchForPackage(basePkg) else null
            if (obj != null) {
                kv.encode(KEY_CACHED_JSON, obj.toString())
                val parsed = parseJson(obj)
                withContext(Dispatchers.Main) {
                    config = parsed
                    evaluateUpdate(context, parsed, manual)
                    if (manual) {
                        val hasUpd = !parsed.stopUpdate &&
                            parsed.latestVersionCode > BuildConfig.VERSION_CODE &&
                            parsed.updateUrl.isNotBlank()
                        onResult?.invoke(
                            if (hasUpd) "Update available: v${parsed.latestVersionName}"
                            else "You are on the latest version"
                        )
                    }
                }
            } else if (manual) {
                withContext(Dispatchers.Main) {
                    onResult?.invoke("No update found")
                }
            }
        }
    }

    private fun evaluateUpdate(context: Context, cfg: RemoteAppConfig, manual: Boolean) {
        if (cfg.stopUpdate) {
            showUpdatePopup = false
            return
        }
        val hasUpdate =
            cfg.latestVersionCode > BuildConfig.VERSION_CODE && cfg.updateUrl.isNotBlank()
        if (!hasUpdate) {
            showUpdatePopup = false
            return
        }

        // One-time local notification per new latest_version_code
        val lastNotified = kv.decodeInt(KEY_NOTIFIED_VER, 0)
        if (cfg.latestVersionCode > lastNotified) {
            kv.encode(KEY_NOTIFIED_VER, cfg.latestVersionCode)
            postUpdateNotification(context, cfg.latestVersionName)
        }

        val dismissedVer = kv.decodeInt(KEY_DISMISSED_VER, 0)
        val shouldShow =
            manual || ((!cfg.hidePopup || cfg.forceUpdate) && (cfg.forceUpdate || dismissedVer < cfg.latestVersionCode))
        if (shouldShow) {
            showUpdatePopup = true
        }
    }

    fun dismissForCurrentVersion() {
        if (config.forceUpdate) return
        kv.encode(KEY_DISMISSED_VER, config.latestVersionCode)
        showUpdatePopup = false
    }

    private fun postUpdateNotification(context: Context, versionName: String) {
        try {
            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelId = "pvlm_updates"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.createNotificationChannel(
                    NotificationChannel(channelId, "App Updates", NotificationManager.IMPORTANCE_DEFAULT)
                )
            }
            val n =
                NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.drawable.ic_stat_seal)
                    .setContentTitle("Update Available • v$versionName")
                    .setContentText("Tap to update PVLM AV DOWNLOADER")
                    .setAutoCancel(true)
                    .build()
            manager.notify(9901, n)
        } catch (_: Exception) {}
    }
}

@Composable
fun RemoteUpdateDialog() {
    val cfg = RemoteConfigManager.config
    if (!RemoteConfigManager.showUpdatePopup || cfg.stopUpdate) return
    val context = LocalContext.current

    Dialog(
        onDismissRequest = {
            if (!cfg.forceUpdate) RemoteConfigManager.dismissForCurrentVersion()
        },
        properties =
            DialogProperties(
                dismissOnBackPress = !cfg.forceUpdate,
                dismissOnClickOutside = !cfg.forceUpdate,
            ),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Update Available",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Version ${cfg.latestVersionName}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (cfg.updateNotes.isNotBlank()) {
                    Text(
                        text = cfg.updateNotes,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!cfg.forceUpdate) {
                        TextButton(
                            onClick = { RemoteConfigManager.dismissForCurrentVersion() },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Update Later", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(cfg.updateUrl))
                                )
                            }
                            if (!cfg.forceUpdate) RemoteConfigManager.dismissForCurrentVersion()
                        },
                        shape = CircleShape,
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Update Now", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
