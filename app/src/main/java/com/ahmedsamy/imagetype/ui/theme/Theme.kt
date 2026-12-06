package com.ahmedsamy.imagetype.ui.theme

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

private val LightColorScheme = lightColorScheme(
    primary = Blue40,
    onPrimary = Neutral99,
    primaryContainer = Blue90,
    onPrimaryContainer = Blue10,
    secondary = Neutral40,
    onSecondary = Neutral99,
    secondaryContainer = Neutral95,
    onSecondaryContainer = Neutral10,
    tertiary = AccentTeal,
    onTertiary = Neutral99,
    tertiaryContainer = Color(0xFFB2DFDB),
    onTertiaryContainer = Neutral10,
    background = Neutral99,
    onBackground = Neutral10,
    surface = Neutral99,
    onSurface = Neutral10,
    surfaceVariant = Neutral95,
    onSurfaceVariant = Neutral40,
    error = ErrorRed,
    onError = Neutral99,
    errorContainer = ErrorRedContainer,
    onErrorContainer = Neutral10,
    outline = Neutral80,
    outlineVariant = Neutral90,
    scrim = Neutral10,
)

private val DarkColorScheme = darkColorScheme(
    primary = Blue80,
    onPrimary = Blue20,
    primaryContainer = Blue30,
    onPrimaryContainer = Blue90,
    secondary = Neutral80,
    onSecondary = Neutral20,
    secondaryContainer = Neutral30,
    onSecondaryContainer = Neutral90,
    tertiary = Color(0xFF80CBC4),
    onTertiary = Neutral20,
    tertiaryContainer = AccentTeal,
    onTertiaryContainer = Neutral90,
    background = Neutral10,
    onBackground = Neutral90,
    surface = Neutral10,
    onSurface = Neutral90,
    surfaceVariant = Neutral30,
    onSurfaceVariant = Neutral80,
    error = Color(0xFFFFB4AB),
    onError = Neutral20,
    errorContainer = ErrorRed,
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Neutral40,
    outlineVariant = Neutral30,
    scrim = Neutral10,
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> DarkColorScheme
            else -> LightColorScheme
        }

    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
