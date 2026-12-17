package com.pvlm.av.downloader.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tencent.mmkv.MMKV

data class AccentPreset(
    val name: String,
    val darkColor: Color,
    val lightColor: Color,
    val darkSoft: Color,
    val lightSoft: Color,
)

val PvlmAccentPresets =
    listOf(
        AccentPreset("Cobalt", Color(0xFF2F80ED), Color(0xFF1B6EF3), Color(0xFF1A2C3D), Color(0xFFE3F0FD)),
        AccentPreset("Emerald", Color(0xFF10B981), Color(0xFF059669), Color(0xFF112E26), Color(0xFFD1FAE5)),
        AccentPreset("Violet", Color(0xFF8B5CF6), Color(0xFF7C3AED), Color(0xFF271E42), Color(0xFFEDE9FE)),
        AccentPreset("Rose", Color(0xFFF43F5E), Color(0xFFE11D48), Color(0xFF3A1822), Color(0xFFFFE4E6)),
        AccentPreset("Amber", Color(0xFFF59E0B), Color(0xFFD97706), Color(0xFF382912), Color(0xFFFEF3C7)),
        AccentPreset("Cyan", Color(0xFF06B6D4), Color(0xFF0891B2), Color(0xFF102E36), Color(0xFFCFFAFE)),
    )

object PvlmUiPrefs {
    private val kv by lazy { MMKV.defaultMMKV() }
    private const val KEY_ACCENT = "pvlm_accent_idx"
    private const val KEY_FONT_SCALE = "pvlm_font_scale"
    private const val KEY_LAYOUT_SIZE = "pvlm_layout_size" // 0 = Compact, 1 = Standard, 2 = Comfortable
    private const val KEY_DEFAULT_AUDIO = "pvlm_default_audio"
    private const val KEY_LAST_YT_URL = "pvlm_last_yt_url"

    var accentIndex by mutableIntStateOf(kv.decodeInt(KEY_ACCENT, 0).coerceIn(0, PvlmAccentPresets.lastIndex))
        private set

    var fontScale by mutableFloatStateOf(kv.decodeFloat(KEY_FONT_SCALE, 1.0f).coerceIn(0.85f, 1.2f))
        private set

    var layoutSize by mutableIntStateOf(kv.decodeInt(KEY_LAYOUT_SIZE, 1).coerceIn(0, 2))
        private set

    var defaultAudioOnly by mutableStateOf(kv.decodeBool(KEY_DEFAULT_AUDIO, false))
        private set

    var lastYouTubeUrl by mutableStateOf(kv.decodeString(KEY_LAST_YT_URL, "https://m.youtube.com") ?: "https://m.youtube.com")
        private set

    fun updateAccent(index: Int) {
        val safe = index.coerceIn(0, PvlmAccentPresets.lastIndex)
        accentIndex = safe
        kv.encode(KEY_ACCENT, safe)
    }

    fun updateFontScale(scale: Float) {
        val safe = scale.coerceIn(0.85f, 1.2f)
        fontScale = safe
        kv.encode(KEY_FONT_SCALE, safe)
    }

    fun updateLayoutSize(size: Int) {
        val safe = size.coerceIn(0, 2)
        layoutSize = safe
        kv.encode(KEY_LAYOUT_SIZE, safe)
    }

    fun updateDefaultAudioOnly(audioOnly: Boolean) {
        defaultAudioOnly = audioOnly
        kv.encode(KEY_DEFAULT_AUDIO, audioOnly)
    }

    fun updateLastYouTubeUrl(url: String) {
        if (url.startsWith("http")) {
            lastYouTubeUrl = url
            kv.encode(KEY_LAST_YT_URL, url)
        }
    }

    val currentAccent: AccentPreset
        get() = PvlmAccentPresets[accentIndex]

    val horizontalPadding: Dp
        get() = when (layoutSize) {
            0 -> 14.dp
            2 -> 24.dp
            else -> 18.dp
        }

    val cardPadding: Dp
        get() = when (layoutSize) {
            0 -> 12.dp
            2 -> 20.dp
            else -> 16.dp
        }

    val itemSpacing: Dp
        get() = when (layoutSize) {
            0 -> 10.dp
            2 -> 18.dp
            else -> 14.dp
        }
}

val LocalPvlmLayoutPadding = compositionLocalOf { 18.dp }
