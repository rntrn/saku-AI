package com.ald.sakuai.ui.models

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ald.sakuai.R
import com.ald.sakuai.domain.InstalledModel
import com.ald.sakuai.domain.model.ModelInfo
import com.ald.sakuai.ui.SetupState
import com.ald.sakuai.ui.color
import com.ald.sakuai.ui.components.Badge
import com.ald.sakuai.ui.components.Heading
import com.ald.sakuai.ui.components.PrimaryButton
import com.ald.sakuai.ui.components.ScreenScaffold
import com.ald.sakuai.ui.components.StatTile
import com.ald.sakuai.ui.components.TopBar
import com.ald.sakuai.ui.gb
import com.ald.sakuai.ui.label
import com.ald.sakuai.ui.speed
import com.ald.sakuai.ui.theme.Saku

@Composable
fun RecommendationScreen(
    state: SetupState,
    models: ModelsState,
    onBack: () -> Unit,
    onUse: (InstalledModel) -> Unit,
    onDownload: (ModelInfo, Boolean) -> Unit,
    onCancel: () -> Unit,
    onManage: () -> Unit,
    onChat: () -> Unit,
) {
    val best = state.recommended
    val size = best.model.sizeGb ?: best.model.readGb
    val found = models.find(best.model)
    // What can be used right away: the suggested model if present, else the one in use.
    val ready = found ?: models.active
    var asking by remember { mutableStateOf(false) }

    ScreenScaffold(
        footer = {
            when {
                ready != null -> {
                    PrimaryButton("Pakai ${models.name(ready)} · Mulai chat", SolidColor(Saku.Green)) {
                        onUse(ready)
                        onChat()
                    }
                    Text("Sudah ada di HP, tidak perlu unduh", Modifier.padding(top = 8.dp), color = Saku.TextFaint, fontSize = 12.sp)
                    if (found == null && models.download == null) {
                        TextButton(onClick = { asking = true }) { Text("Unduh ${best.model.name} (${gb(size)})") }
                    }
                }
                models.download == null -> {
                    PrimaryButton("Unduh & aktifkan (${gb(size)})") { onDownload(best.model, false) }
                    Text("Sebaiknya pakai Wi-Fi", Modifier.padding(top = 8.dp), color = Saku.TextFaint, fontSize = 12.sp)
                }
                else -> Text("Unduhan tetap berjalan bila aplikasi ditutup.", color = Saku.TextFaint, fontSize = 12.sp)
            }
        },
    ) {
        TopBar("Langkah 2 dari 3", R.drawable.ic_back, onBack)
        Heading("Usulan untuk HP Anda", "Satu model serba bisa: chat, kode, ringkasan, dan membaca gambar.")

        models.message?.let { Text(it, Modifier.padding(top = 8.dp), color = Saku.Amber, fontSize = 13.sp) }
        models.download?.let {
            Column(Modifier.padding(top = 14.dp)) { DownloadCard(it, onCancel) }
        }

        val shape = RoundedCornerShape(20.dp)
        Column(
            Modifier.padding(top = 18.dp).fillMaxWidth().clip(shape).background(Saku.Violet.copy(alpha = 0.10f))
                .border(2.dp, Saku.Violet, shape).padding(16.dp),
        ) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text("DIREKOMENDASIKAN", color = Saku.Lavender, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(best.model.name, Modifier.padding(top = 4.dp), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${best.model.vendor} · Q4 · multimodal", color = Saku.TextMuted, fontSize = 13.sp)
                }
                Badge(best.fit.label(), best.fit.color())
            }
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("UKURAN", gb(size), Modifier.weight(1f), Saku.Card)
                StatTile("PAKAI RAM", gb(best.model.ramGb ?: size), Modifier.weight(1f), Saku.Card)
                StatTile("KECEPATAN", speed(best.tokensPerSecond), Modifier.weight(1f), Saku.Card)
            }
            FlowRow(
                Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("Chat", "Kode", "Ringkasan", "Baca gambar").forEach {
                    Text(
                        it,
                        Modifier.clip(RoundedCornerShape(99.dp)).background(Saku.Tile).padding(horizontal = 10.dp, vertical = 5.dp),
                        color = Saku.TextSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        if (ready == null && !models.canReadDownloads) {
            Column(Modifier.padding(top = 12.dp)) { ScanDownloadsCard() }
        }

        Text("Pilihan lain", Modifier.padding(top = 20.dp), color = Saku.TextSoft, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.others.forEach { ModelRow(it, best.tokensPerSecond) }
        }
        TextButton(onClick = onManage) { Text("Kelola & unduh model lain", color = Saku.Lavender) }
    }

    if (asking) AddOrReplaceDialog(models, best.model, onDownload = { onDownload(best.model, it) }) { asking = false }
}
