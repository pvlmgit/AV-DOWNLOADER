package com.junkfood.seal.ui.theme

import android.os.Build
import android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextDirection
import com.google.android.material.color.MaterialColors
import com.junkfood.seal.ui.common.LocalFixedColorRoles
import com.kyant.monet.LocalTonalPalettes
import com.kyant.monet.dynamicColorScheme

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

    val colorScheme =
        dynamicColorScheme(!darkTheme).run {
            if (darkTheme) {
                copy(
                    background = Color(0xFF09090B),
                    surface = Color(0xFF111114),
                    surfaceContainerLowest = Color(0xFF09090B),
                    surfaceContainerLow = Color(0xFF111114),
                    surfaceContainer = Color(0xFF18181C),
                    surfaceContainerHigh = Color(0xFF202026),
                    surfaceContainerHighest = Color(0xFF27272F),
                    primary = Color(0xFF3B82F6),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFF1E3A8A),
                    onPrimaryContainer = Color(0xFFDBEAFE),
                    onBackground = Color(0xFFF4F4F5),
                    onSurface = Color(0xFFF4F4F5),
                    onSurfaceVariant = Color(0xFFA1A1AA),
                    outline = Color(0x17FFFFFF),
                    outlineVariant = Color(0x2EFFFFFF),
                    error = Color(0xFFEF4444),
                )
            } else {
                copy(
                    background = Color(0xFFF4F4F6),
                    surface = Color(0xFFFFFFFF),
                    surfaceContainerLowest = Color(0xFFFFFFFF),
                    surfaceContainerLow = Color(0xFFFFFFFF),
                    surfaceContainer = Color(0xFFF1F2F6),
                    surfaceContainerHigh = Color(0xFFE7E9F0),
                    surfaceContainerHighest = Color(0xFFDCDFE8),
                    primary = Color(0xFF2563EB),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFDBEAFE),
                    onPrimaryContainer = Color(0xFF1E3A8A),
                    onBackground = Color(0xFF09090B),
                    onSurface = Color(0xFF09090B),
                    onSurfaceVariant = Color(0xFF52525B),
                    outline = Color(0x1A09090B),
                    outlineVariant = Color(0x3309090B),
                    error = Color(0xFFDC2626),
                )
            }
        }

    val textStyle =
        LocalTextStyle.current.copy(
            lineBreak = LineBreak.Paragraph,
            textDirection = TextDirection.Content,
        )

    val tonalPalettes = LocalTonalPalettes.current

    CompositionLocalProvider(
        LocalFixedColorRoles provides FixedColorRoles.fromTonalPalettes(tonalPalettes),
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
@Deprecated("Use SealTheme instead", replaceWith = ReplaceWith("SealTheme(content)"))
fun PreviewThemeLight(content: @Composable () -> Unit) {
    SealTheme(darkTheme = false, content = content)
}
