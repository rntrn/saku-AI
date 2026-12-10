package com.ald.sakuai.ui.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.ald.sakuai.domain.model.ChatSummary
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
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
    onDelete: (Long) -> Unit,
) {
    var toDelete by remember { mutableStateOf<ChatSummary?>(null) }

    ScreenScaffold {
        TopBar("", R.drawable.ic_back, onBack)
        Heading(
            "Riwayat chat",
            if (chats.isEmpty()) "Belum ada percakapan tersimpan." else "${chats.size} percakapan tersimpan di HP ini.",
        )
        Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            chats.forEach { chat ->
                ChatRow(chat, onOpen = { onOpen(chat.chatId) }, onDelete = { toDelete = chat })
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
private fun ChatRow(chat: ChatSummary, onOpen: () -> Unit, onDelete: () -> Unit) {
    SakuCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).clickable(onClick = onOpen)) {
                val title = chat.preview.ifBlank { chat.previewAttachment.ifBlank { "Percakapan baru" } }
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${chat.messageCount} pesan · ${formatWhen(chat.updatedAt)}",
                    Modifier.padding(top = 2.dp), color = Saku.TextMuted, fontSize = 12.sp,
                )
            }
            TextButton(onClick = onDelete) { Text("Hapus", color = Saku.Coral) }
        }
    }
}

private fun formatWhen(epochMillis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.forLanguageTag("id-ID"))
        .format(Date(epochMillis))
