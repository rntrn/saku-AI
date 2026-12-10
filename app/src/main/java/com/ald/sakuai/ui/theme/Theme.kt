package com.ald.sakuai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object Saku {
    val Background = Color(0xFF0D1126)
    val CodeBackground = Color(0xFF0A0E20)
    val Card = Color(0xFF161B36)
    val Tile = Color(0xFF1F2547)
    val Line = Color(0xFF2A315C)
    val Text = Color(0xFFEEF0FF)
    val TextSoft = Color(0xFFC9CDEB)
    val TextMuted = Color(0xFFA3A9CF)
    val TextFaint = Color(0xFF8E95BF)
    val CodeText = Color(0xFFDADDF5)
    val Cyan = Color(0xFF46C8F0)
    val Violet = Color(0xFF7C6CF2)
    val Lavender = Color(0xFFB7AEFF)
    val Coral = Color(0xFFFF8F66)
    val Amber = Color(0xFFFFB547)
    val Green = Color(0xFF4ADE9A)

    val Gradient = Brush.horizontalGradient(
        0f to Color(0xFF3FB7EC), 0.55f to Violet, 1f to Color(0xFFF0836A),
    )
}

@Composable
fun SakuTheme(content: @Composable () -> Unit) {
    val colors = darkColorScheme(
        primary = Saku.Violet,
        background = Saku.Background,
        surface = Saku.Background,
        onBackground = Saku.Text,
        onSurface = Saku.Text,
        outline = Saku.Line,
    )
    // The design uses Plus Jakarta Sans and JetBrains Mono; system fonts stand in until the TTFs are added.
    MaterialTheme(colorScheme = colors) {
        Surface(color = Saku.Background, contentColor = Saku.Text, content = content)
    }
}
