package com.spacemishka.app.shutterlover.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView

private val ObsidianColorScheme = darkColorScheme(
    primary = AccentOrange,
    onPrimary = ObsidianBlack,
    primaryContainer = CardGrey,
    onPrimaryContainer = SoftIvory,
    secondary = MutedSlate,
    onSecondary = BrightWhite,
    background = ObsidianBlack,
    onBackground = SoftIvory,
    surface = CardGrey,
    onSurface = SoftIvory,
    surfaceVariant = CardGrey,
    onSurfaceVariant = MutedSlate,
    error = StatusRed,
    onError = BrightWhite
)

@Composable
fun ShutterLoverTheme(
    content: @Composable () -> Unit
) {
    val colorScheme = ObsidianColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}