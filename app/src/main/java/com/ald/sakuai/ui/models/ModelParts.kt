package com.ald.sakuai.ui.models

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ald.sakuai.BuildConfig
import com.ald.sakuai.domain.model.ModelInfo
import com.ald.sakuai.ui.gb
import com.ald.sakuai.ui.theme.Saku

fun gbOf(bytes: Long): String = gb(bytes / 1e9)

@Composable
fun SakuCard(border: Color = Saku.Line, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Saku.Card).border(1.dp, border, shape).padding(14.dp),
        content = content,
    )
}

@Composable
fun DownloadCard(download: Download, onCancel: () -> Unit) {
    SakuCard(Saku.Violet) {
        Text(download.model.name, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        LinearProgressIndicator(
            progress = { download.percent / 100f },
            modifier = Modifier.padding(top = 10.dp).fillMaxWidth(),
            color = Saku.Violet,
            trackColor = Saku.Line,
        )
        Row(Modifier.padding(top = 6.dp)) {
            val total = download.model.bytes?.let(::gbOf).orEmpty()
            Text("${download.status} · $total", Modifier.weight(1f), color = Saku.TextMuted, fontSize = 12.sp)
            Text("${download.percent}%", color = Saku.TextMuted, fontSize = 12.sp)
        }
        TextButton(onClick = onCancel) { Text("Batalkan unduhan", color = Saku.Coral) }
    }
}

/** Offers to look in the Download folder, where a browser saves model files. */
@Composable
fun ScanDownloadsCard() {
    // The Google Play build has no all-files access; "Tambah file lain" still works there.
    if (BuildConfig.PLAY) return
    val context = LocalContext.current
    SakuCard {
        Text("Sudah punya model di folder Download?", fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(
            "Izinkan akses file agar Saku AI memakainya langsung, tanpa menyalin atau mengunduh ulang. " +
                "Android menamainya \"akses semua file\"; Saku AI hanya mencari file .gguf di Download.",
            Modifier.padding(top = 6.dp), color = Saku.TextMuted, fontSize = 12.sp, lineHeight = 17.sp,
        )
        TextButton(
            onClick = {
                val own = Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                )
                runCatching { context.startActivity(own) }
                    .onFailure { context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
            },
        ) { Text("Cari di folder Download", color = Saku.Lavender) }
    }
}

/** Asked before downloading when a model is already on the phone. */
@Composable
fun AddOrReplaceDialog(
    state: ModelsState,
    model: ModelInfo,
    onDownload: (replace: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val current = state.active ?: return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sudah ada model di HP") },
        text = {
            Text(
                "Anda memakai ${state.name(current)} (${gbOf(current.bytes)}). " +
                    "Unduh ${model.name} (${model.bytes?.let(::gbOf)}) sebagai tambahan, atau sebagai pengganti? " +
                    "Bila diganti, model lama dihapus setelah unduhan selesai. Sebaiknya pakai Wi-Fi.",
            )
        },
        confirmButton = {
            Column {
                TextButton(onClick = { onDownload(false); onDismiss() }) { Text("Tambah, simpan keduanya") }
                TextButton(onClick = { onDownload(true); onDismiss() }) { Text("Ganti model lama") }
                TextButton(onClick = onDismiss) { Text("Tetap pakai yang ada") }
            }
        },
    )
}
