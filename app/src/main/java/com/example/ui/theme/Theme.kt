package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class LumaExtendedColors(
    val cardBorder: Color = GalleryBorder,
    val cardBorderSubtle: Color = GalleryBorderSubtle,
    val inputBackground: Color = GallerySurfaceInput,
    val mutedText: Color = GalleryOnSurfaceMuted,
    val pantonePaper: Color = PantonePaperWhite,
    val pantoneInkPrimary: Color = PantoneInkPrimary,
    val pantoneInkSecondary: Color = PantoneInkSecondary,
    val pantoneDivider: Color = PantoneDivider,
    val channelRed: Color = ChannelRed,
    val channelGreen: Color = ChannelGreen,
    val channelBlue: Color = ChannelBlue,
    val channelBrightness: Color = ChannelBrightness,
    val statusReady: Color = StatusReadyGreen,
    val statusWarning: Color = StatusWarningAmber,
    val statusError: Color = StatusErrorRed,
    val statusNeutral: Color = StatusNeutralGray
)

val LocalLumaExtendedColors = staticCompositionLocalOf { LumaExtendedColors() }

private val LumaDarkColorScheme = darkColorScheme(
    primary = LumaEmerald,
    onPrimary = LumaOnEmerald,
    primaryContainer = LumaEmeraldContainer,
    onPrimaryContainer = LumaEmerald,
    secondary = ChannelBlue,
    onSecondary = GalleryOnBackground,
    secondaryContainer = GallerySurfaceElevated,
    onSecondaryContainer = GalleryOnSurface,
    tertiary = ChannelBrightness,
    onTertiary = PantoneInkPrimary,
    background = GalleryCanvas,
    onBackground = GalleryOnBackground,
    surface = GallerySurface,
    onSurface = GalleryOnSurface,
    surfaceVariant = GallerySurfaceElevated,
    onSurfaceVariant = GalleryOnSurfaceMuted,
    surfaceContainerLow = GallerySurfaceInput,
    surfaceContainer = GallerySurface,
    surfaceContainerHigh = GallerySurfaceElevated,
    outline = GalleryBorder,
    outlineVariant = GalleryBorderSubtle,
    error = StatusErrorRed,
    onError = GalleryOnBackground
)

object LumaSysTheme {
    val extendedColors: LumaExtendedColors
        @Composable
        get() = LocalLumaExtendedColors.current
}

@Composable
fun LumaSysTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalLumaExtendedColors provides LumaExtendedColors()
    ) {
        MaterialTheme(
            colorScheme = LumaDarkColorScheme,
            typography = LumaTypography,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
    LumaSysTheme(content = content)
}
