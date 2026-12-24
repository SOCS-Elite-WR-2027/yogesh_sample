package com.chittrack.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val ChitTrackColorScheme = lightColorScheme(
    primary = BluePrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = BlueContainer,
    onPrimaryContainer = OnBlueContainer,
    secondary = BlueLight,
    onSecondary = SurfaceWhite,
    secondaryContainer = BlueContainer,
    onSecondaryContainer = BlueDark,
    background = BackgroundSoft,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = BackgroundSoft,
    onSurfaceVariant = TextSecondary,
    error = PendingRed,
    onError = SurfaceWhite,
    errorContainer = PendingRedBg,
    onErrorContainer = PendingRed,
    outline = CardBorder
)

@Composable
fun ChitTrackTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ChitTrackColorScheme,
        typography = ChitTrackTypography,
        content = content
    )
}
