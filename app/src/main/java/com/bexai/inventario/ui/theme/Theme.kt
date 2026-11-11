package com.bexai.inventario.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = BexPrimary,
    onPrimary = BexOnPrimary,
    primaryContainer = BexPrimaryContainer,
    onPrimaryContainer = BexOnPrimaryContainer,
    secondary = BexSecondary,
    onSecondary = BexOnSecondary,
    background = BexBackground,
    onBackground = BexOnBackground,
    surface = BexSurface,
    onSurface = BexOnSurface,
    error = BexError,
    onError = BexOnError
)

private val DarkColorScheme = darkColorScheme(
    primary = BexPrimaryContainer,
    onPrimary = BexOnPrimaryContainer,
    secondary = BexSecondary,
    background = BexOnBackground,
    surface = BexOnBackground,
    onBackground = BexBackground,
    onSurface = BexBackground
)

@Composable
fun BexAITheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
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
        typography = BexTypography,
        content = content
    )
}
