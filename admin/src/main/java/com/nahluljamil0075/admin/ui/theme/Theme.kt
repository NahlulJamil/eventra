package com.nahluljamil0075.admin.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = EventraBlueLight,
    onPrimary = Color(0xFF06203F),
    primaryContainer = Color(0xFF163E6B),
    onPrimaryContainer = EventraDarkText,
    secondary = EventraBlueLight,
    background = EventraDarkBackground,
    onBackground = EventraDarkText,
    surface = EventraDarkSurface,
    onSurface = EventraDarkText,
    onSurfaceVariant = EventraDarkMuted,
    outline = EventraDarkOutline,
    outlineVariant = EventraDarkOutline
)

private val LightColorScheme = lightColorScheme(
    primary = EventraBlue,
    onPrimary = Color.White,
    primaryContainer = EventraBlueContainer,
    onPrimaryContainer = EventraNavy,
    secondary = EventraNavy,
    onSecondary = Color.White,
    background = EventraBackground,
    onBackground = EventraNavy,
    surface = EventraSurface,
    onSurface = EventraNavy,
    onSurfaceVariant = EventraMuted,
    outline = EventraDivider,
    outlineVariant = EventraDivider
)

@Composable
fun EventraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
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
