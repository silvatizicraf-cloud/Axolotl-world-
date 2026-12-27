package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AxolotlColorScheme = darkColorScheme(
    primary = AxoPink,
    onPrimary = Color(0xFF3E0A26),
    primaryContainer = PanelHeaderTop,
    onPrimaryContainer = AxoText,
    secondary = AxoCyan,
    onSecondary = Color(0xFF072336),
    secondaryContainer = Color(0xFF1E3A5F),
    onSecondaryContainer = AxoCyan,
    tertiary = AxoGold,
    onTertiary = Color(0xFF332000),
    background = OceanBgDeep,
    onBackground = AxoText,
    surface = PanelDark,
    onSurface = AxoText,
    surfaceVariant = PanelCardBg,
    onSurfaceVariant = AxoTextMuted,
    outline = PanelBorderSoft,
    error = AxoRed,
    onError = Color.White,
)

@Composable
fun AxolotlWorldTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = AxolotlColorScheme,
        typography = Typography,
        content = content
    )
}
