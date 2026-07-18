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
    primary = SlatePrimary,
    onPrimary = SlateLightBg,
    primaryContainer = SlateCardDark,
    onPrimaryContainer = SlateTextPrimaryDark,
    secondary = SlateSecondary,
    onSecondary = SlateLightBg,
    background = SlateDarkBg,
    onBackground = SlateTextPrimaryDark,
    surface = SlateCardDark,
    onSurface = SlateTextPrimaryDark,
    surfaceVariant = SlateDarkBg,
    onSurfaceVariant = SlateTextSecondaryDark
)

private val LightColorScheme = lightColorScheme(
    primary = SlatePrimary,
    onPrimary = SlateCardLight,
    primaryContainer = SlatePrimaryContainer,
    onPrimaryContainer = SlateTextPrimaryLight,
    secondary = SlateSecondary,
    onSecondary = SlateCardLight,
    background = SlateLightBg,
    onBackground = SlateTextPrimaryLight,
    surface = SlateCardLight,
    onSurface = SlateTextPrimaryLight,
    surfaceVariant = SlatePrimaryContainer,
    onSurfaceVariant = SlateTextSecondaryLight
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Set false to prioritize our gorgeous custom Mint Slate colors
    content: @Composable () -> Unit,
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
