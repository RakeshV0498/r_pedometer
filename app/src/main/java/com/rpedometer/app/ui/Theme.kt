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

val Mint = Color(0xFF14B88A)
val Teal = Color(0xFF0A7F66)
val Flame = Color(0xFFFF7A2F)
val Sky = Color(0xFF2F7BFF)
val Grape = Color(0xFF7C4DFF)
val Gold = Color(0xFFFFB800)

val HeroBrush = Brush.linearGradient(listOf(Color(0xFF066B5B), Color(0xFF12B58A), Color(0xFF3CD6A6)))
val FlameBrush = Brush.linearGradient(listOf(Color(0xFFFF512F), Color(0xFFFFA036)))
val GrapeBrush = Brush.linearGradient(listOf(Color(0xFF5B2EFF), Color(0xFF9D6BFF)))
val SkyBrush = Brush.linearGradient(listOf(Color(0xFF1E5BFF), Color(0xFF38B6FF)))

@Composable
fun StepTheme(content: @Composable () -> Unit) {
    val scheme = if (isSystemInDarkTheme()) {
        darkColorScheme(
            primary = Mint, onPrimary = Color.White,
            background = Color(0xFF0E1614), surface = Color(0xFF18231F),
            surfaceVariant = Color(0xFF24332E), onSurfaceVariant = Color(0xFF9DB3AB),
            primaryContainer = Color(0xFF123F34),
        )
    } else {
        lightColorScheme(
            primary = Teal, onPrimary = Color.White,
            background = Color(0xFFF2F7F5), surface = Color.White,
            surfaceVariant = Color(0xFFE3EEEA), onSurfaceVariant = Color(0xFF5A6F67),
            primaryContainer = Color(0xFFD3F3E8),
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
