package com.pvlm.av.downloader.ui.component

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.pvlm.av.downloader.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pvlm.av.downloader.BuildConfig
import com.pvlm.av.downloader.ui.theme.LocalOneUIExtras
import com.pvlm.av.downloader.util.RemoteConfigManager
import com.pvlm.av.downloader.util.makeToast
import com.tencent.mmkv.MMKV
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val AD_BLOCKER_DNS_KEYWORDS =
    listOf("adguard", "nextdns", "controld", "mullvad", "pihole", "dnsforge", "rethinkdns", "blokada", "dns.ad")

private suspend fun isDnsAdBlockerActive(context: Context): Boolean =
    withContext(Dispatchers.IO) {
        if (!RemoteConfigManager.config.adsEnabled) return@withContext false
        try {
            val mode = Settings.Global.getString(context.contentResolver, "private_dns_mode") ?: ""
            val host =
                Settings.Global.getString(context.contentResolver, "private_dns_specifier")
                    ?.lowercase() ?: ""
            if (mode == "hostname" && AD_BLOCKER_DNS_KEYWORDS.any { host.contains(it) }) {
                return@withContext true
            }
            val addr = InetAddress.getByName("googleads.g.doubleclick.net").hostAddress ?: ""
            if (addr == "0.0.0.0" || addr == "127.0.0.1" || addr == "::" || addr == "::1") {
                return@withContext true
            }
        } catch (_: Exception) {}
        false
    }

/** Non-dismissible DNS Ad-Blocker guard when ads_enabled == true */
@Composable
fun DnsBlockerGuard() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var blocked by remember { mutableStateOf(false) }

    fun checkNow() {
        scope.launch { blocked = isDnsAdBlockerActive(context) }
    }

    LaunchedEffect(RemoteConfigManager.config.adsEnabled) { checkNow() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) checkNow()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!blocked) return

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier =
                        Modifier.size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Text(
                    text = "Private DNS / Ad-Blocker Detected",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text =
                        "Please disable your Private DNS or ad-blocker to continue using PVLM AV DOWNLOADER. Light ads keep this app free and help the developer maintain updates.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                        }
                    },
                    shape = CircleShape,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                        ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open DNS Settings", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = { checkNow() },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "I've Disabled It · Re-check",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/** First-time onboarding intro (shown once on first launch) */
