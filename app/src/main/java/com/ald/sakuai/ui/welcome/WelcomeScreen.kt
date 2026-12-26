package com.ald.sakuai.ui.welcome

import androidx.annotation.DrawableRes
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

@Composable
fun WelcomeScreen(onStart: () -> Unit, onEngineTest: () -> Unit = {}) {
    ScreenScaffold(
        horizontalAlignment = Alignment.CenterHorizontally,
        footer = {
            PrimaryButton("Mulai", onClick = onStart)
            Text("Gratis & open source · model dari Hugging Face", Modifier.padding(top = 14.dp), color = Saku.TextFaint, fontSize = 12.sp)
            TextButton(onClick = onEngineTest) { Text("Uji mesin AI (pengembangan)", fontSize = 12.sp) }
        },
    ) {
        Box(Modifier.padding(top = 56.dp), contentAlignment = Alignment.Center) {
            Image(
                painterResource(R.drawable.logo_saku), contentDescription = "Logo Saku AI",
                modifier = Modifier.size(132.dp)
                    .shadow(24.dp, RoundedCornerShape(30.dp), ambientColor = Saku.Violet, spotColor = Saku.Violet),
            )
            FloatingBadge(R.drawable.ic_offline, Saku.Cyan, Modifier.offset(x = (-118).dp, y = (-18).dp))
            FloatingBadge(R.drawable.ic_mic, Saku.Coral, Modifier.offset(x = 112.dp, y = (-32).dp))
            FloatingBadge(R.drawable.ic_web, Saku.Amber, Modifier.offset(x = (-128).dp, y = 96.dp))
            FloatingBadge(R.drawable.ic_photo, Saku.Green, Modifier.offset(x = 118.dp, y = 90.dp))
        }
        Text("SAKU AI", Modifier.padding(top = 28.dp), fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
        Text("POCKET LLM", color = Saku.TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 4.sp)
        Text(
            "AI pintar yang hidup di saku Anda. Jalan tanpa internet, data tidak pernah keluar dari HP.",
            Modifier.padding(top = 20.dp).widthIn(max = 300.dp),
            color = Saku.TextSoft, fontSize = 16.sp, lineHeight = 24.sp, textAlign = TextAlign.Center,
        )
        Column(Modifier.padding(top = 36.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Feature(R.drawable.ic_offline, Saku.Cyan, "100% offline", "Bisa dipakai di pesawat atau tanpa sinyal")
            Feature(R.drawable.ic_lock, Saku.Violet, "Privat", "Percakapan tersimpan hanya di HP Anda")
            Feature(R.drawable.ic_phone_fit, Saku.Coral, "Pas untuk HP Anda", "Model dipilih otomatis sesuai chip & RAM")
        }
    }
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
