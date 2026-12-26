package com.ald.sakuai.ui.theme

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.ald.sakuai.R
import com.ald.sakuai.domain.model.Accent

/** Every color a screen can ask for, in one light or dark set. */
data class Palette(
    val dark: Boolean,
    val background: Color,
    val codeBackground: Color,
    val card: Color,
    val tile: Color,
    val line: Color,
    val text: Color,
    val textSoft: Color,
    val textMuted: Color,
    val textFaint: Color,
    val codeText: Color,
    val cyan: Color,
    val accent: Color,
    val accentSoft: Color,
    val coral: Color,
    val amber: Color,
    val green: Color,
)

private fun accentColors(accent: Accent, dark: Boolean): Pair<Color, Color> = when (accent) {
    // main color (buttons, bubbles), then the readable tint used for accent text on cards
    Accent.VIOLET -> Color(0xFF6C5CE7) to if (dark) Color(0xFFB7AEFF) else Color(0xFF5B4BD6)
    Accent.BLUE -> Color(0xFF3D82F0) to if (dark) Color(0xFF9CC3FF) else Color(0xFF1C62CF)
    Accent.GREEN -> Color(0xFF1DA673) to if (dark) Color(0xFF7FE3B8) else Color(0xFF0B7F54)
    Accent.ORANGE -> Color(0xFFE8703F) to if (dark) Color(0xFFFFB899) else Color(0xFFB84C20)
    Accent.PINK -> Color(0xFFD9508F) to if (dark) Color(0xFFFFA8D2) else Color(0xFFAE2E6C)
}

fun paletteOf(dark: Boolean, accent: Accent): Palette {
    val (main, soft) = accentColors(accent, dark)
    return if (dark) {
        Palette(
            dark = true,
            background = Color(0xFF0D1126),
            codeBackground = Color(0xFF0A0E20),
            card = Color(0xFF161B36),
            tile = Color(0xFF1F2547),
            line = Color(0xFF2A315C),
            text = Color(0xFFEEF0FF),
            textSoft = Color(0xFFC9CDEB),
            textMuted = Color(0xFFA3A9CF),
            textFaint = Color(0xFF8E95BF),
            codeText = Color(0xFFDADDF5),
            cyan = Color(0xFF46C8F0),
            accent = main,
            accentSoft = soft,
            coral = Color(0xFFFF8F66),
            amber = Color(0xFFFFB547),
            green = Color(0xFF4ADE9A),
        )
    } else {
        Palette(
            dark = false,
            background = Color(0xFFF7F6FF),
            codeBackground = Color(0xFFE9EBF5),
            card = Color(0xFFFFFFFF),
            tile = Color(0xFFECEEF7),
            line = Color(0xFFE6E3FA),
            text = Color(0xFF1B1F4B),
            textSoft = Color(0xFF2D3254),
            textMuted = Color(0xFF5D6290),
            textFaint = Color(0xFF737A9F),
            codeText = Color(0xFF1C2040),
            cyan = Color(0xFF0B86B5),
            accent = main,
            accentSoft = soft,
            coral = Color(0xFFD9582D),
            amber = Color(0xFFB06C00),
            green = Color(0xFF12935E),
        )
    }
}

/**
 * The current colors. They are snapshot state, so every screen that reads one is redrawn when
 * the theme or accent changes, without passing the palette through each composable.
 */
object Saku {
    var palette by mutableStateOf(paletteOf(dark = true, accent = Accent.VIOLET))

    val Background get() = palette.background
    val CodeBackground get() = palette.codeBackground
    val Card get() = palette.card
    val Tile get() = palette.tile
    val Line get() = palette.line
    val Text get() = palette.text
    val TextSoft get() = palette.textSoft
    val TextMuted get() = palette.textMuted
    val TextFaint get() = palette.textFaint
    val CodeText get() = palette.codeText
    val Cyan get() = palette.cyan
    /** The accent color; named for the original violet so existing screens keep working. */
    val Violet get() = palette.accent
    val Lavender get() = palette.accentSoft
    val Coral get() = palette.coral
    val Amber get() = palette.amber
    val Green get() = palette.green
    /** Warm metallic accent for a modern-luxury feel: logo mark, premium highlights. */
    val Gold = Color(0xFFE7B65C)

    val Gradient: Brush
        get() = Brush.horizontalGradient(0f to Cyan, 0.55f to Violet, 1f to Coral)

    /** The logo's own gradient: violet deepening into gold, for the mark and its glow. */
    val LogoGradient: Brush
        get() = Brush.linearGradient(0f to Violet, 1f to Gold)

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
fun SakuTheme(palette: Palette, content: @Composable () -> Unit) {
    // Normally already set before the first frame (MainActivity), so this only runs on a change.
    SideEffect { if (Saku.palette != palette) Saku.palette = palette }
    val colors = if (palette.dark) {
        darkColorScheme(
            primary = palette.accent, background = palette.background, surface = palette.background,
            onBackground = palette.text, onSurface = palette.text, outline = palette.line,
        )
    } else {
        lightColorScheme(
            primary = palette.accent, background = palette.background, surface = palette.background,
            onBackground = palette.text, onSurface = palette.text, outline = palette.line,
        )
    }
    MaterialTheme(colorScheme = colors) {
        Surface(color = palette.background, contentColor = palette.text) {
            CompositionLocalProvider(
                LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = Saku.Sans),
                content = content,
            )
        }
    }
}
