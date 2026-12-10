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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ald.sakuai.R
import com.ald.sakuai.ui.DownloadPhase
import com.ald.sakuai.ui.SetupState
import com.ald.sakuai.ui.color
import com.ald.sakuai.ui.components.Badge
import com.ald.sakuai.ui.components.Heading
import com.ald.sakuai.ui.components.PrimaryButton
import com.ald.sakuai.ui.components.QuietButton
import com.ald.sakuai.ui.components.ScreenScaffold
import com.ald.sakuai.ui.components.StatTile
import com.ald.sakuai.ui.components.TopBar
import com.ald.sakuai.ui.gb
import com.ald.sakuai.ui.label
import com.ald.sakuai.ui.speed
import com.ald.sakuai.ui.theme.Saku

@Composable
fun RecommendationScreen(state: SetupState, onBack: () -> Unit, onDownload: () -> Unit, onChat: () -> Unit) {
    val best = state.recommended
    val size = best.model.sizeGb ?: best.model.readGb
    ScreenScaffold(
        footer = {
            when (state.phase) {
                DownloadPhase.IDLE -> PrimaryButton("Unduh & aktifkan (${gb(size)})", onClick = onDownload)
                DownloadPhase.DOWNLOADING -> QuietButton("Jeda unduhan", onDownload)
                DownloadPhase.PAUSED -> PrimaryButton("Lanjutkan unduhan", onClick = onDownload)
                DownloadPhase.READY -> PrimaryButton("Model aktif · Mulai chat", SolidColor(Saku.Green), onClick = onChat)
            }
            Text("Fase 1: unduhan masih simulasi", Modifier.padding(top = 10.dp), color = Saku.TextFaint, fontSize = 12.sp)
        },
    ) {
        TopBar("Langkah 2 dari 3", R.drawable.ic_back, onBack)
        Heading("Usulan untuk HP Anda", "Satu model serba bisa: chat, kode, ringkasan, dan membaca gambar.")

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
            if (state.phase != DownloadPhase.IDLE) {
                LinearProgressIndicator(
                    progress = { state.percent / 100f },
                    modifier = Modifier.padding(top = 14.dp).fillMaxWidth(),
                    color = Saku.Violet,
                    trackColor = Saku.Line,
                )
                Row(Modifier.padding(top = 6.dp)) {
                    Text(
                        if (state.phase == DownloadPhase.READY) "Selesai" else "${gb(size * state.percent / 100)} dari ${gb(size)}",
                        Modifier.weight(1f), color = Saku.TextMuted, fontSize = 12.sp,
                    )
                    Text("${state.percent}%", color = Saku.TextMuted, fontSize = 12.sp)
                }
            }
        }

        Text("Pilihan lain", Modifier.padding(top = 20.dp), color = Saku.TextSoft, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.others.forEach { ModelRow(it, best.tokensPerSecond) }
        }
    }
}
