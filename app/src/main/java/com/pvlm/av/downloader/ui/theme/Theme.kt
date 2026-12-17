package com.pvlm.av.downloader.ui.theme

import android.os.Build
import android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextDirection
import com.google.android.material.color.MaterialColors
import com.pvlm.av.downloader.ui.common.LocalFixedColorRoles
import com.kyant.monet.LocalTonalPalettes

data class OneUIExtras(
    val glassBackground: Color,
    val glassBorder: Color,
    val switchOff: Color,
    val divider: Color,
    val accentSoft: Color,
    val pressed: Color,
    val success: Color,
)

private val ExtrasLight =
    OneUIExtras(
        glassBackground = Color(0xB8FFFFFF),
        glassBorder = Color(0x80FFFFFF),
        switchOff = Color(0xFFE0E0E0),
        divider = Color(0x0F000000),
        accentSoft = Color(0xFFE3F0FD),
        pressed = Color(0xFFE8E8E8),
        success = Color(0xFF2E7D32),
    )

private val ExtrasDark =
    OneUIExtras(
        glassBackground = Color(0xB81C1C1C),
        glassBorder = Color(0x1FFFFFFF),
        switchOff = Color(0xFF3A3A3A),
        divider = Color(0x14FFFFFF),
        accentSoft = Color(0xFF1A2C3D),
        pressed = Color(0xFF2A2A2A),
        success = Color(0xFFA5D6A7),
    )

val LocalOneUIExtras = staticCompositionLocalOf { ExtrasDark }

private val OneUILightColors =
    lightColorScheme(
        primary = Color(0xFF1B6EF3),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE3F0FD),
        onPrimaryContainer = Color(0xFF0D2B45),
        background = Color(0xFFFFFFFF),
        onBackground = Color(0xFF1C1B1F),
        surface = Color(0xFFF5F5F5),
        onSurface = Color(0xFF1C1B1F),
        onSurfaceVariant = Color(0xFF49454F),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF5F5F5),
        surfaceContainer = Color(0xFFF5F5F5),
        surfaceContainerHigh = Color(0xFFE8E8E8),
        surfaceContainerHighest = Color(0xFFE8E8E8),
        outline = Color(0x0F000000),
        outlineVariant = Color(0x0F000000),
        error = Color(0xFFBA1A1A),
        tertiary = Color(0xFF2E7D32),
    )

private val OneUIDarkColors =
    darkColorScheme(
        primary = Color(0xFF2F80ED),
        onPrimary = Color(0xFF002F4F),
        primaryContainer = Color(0xFF1A2C3D),
        onPrimaryContainer = Color(0xFFD6E8FF),
        background = Color(0xFF000000),
        onBackground = Color(0xFFE6E1E5),
        surface = Color(0xFF1C1C1C),
        onSurface = Color(0xFFE6E1E5),
        onSurfaceVariant = Color(0xFFCAC4D0),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF1C1C1C),
        surfaceContainer = Color(0xFF1C1C1C),
        surfaceContainerHigh = Color(0xFF2A2A2A),
        surfaceContainerHighest = Color(0xFF2A2A2A),
        outline = Color(0x14FFFFFF),
        outlineVariant = Color(0x14FFFFFF),
        error = Color(0xFFFFB4AB),
        tertiary = Color(0xFFA5D6A7),
    )

fun Color.applyOpacity(enabled: Boolean): Color {
    return if (enabled) this else this.copy(alpha = 0.62f)
}

@Composable
@ReadOnlyComposable
fun Color.harmonizeWith(other: Color) =
    Color(MaterialColors.harmonize(this.toArgb(), other.toArgb()))

@Composable
@ReadOnlyComposable
fun Color.harmonizeWithPrimary(): Color =
    this.harmonizeWith(other = MaterialTheme.colorScheme.primary)

@Composable
fun SealTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isHighContrastModeEnabled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current

    LaunchedEffect(darkTheme) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (darkTheme) {
                view.windowInsetsController?.setSystemBarsAppearance(
                    0,
                    APPEARANCE_LIGHT_STATUS_BARS,
                )
            } else {
                view.windowInsetsController?.setSystemBarsAppearance(
                    APPEARANCE_LIGHT_STATUS_BARS,
                    APPEARANCE_LIGHT_STATUS_BARS,
                )
            }
        }
    }

    val accent = PvlmUiPrefs.currentAccent
    val colorScheme =
        (if (darkTheme) OneUIDarkColors else OneUILightColors).copy(
            primary = if (darkTheme) accent.darkColor else accent.lightColor,
            primaryContainer = if (darkTheme) accent.darkSoft else accent.lightSoft,
        )
    val extras =
        (if (darkTheme) ExtrasDark else ExtrasLight).copy(
            accentSoft = if (darkTheme) accent.darkSoft else accent.lightSoft
        )
    val baseDensity = LocalDensity.current
    val scaledDensity =
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * PvlmUiPrefs.fontScale,
        )

    val textStyle =
        LocalTextStyle.current.copy(
            lineBreak = LineBreak.Paragraph,
            textDirection = TextDirection.Content,
        )

    val tonalPalettes = LocalTonalPalettes.current

    CompositionLocalProvider(
        LocalFixedColorRoles provides FixedColorRoles.fromTonalPalettes(tonalPalettes),
        LocalOneUIExtras provides extras,
        LocalDensity provides scaledDensity,
        LocalPvlmLayoutPadding provides PvlmUiPrefs.horizontalPadding,
        LocalTextStyle provides textStyle,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content,
        )
    }
}

@Composable
fun PreviewThemeLight(content: @Composable () -> Unit) {
    SealTheme(darkTheme = false, content = content)
}
