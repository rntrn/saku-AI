package com.ald.sakuai.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ald.sakuai.R
import com.ald.sakuai.domain.HistoryRange
import com.ald.sakuai.domain.includes
import com.ald.sakuai.domain.model.ChatSummary
import com.ald.sakuai.domain.snippetAround
import com.ald.sakuai.ui.components.ChoiceChip
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.ald.sakuai.ui.components.Heading
import com.ald.sakuai.ui.components.ScreenScaffold
import com.ald.sakuai.ui.components.TopBar
import com.ald.sakuai.ui.models.SakuCard
import com.ald.sakuai.ui.theme.Saku
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatHistoryScreen(
    chats: List<ChatSummary>,
    query: String,
    /** Chats whose messages contain [query], with the matching text; null while nothing is being searched for. */
    matches: Map<Long, String>?,
    onQuery: (String) -> Unit,
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onToggleFavorite: (Long) -> Unit,
) {
    var toDelete by remember { mutableStateOf<ChatSummary?>(null) }
    var range by rememberSaveable { mutableStateOf(HistoryRange.ALL) }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    val now = remember { System.currentTimeMillis() }
    val searching = query.isNotBlank() && matches != null
    val shown = chats
        .filter { !searching || it.chatId in matches.orEmpty() }
        .filter { range.includes(it.updatedAt, now) }
        .filter { !favoritesOnly || it.favorite }

    ScreenScaffold {
        TopBar("", R.drawable.ic_back, onBack)
        Heading(
            "Riwayat chat",
            if (chats.isEmpty()) "Belum ada percakapan tersimpan." else "${chats.size} percakapan tersimpan di HP ini.",
        )
        if (chats.isNotEmpty()) {
            SearchField(query, onQuery)
            Row(Modifier.padding(top = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HistoryRange.entries.forEach { option ->
                    ChoiceChip(option.label, option == range, Modifier.weight(1f)) { range = option }
                }
                ChoiceChip("⭐ Favorit", favoritesOnly, Modifier.weight(1f)) { favoritesOnly = !favoritesOnly }
            }
        }
        if (chats.isNotEmpty() && shown.isEmpty()) {
            val why = when {
                favoritesOnly && searching -> "Tidak ada chat favorit yang memuat “${query.trim()}”."
                favoritesOnly -> "Belum ada chat yang dibintangi."
                searching && range == HistoryRange.ALL -> "Tidak ada chat yang memuat “${query.trim()}”."
                searching -> "Tidak ada chat ${range.label} terakhir yang memuat “${query.trim()}”."
                else -> "Tidak ada chat dalam ${range.label} terakhir."
            }
            Text(why, Modifier.padding(top = 16.dp), color = Saku.TextMuted, fontSize = 14.sp)
        }
        Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            shown.forEach { chat ->
                val found = if (searching) matches?.get(chat.chatId) else null
                ChatRow(
                    chat, found, query,
                    onOpen = { onOpen(chat.chatId) }, onDelete = { toDelete = chat },
                    onToggleFavorite = { onToggleFavorite(chat.chatId) },
                )
            }
        }
    }

    toDelete?.let { chat ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Hapus percakapan ini?") },
            text = { Text("Pesan di percakapan ini akan dihapus dan tidak bisa dikembalikan.") },
            confirmButton = {
                TextButton(onClick = { onDelete(chat.chatId); toDelete = null }) { Text("Hapus", color = Saku.Coral) }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Batal") } },
        )
    }
}

@Composable
private fun ChatRow(
    chat: ChatSummary,
    found: String?,
    query: String,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    SakuCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(if (chat.favorite) R.drawable.ic_star else R.drawable.ic_star_outline),
                contentDescription = if (chat.favorite) "Hapus dari favorit" else "Bintangi chat ini",
                tint = if (chat.favorite) Saku.Gold else Saku.TextFaint,
                modifier = Modifier.size(20.dp).clickable(onClick = onToggleFavorite),
            )
            Column(Modifier.weight(1f).padding(start = 12.dp).clickable(onClick = onOpen)) {
                val title = chat.preview.ifBlank { chat.previewAttachment.ifBlank { "Percakapan baru" } }
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${chat.messageCount} pesan · ${formatWhen(chat.updatedAt)}",
                    Modifier.padding(top = 2.dp), color = Saku.TextMuted, fontSize = 12.sp,
                )
                found?.let { snippetAround(it, query) }?.let { snippet ->
                    val marked = buildAnnotatedString {
                        append(snippet.text.substring(0, snippet.matchStart))
                        withStyle(SpanStyle(color = Saku.Text, fontWeight = FontWeight.Bold, background = Saku.Violet.copy(alpha = 0.3f))) {
                            append(snippet.text.substring(snippet.matchStart, snippet.matchEnd))
                        }
                        append(snippet.text.substring(snippet.matchEnd))
                    }
                    Text(
                        marked, Modifier.padding(top = 6.dp), color = Saku.TextSoft, fontSize = 13.sp,
                        lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            TextButton(onClick = onDelete) { Text("Hapus", color = Saku.Coral) }
        }
    }
}

/** Searches questions and answers, not just titles. */
@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.padding(top = 16.dp).fillMaxWidth().clip(shape).background(Saku.Card).border(1.dp, Saku.Line, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.weight(1f).semantics { contentDescription = "Cari di riwayat" },
            textStyle = TextStyle(color = Saku.Text, fontSize = 15.sp),
            cursorBrush = SolidColor(Saku.Cyan),
            singleLine = true,
            decorationBox = { field ->
                if (query.isEmpty()) Text("Cari kata di semua chat…", color = Saku.TextFaint, fontSize = 15.sp)
                field()
            },
        )
        if (query.isNotEmpty()) {
            Text(
                "×", Modifier.clickable { onQuery("") }.padding(start = 10.dp),
                color = Saku.TextMuted, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            )
        }
    }
}

private fun formatWhen(epochMillis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.forLanguageTag("id-ID"))
        .format(Date(epochMillis))
