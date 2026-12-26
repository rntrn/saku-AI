package com.ald.sakuai.ui.welcome

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ald.sakuai.R
import com.ald.sakuai.ui.components.PrimaryButton
import com.ald.sakuai.ui.components.ScreenScaffold
import com.ald.sakuai.ui.theme.Saku
import kotlinx.coroutines.delay

@Composable
fun WelcomeScreen(onStart: () -> Unit, onEngineTest: () -> Unit = {}) {
    // A quiet staggered entrance: the mark settles first, then each line and row follows it in.
    var stage by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        for (next in 1..6) { delay(90); stage = next }
    }

    ScreenScaffold(
        horizontalAlignment = Alignment.CenterHorizontally,
        footer = {
            PrimaryButton("Mulai", onClick = onStart)
            Text("Gratis & open source · model dari Hugging Face", Modifier.padding(top = 14.dp), color = Saku.TextFaint, fontSize = 12.sp)
            Text("Sebuah produk rntrn · PT Ruang Nalar Teknologi", Modifier.padding(top = 2.dp), color = Saku.TextFaint, fontSize = 12.sp)
            TextButton(onClick = onEngineTest) { Text("Uji mesin AI (pengembangan)", fontSize = 12.sp) }
        },
    ) {
        Box(
            Modifier.padding(top = 56.dp).scale(if (stage >= 1) 1f else 0.7f),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painterResource(R.drawable.ic_logo_mark), contentDescription = "Logo Saku AI",
                modifier = Modifier.size(132.dp)
                    .shadow(28.dp, RoundedCornerShape(34.dp), ambientColor = Saku.Lime, spotColor = Saku.Violet),
            )
            FloatingBadge(R.drawable.ic_offline, Saku.Cyan, Modifier.offset(x = (-118).dp, y = (-18).dp))
            FloatingBadge(R.drawable.ic_mic, Saku.Coral, Modifier.offset(x = 112.dp, y = (-32).dp))
            FloatingBadge(R.drawable.ic_web, Saku.Amber, Modifier.offset(x = (-128).dp, y = 96.dp))
            FloatingBadge(R.drawable.ic_photo, Saku.Green, Modifier.offset(x = 118.dp, y = 90.dp))
        }
        Rise(stage >= 2) {
            Text("SAKU AI", Modifier.padding(top = 28.dp), fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
        }
        Rise(stage >= 2) {
            Text("POCKET LLM", color = Saku.Lime, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 5.sp)
        }
        Rise(stage >= 3) {
            Text(
                "AI pintar yang hidup di saku Anda. Jalan tanpa internet, data tidak pernah keluar dari HP.",
                Modifier.padding(top = 20.dp).widthIn(max = 300.dp),
                color = Saku.TextSoft, fontSize = 16.sp, lineHeight = 24.sp, textAlign = TextAlign.Center,
            )
        }
        Column(Modifier.padding(top = 36.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Rise(stage >= 4) { Feature(R.drawable.ic_offline, Saku.Cyan, "100% offline", "Bisa dipakai di pesawat atau tanpa sinyal") }
            Rise(stage >= 5) { Feature(R.drawable.ic_lock, Saku.Violet, "Privat", "Percakapan tersimpan hanya di HP Anda") }
            Rise(stage >= 6) { Feature(R.drawable.ic_phone_fit, Saku.Lime, "Pas untuk HP Anda", "Model dipilih otomatis sesuai chip & RAM") }
        }
    }
}

/** A line or row that settles up into place the first time [visible] turns true. */
@Composable
private fun Rise(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(320)) + slideInVertically(tween(320), initialOffsetY = { it / 3 }),
    ) { content() }
}

@Composable
private fun FloatingBadge(@DrawableRes icon: Int, tint: Color, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier.size(52.dp).clip(shape).background(tint.copy(alpha = 0.16f))
            .shadow(8.dp, shape, ambientColor = tint, spotColor = tint),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = tint)
    }
}

@Composable
private fun Feature(@DrawableRes icon: Int, tint: Color, title: String, body: String) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Saku.Card).border(1.dp, Saku.Line, shape).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = tint)
        Column {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(body, color = Saku.TextMuted, fontSize = 13.sp)
        }
    }
}
