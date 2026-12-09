package com.jewale.core.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = JewalePrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = JewaleNavySecondary,
    onPrimaryContainer = JewaleCyan,
    secondary = JewaleCyan,
    onSecondary = Color.Black,
    background = JewaleNavyBackground,
    onBackground = JewaleTextPrimary,
    surface = JewaleCardBackground,
    onSurface = JewaleTextPrimary,
    surfaceVariant = JewaleNavySecondary,
    onSurfaceVariant = JewaleTextSecondary,
    error = JewaleDanger,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = JewalePrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3EDFF),
    onPrimaryContainer = JewalePrimaryBlue,
    secondary = JewaleElectricBlue,
    onSecondary = Color.White,
    background = Color(0xFFF3F6FC),
    onBackground = Color(0xFF0F1A2C),
    surface = Color.White,
    onSurface = Color(0xFF0F1A2C),
    surfaceVariant = Color(0xFFE9EEF7),
    onSurfaceVariant = Color(0xFF4A5C78),
    error = JewaleDanger,
    onError = Color.White
)

@Composable
fun JewaleTheme(
    darkTheme: Boolean = true, // Default to Jewale's signature dark navy theme
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.background.toArgb()
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
