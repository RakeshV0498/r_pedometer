package com.rpedometer.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Emerald = Color(0xFF00E0A1)
val Cyan = Color(0xFF22B8FF)
val Gold = Color(0xFFFFC857)
val Flame = Color(0xFFFF7A45)
val Violet = Color(0xFF8B5CF6)
val Rose = Color(0xFFFF5C8A)
val Ink = Color(0xFF0A0F1C)

val AccentBrush = Brush.linearGradient(listOf(Emerald, Cyan))
val GoldBrush = Brush.linearGradient(listOf(Gold, Flame))
val FlameBrush = Brush.linearGradient(listOf(Color(0xFFFF512F), Color(0xFFFFA036)))
val VioletBrush = Brush.linearGradient(listOf(Color(0xFF5B2EFF), Color(0xFFB07CFF)))
val OceanBrush = Brush.linearGradient(listOf(Color(0xFF1E5BFF), Color(0xFF22B8FF)))
val MintBrush = Brush.linearGradient(listOf(Color(0xFF00A67A), Color(0xFF2BD9A0)))

@Composable
fun isDarkTheme(mode: Int) = mode == 2 || (mode == 0 && isSystemInDarkTheme())

@Composable
fun StepTheme(themeMode: Int, content: @Composable () -> Unit) {
    val scheme = if (isDarkTheme(themeMode)) {
        darkColorScheme(
            primary = Emerald, onPrimary = Ink,
            background = Ink, surface = Color(0xFF131C2F), onSurface = Color(0xFFEAF0FA),
            surfaceVariant = Color(0xFF1C2842), onSurfaceVariant = Color(0xFF8E9BB5),
            primaryContainer = Color(0xFF0F3A39), error = Rose,
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF00A67A), onPrimary = Color.White,
            background = Color(0xFFF3F6FB), surface = Color.White, onSurface = Color(0xFF0E1626),
            surfaceVariant = Color(0xFFE6ECF5), onSurfaceVariant = Color(0xFF5C6B85),
            primaryContainer = Color(0xFFD3F3E8), error = Rose,
        )
    }
    MaterialTheme(
        colorScheme = scheme,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(28.dp),
        ),
        content = content,
    )
}
