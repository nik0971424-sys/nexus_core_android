package com.nexus.os.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke

object ObsidianTokens {
    val Background = Color(0xFF0C0C0C)
    val Card = Color(0xFF161616)
    val Border = Color(0xFF262626)
    val Primary = Color(0xFFF2F2F2)
    val Secondary = Color(0xFF9E9E9E)
    val Accent = Color(0xFFE5E5E5)
    val Status = Color(0xFF22C55E)
}

@Composable
fun ObsidianTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = ObsidianTokens.Background,
            surface = ObsidianTokens.Card,
            primary = ObsidianTokens.Accent,
            onBackground = ObsidianTokens.Primary,
            onSurface = ObsidianTokens.Primary,
            onPrimary = ObsidianTokens.Background
        ),
        content = content
    )
}

@Composable
fun ObsidianSurface(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(ObsidianTokens.Background)) {
        Canvas(Modifier.fillMaxSize()) {
            val step = 32f
            for (x in 0..(size.width / step).toInt()) {
                drawLine(ObsidianTokens.Border.copy(alpha = 0.18f), Offset(x * step, 0f), Offset(x * step, size.height), 1f)
            }
            for (y in 0..(size.height / step).toInt()) {
                drawLine(ObsidianTokens.Border.copy(alpha = 0.14f), Offset(0f, y * step), Offset(size.width, y * step), 1f)
            }
            drawRect(ObsidianTokens.Border.copy(alpha = 0.16f), style = Stroke(1f))
        }
        content()
    }
}
