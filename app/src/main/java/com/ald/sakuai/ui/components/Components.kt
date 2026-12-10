package com.ald.sakuai.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ald.sakuai.ui.theme.Saku

/** Scrollable content with a footer pinned to the bottom, so small screens never cut off buttons. */
@Composable
fun ScreenScaffold(
    footer: @Composable ColumnScope.() -> Unit = {},
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 12.dp),
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
        Column(
            Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = footer,
        )
    }
}

@Composable
fun PrimaryButton(text: String, brush: Brush = Saku.Gradient, textColor: Color = Saku.Background, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp))
            .background(brush).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = textColor, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
    }
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit) =
    PrimaryButton(text, SolidColor(Saku.Card), Saku.Text, onClick)

@Composable
fun IconSquare(
    @DrawableRes icon: Int,
    label: String,
    background: Color = Saku.Card,
    size: Dp = 44.dp,
    onClick: () -> Unit,
) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(12.dp)).background(background)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = label, tint = Saku.Text, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun TopBar(title: String, @DrawableRes backIcon: Int, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconSquare(backIcon, "Kembali", onClick = onBack)
        Text(
            title, Modifier.weight(1f), color = Saku.TextMuted, fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.size(44.dp))
    }
}

@Composable
fun Heading(title: String, subtitle: String) {
    Text(title, Modifier.padding(top = 12.dp), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
    Text(subtitle, Modifier.padding(top = 6.dp), color = Saku.TextMuted, fontSize = 14.sp, lineHeight = 20.sp)
}

@Composable
fun Badge(text: String, color: Color) {
    Text(
        text,
        Modifier.clip(RoundedCornerShape(99.dp)).background(color.copy(alpha = 0.13f)).padding(horizontal = 10.dp, vertical = 4.dp),
        color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold,
    )
}

@Composable
fun ChoiceChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier.height(44.dp).clip(shape)
            .background(if (selected) Saku.Violet.copy(alpha = 0.18f) else Saku.Card)
            .border(1.dp, if (selected) Saku.Violet else Saku.Line, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) Saku.Text else Saku.TextSoft, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, background: Color = Saku.Tile) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(background).padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, color = Saku.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}
