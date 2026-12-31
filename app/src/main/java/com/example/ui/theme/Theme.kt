package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val DarkColorScheme = darkColorScheme(
    primary = StoreDarkBluePrimary,
    onPrimary = StoreInk,
    primaryContainer = StoreBlueDark,
    onPrimaryContainer = Color.White,
    secondary = StoreGold,
    onSecondary = StoreInk,
    tertiary = EthioGreen,
    onTertiary = Color.White,
    background = StoreDarkBg,
    onBackground = StoreDarkOnBg,
    surface = StoreDarkSurface,
    onSurface = StoreDarkOnBg,
    surfaceVariant = StoreDarkSurfaceAlt,
    onSurfaceVariant = Color(0xFFB7C4E8),
    outline = Color(0xFF2D4178),
    error = Color(0xFFFF6B6B),
    onError = StoreInk
)

private val LightColorScheme = lightColorScheme(
    primary = StoreBlue,
    onPrimary = Color.White,
    primaryContainer = StoreBlueLight,
    onPrimaryContainer = StoreInk,
    secondary = StoreGold,
    onSecondary = StoreInk,
    secondaryContainer = Color(0xFFFFF6CC),
    onSecondaryContainer = StoreInk,
    tertiary = EthioGreen,
    onTertiary = Color.White,
    background = StoreIce,
    onBackground = StoreInk,
    surface = Color.White,
    onSurface = StoreInk,
    surfaceVariant = StoreSurfaceAlt,
    onSurfaceVariant = StoreMuted,
    outline = StoreBorder,
    error = EthioRed,
    onError = Color.White
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun VistamaindoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
