package com.omni.llmdashboard.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import com.google.accompanist.systemuicontroller.rememberSystemUiController

private val OmniDarkColorScheme = darkColorScheme(
    primary          = AccentPrimary,
    onPrimary        = Color.White,
    primaryContainer = AccentGlow,
    secondary        = AccentSecondary,
    onSecondary      = BackgroundDeep,
    background       = BackgroundDeep,
    onBackground     = TextPrimary,
    surface          = BackgroundSurface,
    onSurface        = TextPrimary,
    surfaceVariant   = BackgroundCard,
    onSurfaceVariant = TextSecondary,
    error            = StatusError,
    onError          = Color.White,
    outline          = BorderSubtle,
    outlineVariant   = BorderAccent,
)

@Composable
fun OmniTheme(content: @Composable () -> Unit) {
    val systemUiController = rememberSystemUiController()

    SideEffect {
        systemUiController.setSystemBarsColor(
            color = BackgroundDeep,
            darkIcons = false
        )
    }

    MaterialTheme(
        colorScheme = OmniDarkColorScheme,
        typography  = AppTypography,
        content     = content
    )
}
