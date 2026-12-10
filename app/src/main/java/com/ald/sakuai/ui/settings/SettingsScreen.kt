package com.ald.sakuai.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ald.sakuai.BuildConfig
import com.ald.sakuai.R
import com.ald.sakuai.domain.model.Settings
import com.ald.sakuai.ui.components.ChoiceChip
import com.ald.sakuai.ui.components.Heading
import com.ald.sakuai.ui.components.QuietButton
import com.ald.sakuai.ui.components.ScreenScaffold
import com.ald.sakuai.ui.components.TopBar
import com.ald.sakuai.ui.theme.Saku

@Composable
fun SettingsScreen(
    settings: Settings,
    limits: PhoneLimits,
    onChange: (Settings) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenScaffold(
        footer = {
            QuietButton("Kembalikan ke saran otomatis", onReset)
            Text(
                "Saku AI ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                Modifier.padding(top = 10.dp), color = Saku.TextFaint, fontSize = 12.sp,
            )
        },
    ) {
        TopBar("", R.drawable.ic_back, onBack)
        Heading("Pengaturan", "Berlaku mulai pesan berikutnya.")

        Choices(
            "Thread CPU",
            "Otomatis memakai core cepat HP ini (${limits.automaticThreads}). Lebih banyak belum tentu lebih cepat.",
            limits.threadChoices.map { it to "$it" },
            settings.threads,
            wide = null to "Otomatis",
        ) { onChange(settings.copy(threads = it)) }

        Choices(
            "Panjang konteks",
            "Seberapa banyak percakapan yang diingat. Lebih panjang memakai RAM lebih banyak.",
            limits.contextChoices.map { it to "${it / 1024}K" },
            settings.contextSize,
        ) { onChange(settings.copy(contextSize = it)) }

        Choices(
            "Gaya jawaban (temperature)",
            "Tepat untuk fakta dan kode, Kreatif untuk ide dan tulisan.",
            listOf(0.2f to "Tepat", 0.7f to "Seimbang", 1.0f to "Kreatif"),
            settings.temperature,
        ) { onChange(settings.copy(temperature = it)) }

        Choices(
            "Baca jawaban keras-keras",
            "Memakai pembaca layar bawaan HP; tidak mengunduh apa pun.",
            listOf(false to "Mati", true to "Nyala"),
            settings.readAloud,
        ) { onChange(settings.copy(readAloud = it)) }

        Choices(
            "Izinkan suara online",
            "Nyalakan hanya bila HP tidak bisa mengenali suara tanpa internet " +
                "(lihat label di tombol mikrofon Chat). Rekaman lalu dikirim ke layanan suara HP, bukan ke Saku AI.",
            listOf(false to "Mati", true to "Nyala"),
            settings.onlineSpeech,
        ) { onChange(settings.copy(onlineSpeech = it)) }

        Choices(
            "Batas suhu",
            "Suhu baterai. Di atas batas, menulis diperlambat; 2 derajat lebih panas lagi, dijeda.",
            listOf(40 to "40 °C", 43 to "43 °C", 46 to "46 °C", 0 to "Mati"),
            settings.heatLimit,
        ) { onChange(settings.copy(heatLimit = it)) }
    }
}

@Composable
private fun <T> Choices(
    title: String,
    help: String,
    choices: List<Pair<T, String>>,
    selected: T,
    /** An option with a long label, shown on its own row above the rest. */
    wide: Pair<T, String>? = null,
    onSelect: (T) -> Unit,
) {
    Text(title, Modifier.padding(top = 22.dp), fontSize = 15.sp, fontWeight = FontWeight.Bold)
    Text(help, Modifier.padding(top = 4.dp), color = Saku.TextMuted, fontSize = 12.sp, lineHeight = 17.sp)
    wide?.let { (value, label) ->
        ChoiceChip(label, value == selected, Modifier.padding(top = 10.dp).fillMaxWidth()) { onSelect(value) }
    }
    Row(Modifier.padding(top = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { (value, label) ->
            ChoiceChip(label, value == selected, Modifier.weight(1f)) { onSelect(value) }
        }
    }
}
