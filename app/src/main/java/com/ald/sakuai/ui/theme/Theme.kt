package com.ald.sakuai.ui.theme

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.ald.sakuai.R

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

    /** A single variable font file, read at the weight each Text asks for. */
    private fun variable(resId: Int) = FontFamily(
        Font(resId, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(resId, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(resId, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(resId, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
        Font(resId, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
    )

    val Sans = variable(R.font.plus_jakarta_sans)
    val Mono = variable(R.font.jetbrains_mono)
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
    MaterialTheme(colorScheme = colors) {
        Surface(color = Saku.Background, contentColor = Saku.Text) {
            CompositionLocalProvider(
                LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = Saku.Sans),
                content = content,
            )
        }
    }
}
