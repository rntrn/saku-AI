package com.ald.sakuai.ui.chat

import android.content.ClipData
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ald.sakuai.R
import com.ald.sakuai.ui.components.IconSquare
import com.ald.sakuai.ui.theme.Saku
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    state: ChatState,
    modelName: String,
    onModels: () -> Unit,
    onSettings: () -> Unit,
    onNewChat: () -> Unit,
    onDraft: (String) -> Unit,
    onThink: () -> Unit,
    onRun: () -> Unit,
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Image(painterResource(R.drawable.logo_saku), contentDescription = null, modifier = Modifier.size(34.dp))
            Column(Modifier.weight(1f)) {
                Text("Saku AI", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "$modelName · Q4 ▾", Modifier.clickable(onClick = onModels),
                    color = Saku.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            IconSquare(R.drawable.ic_add, "Chat baru", onClick = onNewChat)
            IconSquare(R.drawable.ic_tune, "Pengaturan", onClick = onSettings)
        }

        StatsBar()

        // reverseLayout keeps the newest message in view.
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp),
            reverseLayout = true,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.Top),
        ) {
            if (state.running) {
                item { Text("Contoh tampilan saat menulis (Fase 1)", Modifier.padding(start = 38.dp), color = Saku.TextFaint, fontSize = 12.sp) }
            }
            items(state.messages.asReversed()) { if (it.fromUser) UserBubble(it.text) else AnswerBubble(it) }
        }

        InputBar(state, onDraft, onThink, onRun)
    }
}

/** Sample numbers until the engine reports real ones (Fase 3). */
@Composable
private fun StatsBar() {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.padding(top = 12.dp).fillMaxWidth().clip(shape).background(Saku.Card).border(1.dp, Saku.Line, shape).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Stat("BACA", "28", "tok/s", Saku.Cyan, Modifier.weight(1f))
        Stat("TULIS", "4,1", "tok/s", Saku.Lavender, Modifier.weight(1f))
        Stat("RAM", "3,3", "GB", Saku.Text, Modifier.weight(1f))
        Stat("SUHU", "39", "°C", Saku.Amber, Modifier.weight(1f))
    }
}

@Composable
private fun Stat(label: String, value: String, unit: String, color: Color, modifier: Modifier) {
    Column(modifier) {
        Text(label, color = Saku.TextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
        Row {
            Text(value, Modifier.alignByBaseline(), color = color, fontFamily = FontFamily.Monospace, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(" $unit", Modifier.alignByBaseline(), color = Saku.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 10.5.sp)
        }
    }
}

@Composable
private fun UserBubble(text: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Text(
            text,
            Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp))
                .background(Saku.Violet).padding(horizontal = 14.dp, vertical = 12.dp),
            color = Color.White, fontSize = 15.sp, lineHeight = 21.sp,
        )
    }
}

@Composable
private fun AnswerBubble(message: ChatMessage) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Image(painterResource(R.drawable.logo_saku), contentDescription = null, modifier = Modifier.size(28.dp))
        Column(Modifier.weight(1f)) {
            Text(message.text, fontSize = 15.sp, lineHeight = 22.sp)
            message.code?.let { CodeBlock(message.language, it) }
        }
    }
}

@Composable
private fun CodeBlock(language: String, code: String) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.padding(top = 10.dp).fillMaxWidth().clip(shape).background(Saku.CodeBackground).border(1.dp, Saku.Line, shape)) {
        Row(
            Modifier.fillMaxWidth().background(Saku.Card).padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(language, Modifier.weight(1f), color = Saku.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            Text(
                "Salin",
                Modifier.clip(RoundedCornerShape(8.dp)).background(Saku.Tile)
                    .clickable(role = Role.Button) {
                        scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(language, code))) }
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                fontSize = 12.sp, fontWeight = FontWeight.Bold,
            )
        }
        Text(code, Modifier.padding(12.dp), color = Saku.CodeText, fontFamily = FontFamily.Monospace, fontSize = 12.5.sp, lineHeight = 19.sp)
    }
}

@Composable
private fun InputBar(state: ChatState, onDraft: (String) -> Unit, onThink: () -> Unit, onRun: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(shape).background(Saku.Card).border(1.dp, Saku.Line, shape).padding(10.dp)) {
        BasicTextField(
            value = state.draft,
            onValueChange = onDraft,
            modifier = Modifier.fillMaxWidth().padding(8.dp).semantics { contentDescription = "Pesan" },
            textStyle = TextStyle(color = Saku.Text, fontSize = 15.sp),
            cursorBrush = SolidColor(Saku.Cyan),
            maxLines = 5,
            decorationBox = { field ->
                if (state.draft.isEmpty()) Text("Tanya apa saja…", color = Saku.TextFaint, fontSize = 15.sp)
                field()
            },
        )
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val chip = RoundedCornerShape(14.dp)
            Box(
                Modifier.height(44.dp).clip(chip)
                    .background(if (state.think) Saku.Violet.copy(alpha = 0.2f) else Saku.Tile)
                    .border(1.dp, if (state.think) Saku.Violet else Saku.Line, chip)
                    .clickable(role = Role.Switch, onClick = onThink).padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Think", color = if (state.think) Saku.Text else Saku.TextSoft, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            // Image input needs the engine; the button is shown but does nothing yet.
            IconSquare(R.drawable.ic_image, "Lampirkan gambar", background = Saku.Tile) {}
            Spacer(Modifier.weight(1f))
            val brush: Brush =
                if (state.running) SolidColor(Saku.Coral) else Brush.linearGradient(listOf(Color(0xFF3FB7EC), Saku.Violet))
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(brush)
                    .clickable(role = Role.Button, onClick = onRun)
                    .semantics { contentDescription = if (state.running) "Hentikan" else "Kirim" },
                contentAlignment = Alignment.Center,
            ) {
                if (state.running) {
                    Box(Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)).background(Saku.Background))
                } else {
                    Icon(painterResource(R.drawable.ic_send), contentDescription = null, tint = Saku.Background, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
