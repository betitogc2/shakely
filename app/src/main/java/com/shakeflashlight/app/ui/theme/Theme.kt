package com.shakeflashlight.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val DarkBackground = Color(0xFF0F1115)
val DarkSurface = Color(0xFF171B24)
val DarkSurfaceVariant = Color(0xFF222836)
val AmberGlow = Color(0xFFF59E0B)
val AmberBright = Color(0xFFFBBF24)
val EmeraldActive = Color(0xFF22C55E)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val ErrorCoral = Color(0xFFEF4444)

private val ShakeFlashlightColorScheme = darkColorScheme(
    primary = AmberGlow,
    onPrimary = Color(0xFF1A1200),
    primaryContainer = Color(0xFF3B2804),
    onPrimaryContainer = AmberBright,
    secondary = EmeraldActive,
    onSecondary = Color(0xFF032210),
    background = DarkBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    error = ErrorCoral,
    onError = Color.White
)

@Composable
fun ShakeFlashlightTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ShakeFlashlightColorScheme,
        content = content
    )
}
