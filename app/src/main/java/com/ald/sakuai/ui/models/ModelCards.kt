package com.ald.sakuai.ui.models

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ald.sakuai.domain.model.Fit
import com.ald.sakuai.ui.ModelOption
import com.ald.sakuai.ui.color
import com.ald.sakuai.ui.components.Badge
import com.ald.sakuai.ui.gb
import com.ald.sakuai.ui.label
import com.ald.sakuai.ui.speed
import com.ald.sakuai.ui.theme.Saku

@Composable
fun ModelRow(option: ModelOption, recommendedSpeed: Double) {
    val model = option.model
    val voice = "audio" in model.abilities
    val faster = option.tokensPerSecond > recommendedSpeed * 1.2
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Saku.Card).border(1.dp, Saku.Line, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row {
                Text(model.name, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("  ${model.vendor}", color = Saku.TextFaint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            val detail = if (voice) "Gambar + suara" else model.sizeGb?.let(::gb) ?: "Ukuran belum dicek"
            Text("$detail · ${speed(option.tokensPerSecond)}", color = Saku.TextMuted, fontSize = 12.sp)
        }
        when {
            option.fit != Fit.GOOD -> Badge(option.fit.label(), option.fit.color())
            faster -> Badge("Lebih cepat", Saku.Cyan)
            voice -> Badge("Bisa suara", Saku.Lavender)
            else -> Badge(option.fit.label(), option.fit.color())
        }
    }
}
