package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = NordIceBlue,
    secondary = NordMutedBlue,
    tertiary = NordDeepBlue,
    background = NordBackground,
    surface = NordSurface,
    onPrimary = NordBackground,
    onSecondary = NordSnowLight,
    onTertiary = NordSnowLight,
    onBackground = NordSnowLight,
    onSurface = NordSnowMuted,
    surfaceVariant = NordSurfaceLight,
    onSurfaceVariant = NordSnowDark,
    error = NordRed,
    onError = NordSnowLight
)

private val LightColorScheme = lightColorScheme(
    primary = NordDeepBlue,
    secondary = NordMutedBlue,
    tertiary = NordIceBlue,
    background = NordSnowLight,
    surface = NordSnowMuted,
    onPrimary = NordSnowLight,
    onSecondary = NordBackground,
    onTertiary = NordBackground,
    onBackground = NordBackground,
    onSurface = NordBackground,
    surfaceVariant = NordSnowDark,
    onSurfaceVariant = NordMuted,
    error = NordRed,
    onError = NordSnowLight
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Keep dynamicColor option, but default to our robust premium theme
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
