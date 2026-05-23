package com.omni.llmdashboard.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary             = Ink,
    onPrimary           = Paper,
    primaryContainer    = Paper2,
    onPrimaryContainer  = Ink,
    secondary           = Ink3,
    onSecondary         = Paper,
    secondaryContainer  = Rule,
    onSecondaryContainer = Ink2,
    tertiary            = GptHigh,
    onTertiary          = SurfaceWhite,
    background          = Paper,
    onBackground        = Ink,
    surface             = SurfaceWhite,
    onSurface           = Ink,
    surfaceVariant      = Paper2,
    onSurfaceVariant    = Ink3,
    outline             = Rule,
    outlineVariant      = Rule2,
    error               = StatusRed,
    onError             = SurfaceWhite,
    errorContainer      = StatusRedLight,
    onErrorContainer    = StatusRed,
    inverseSurface      = Ink,
    inverseOnSurface    = Paper,
    scrim               = Ink.copy(alpha = 0.32f)
)

@Composable
fun OmniLLMTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Paper.toArgb()
            window.navigationBarColor = Paper.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = true
                isAppearanceLightNavigationBars = true
            }
        }
    }

    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = OmniTypography,
        content = content
    )
}