@Composable
fun FirstTimeIntroGate(content: @Composable () -> Unit) {
    val kv = remember { MMKV.defaultMMKV() }
    var seen by remember { mutableStateOf(kv.decodeBool("pvlm_intro_seen", false)) }

    if (seen) {
        content()
        return
    }

    val extras = LocalOneUIExtras.current
    Box(
        modifier =
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "WELCOME TO",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "PVLM AV DOWNLOADER",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "by Prince Vic Lacson Mayordo",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OneUIGroupCard {
                OneUIRow(
                    title = "Fast Video, Audio & Playlists",
                    subtitle = "Save MP4, MP3, or scan full playlists with quality control",
                    icon = {
                        Icon(
                            Icons.Outlined.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    trailing = {},
                )
                OneUIRow(
                    title = "Ad-Free YouTube Browser",
                    subtitle = "Browse & play YouTube ad-free with 1-tap Save & Quick Download",
                    icon = {
                        Icon(
                            Icons.Outlined.PlayCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    trailing = {},
                )
                OneUIRow(
                    title = "Built-in Music Player",
                    subtitle = "Play downloaded audio instantly inside Files without leaving the app",
                    icon = {
                        Icon(
                            Icons.Outlined.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    isLast = true,
                    trailing = {},
                )
            }

            Button(
                onClick = {
                    kv.encode("pvlm_intro_seen", true)
                    seen = true
                },
                shape = CircleShape,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                    ),
                contentPadding = PaddingValues(vertical = 16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Get Started", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Feedback + Star Rating Dialog (manual from Settings + occasional prompt) */
@Composable
fun FeedbackRatingDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var stars by remember { mutableIntStateOf(5) }
    var note by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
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
                    text = "Rate & Feedback",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Enjoying PVLM AV DOWNLOADER? Rate us or send suggestions to help improve the app.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    (1..5).forEach { i ->
                        Icon(
                            imageVector = if (i <= stars) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "$i stars",
                            tint = if (i <= stars) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier =
                                Modifier.size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { stars = i }
                                    .padding(3.dp),
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = { Text("Write feedback or feature request…", fontSize = 13.sp) },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors =
                        OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://github.com/pvlmgit/AV-DOWNLOADER"),
                                    )
                                )
                            }
                            onDismiss()
                        },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Star GitHub", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Button(
                        enabled = !sending,
                        onClick = {
                            sending = true
                            scope.launch(Dispatchers.IO) {
                                val ok =
                                    runCatching {
                                        val conn =
                                            (URL(
                                                    "https://mwbzlmlgwxdrjbfjfguq.supabase.co/rest/v1/app_feedback"
                                                )
                                                    .openConnection() as HttpURLConnection)
                                                .apply {
                                                    requestMethod = "POST"
                                                    doOutput = true
                                                    connectTimeout = 10_000
                                                    readTimeout = 10_000
                                                    setRequestProperty(
                                                        "apikey",
                                                        "sb_publishable_s70OdQer2bKBHq4CbOCNHQ_pv7SfbcF",
                                                    )
                                                    setRequestProperty("Accept", "application/json")
                                                    setRequestProperty(
                                                        "Content-Type",
                                                        "application/json",
                                                    )
                                                    setRequestProperty("Prefer", "return=minimal")
                                                }
                                        val deviceName =
                                            runCatching {
                                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N_MR1) {
                                                        Settings.Global.getString(
                                                            context.contentResolver,
                                                            Settings.Global.DEVICE_NAME,
                                                        )
                                                    } else null
                                                }.getOrNull()
                                                ?.takeIf { it.isNotBlank() }
                                                ?: runCatching {
                                                    Settings.Secure.getString(
                                                        context.contentResolver,
                                                        "bluetooth_name",
                                                    )
                                                }.getOrNull()
                                                    ?.takeIf { it.isNotBlank() }
                                                ?: "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}"
                                        val publicIp =
                                            runCatching {
                                                val ipConn =
                                                    (URL("https://api.ipify.org").openConnection()
                                                            as HttpURLConnection)
                                                        .apply {
                                                            connectTimeout = 3_000
                                                            readTimeout = 3_000
                                                        }
                                                ipConn.inputStream
                                                    .bufferedReader()
                                                    .use { it.readText().trim() }
                                                    .also { ipConn.disconnect() }
                                            }.getOrDefault("")
                                        val payload =
                                            JSONObject().apply {
                                                put("app_name", "PVLM AV DOWNLOADER")
                                                put("package_name", context.packageName)
                                                put("rating", stars)
                                                put("message", note.ifBlank { "Rated $stars/5 stars" })
                                                put("app_version", BuildConfig.VERSION_NAME)
                                                put("device_model", android.os.Build.MODEL)
                                                put("device_name", deviceName)
                                                put("ip_address", publicIp)
                                            }
                                        conn.outputStream.use {
                                            it.write(payload.toString().toByteArray(Charsets.UTF_8))
                                        }
                                        val code = conn.responseCode
                                        conn.disconnect()
                                        code in 200..299
                                    }.getOrDefault(false)
                                withContext(Dispatchers.Main) {
                                    sending = false
                                    context.makeToast(
                                        if (ok) "Thank you! Feedback saved."
                                        else "Could not send feedback right now."
                                    )
                                    onDismiss()
                                }
                            }
                        },
                        shape = CircleShape,
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            if (sending) "Sending…" else "Send",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text("Later", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Donate / Buy Me a Coffee modal with real GCash, PayPal, and RCBC QR codes */
@Composable
fun DonateDialog(onDismiss: () -> Unit) {
    val extras = LocalOneUIExtras.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = GCash, 1 = PayPal, 2 = RCBC
    var showFullscreenQr by remember { mutableStateOf(false) }
    val tabs =
        listOf(
            "GCash" to R.drawable.qr_gcash,
            "PayPal" to R.drawable.qr_paypal,
            "RCBC" to R.drawable.qr_rcbc,
        )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier =
                        Modifier.size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(extras.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.Coffee,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Text(
                    text = "Buy Me a Coffee",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "If you find this helpful, you can buy me a coffee! Select a QR code below to scan.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // GCash | PayPal | RCBC Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tabs.forEachIndexed { idx, (label, _) ->
                        val selected = selectedTab == idx
                        Surface(
                            shape = CircleShape,
                            color =
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier =
                                Modifier.weight(1f)
                                    .clip(CircleShape)
                                    .clickable { selectedTab = idx },
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color =
                                        if (selected) Color.White
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Tall scan-safe QR frame sized for portrait QR cards (tap for fullscreen)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    modifier =
                        Modifier.fillMaxWidth()
                            .height(380.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { showFullscreenQr = true },
                ) {
                    Image(
                        painter = painterResource(id = tabs[selectedTab].second),
                        contentDescription = "${tabs[selectedTab].first} QR Code",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(4.dp),
                    )
                }

                Text(
                    text = "${tabs[selectedTab].first} · Tap QR for fullscreen",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { showFullscreenQr = true },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            Icons.Outlined.Fullscreen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Fullscreen",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Button(
                        onClick = onDismiss,
                        shape = CircleShape,
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Close", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showFullscreenQr) {
        Dialog(
            onDismissRequest = { showFullscreenQr = false },
            properties =
                DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false,
                ),
        ) {
            Box(
                modifier =
                    Modifier.fillMaxSize()
                        .background(Color.White)
                        .clickable { showFullscreenQr = false }
                        .statusBarsPadding(),
            ) {
                Image(
                    painter = painterResource(id = tabs[selectedTab].second),
                    contentDescription = "${tabs[selectedTab].first} QR Fullscreen",
                    contentScale = ContentScale.Fit,
                    modifier =
                        Modifier.fillMaxSize()
                            .padding(top = 48.dp, bottom = 36.dp, start = 4.dp, end = 4.dp),
                )
                Text(
                    text = "${tabs[selectedTab].first} · Tap anywhere to close",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF333333),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp),
                )
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFF0F0F0),
                    modifier =
                        Modifier.align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 12.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { showFullscreenQr = false },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Close fullscreen",
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}
