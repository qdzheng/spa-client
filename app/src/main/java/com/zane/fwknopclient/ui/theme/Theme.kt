package com.zane.fwknopclient.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val DeepSpaceBlack = Color(0xFF0A0C10)
val DarkGlassBlue = Color(0xFF161B22)
val NeonCyan = Color(0xFF00E5FF)
val ElectricBlue = Color(0xFF2979FF)
val DeepIndigo = Color(0xFF3F51B5)
val PurpleGlow = Color(0xFFD500F9)
val NeonGreen = Color(0xFF00E676)
val NeonRed = Color(0xFFFF1744)

val GrayBorder = Color(0xFF30363D)
val TextPrimaryDark = Color(0xFFF0F6FC)
val TextSecondaryDark = Color(0xFF8B949E)

private val DarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = DeepSpaceBlack,
    secondary = ElectricBlue,
    onSecondary = Color.White,
    tertiary = PurpleGlow,
    background = DeepSpaceBlack,
    surface = DarkGlassBlue,
    onBackground = TextPrimaryDark,
    onSurface = TextPrimaryDark,
    error = NeonRed,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    secondary = DeepIndigo,
    onSecondary = Color.White,
    tertiary = PurpleGlow,
    background = Color(0xFFF5F7FA),
    surface = Color.White,
    onBackground = Color(0xFF1C1E21),
    onSurface = Color(0xFF1C1E21),
    error = Color(0xFFD32F2F),
    onError = Color.White
)

@Composable
fun FwknopClientTheme(
    darkTheme: Boolean = isSystemInDarkTheme() || true, // Always default to Dark Mode for premium aesthetics
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
