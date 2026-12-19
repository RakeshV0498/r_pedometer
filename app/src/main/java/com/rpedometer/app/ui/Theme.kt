package com.rpedometer.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Calm, low-contrast palette: one green brand colour, flat metric colours, gentle same-hue gradients.
val Emerald = Color(0xFF12A37A)
val Cyan = Color(0xFF2F86E8)
val Gold = Color(0xFFE0A100)
val Flame = Color(0xFFF06A2E)
val Violet = Color(0xFF7C5CE0)
val Rose = Color(0xFFE8506E)
val Ink = Color(0xFF0E1416)

val HeroTop = Color(0xFF14755F)
val HeroBottom = Color(0xFF0F5C4A)

val AccentBrush = Brush.linearGradient(listOf(Color(0xFF34D3A3), Color(0xFF22C092)))
val GoldBrush = Brush.linearGradient(listOf(Color(0xFFF5BC45), Color(0xFFEBA52B)))
val FlameBrush = Brush.linearGradient(listOf(Color(0xFFF2784A), Color(0xFFE9633A)))
val VioletBrush = Brush.linearGradient(listOf(Color(0xFF8A6DEB), Color(0xFF7657DB)))
val OceanBrush = Brush.linearGradient(listOf(Color(0xFF4F93F5), Color(0xFF3D7FE2)))
val MintBrush = Brush.linearGradient(listOf(Color(0xFF1AAB7F), Color(0xFF12926C)))

@Composable
fun isDarkTheme(mode: Int) = mode == 2 || (mode == 0 && isSystemInDarkTheme())

@Composable
fun StepTheme(themeMode: Int, content: @Composable () -> Unit) {
    val scheme = if (isDarkTheme(themeMode)) {
        darkColorScheme(
            primary = Color(0xFF34D3A3), onPrimary = Ink,
            background = Color(0xFF101618), surface = Color(0xFF1D2629), onSurface = Color(0xFFF2F6F5),
            surfaceVariant = Color(0xFF2C373B), onSurfaceVariant = Color(0xFFB4C2C3),
            primaryContainer = Color(0xFF123B31), error = Rose,
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF0F9D75), onPrimary = Color.White,
            background = Color(0xFFF4F7F6), surface = Color.White, onSurface = Color(0xFF111B19),
            surfaceVariant = Color(0xFFE7EEEC), onSurfaceVariant = Color(0xFF5B6D6A),
            primaryContainer = Color(0xFFD3F3E8), error = Rose,
        )
    }
    MaterialTheme(
        colorScheme = scheme,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(28.dp),
        ),
        content = { CompositionLocalProvider(LocalContentColor provides scheme.onSurface, content = content) },
    )
}
