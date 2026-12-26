package com.ald.sakuai.ui.settings

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.ald.sakuai.ui.lock.AppLock
import java.time.LocalDate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.ald.sakuai.domain.model.Accent
import com.ald.sakuai.domain.model.ThemeMode
import com.ald.sakuai.ui.theme.paletteOf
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
    /** What happened to the last backup or restore; null when nothing yet. */
    backupStatus: String? = null,
    onBackup: (Uri) -> Unit = {},
    onRestore: (Uri) -> Unit = {},
) {
    ScreenScaffold(
        footer = {
            QuietButton("Kembalikan ke saran otomatis", onReset)
            Text(
                "Saku AI ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                Modifier.padding(top = 10.dp), color = Saku.TextFaint, fontSize = 12.sp,
            )
            Text(
                "rntrn · PT Ruang Nalar Teknologi",
                Modifier.padding(top = 2.dp), color = Saku.TextFaint, fontSize = 12.sp,
            )
        },
    ) {
        TopBar("", R.drawable.ic_back, onBack)
        Heading("Pengaturan", "Tampilan langsung berubah; sisanya berlaku mulai pesan berikutnya.")

        Text("Tampilan", Modifier.padding(top = 22.dp), color = Saku.Lavender, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
        Choices(
            "Tema",
            "Ikuti HP memakai mode gelap/terang Android. Ikuti jam: gelap dari 18.00 sampai 06.00.",
            ThemeMode.entries.map { it to it.label },
            settings.theme,
        ) { onChange(settings.copy(theme = it)) }

        Text("Warna aksen", Modifier.padding(top = 22.dp), fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(
            "Untuk tombol, gelembung pesan Anda, dan sorotan.",
            Modifier.padding(top = 4.dp), color = Saku.TextMuted, fontSize = 12.sp, lineHeight = 17.sp,
        )
        Row(Modifier.padding(top = 12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Accent.entries.forEach { accent ->
                Swatch(accent, accent == settings.accent) { onChange(settings.copy(accent = accent)) }
            }
        }

        Text("Model & suara", Modifier.padding(top = 30.dp), color = Saku.Lavender, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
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
            "Baca halaman web",
            "Nyalakan hanya bila Anda mau menempelkan tautan atau mencari berita di Chat. " +
                "Saat dipakai, permintaan dikirim langsung dari HP ke situs itu (dan Google News untuk cari berita), " +
                "jadi situs itu tahu HP Anda membukanya — berbeda dari chat yang selalu offline.",
            listOf(false to "Mati", true to "Nyala"),
            settings.webBrowsing,
        ) { onChange(settings.copy(webBrowsing = it)) }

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

        PrivacySection(settings, onChange, backupStatus, onBackup, onRestore)
    }
}

@Composable
private fun PrivacySection(
    settings: Settings,
    onChange: (Settings) -> Unit,
    backupStatus: String?,
    onBackup: (Uri) -> Unit,
    onRestore: (Uri) -> Unit,
) {
    val context = LocalContext.current
    var lockNote by remember { mutableStateOf<String?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(onBackup) }
    // Some file apps label .json files as plain bytes or text.
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(onRestore) }

    Text("Privasi & data", Modifier.padding(top = 30.dp), color = Saku.Lavender, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
    Choices(
        "Kunci aplikasi",
        "Minta sidik jari, wajah, atau kunci layar HP saat Saku AI dibuka, dan lagi setelah 30 detik ditinggal.",
        listOf(false to "Mati", true to "Nyala"),
        settings.appLock,
    ) { on ->
        lockNote = null
        when {
            !on -> onChange(settings.copy(appLock = false))
            !AppLock.available(context) -> lockNote = "Pasang dulu kunci layar (PIN, pola, atau sandi) di Pengaturan HP."
            else -> (context as? Activity)?.let { activity ->
                // Checked once now, so the lock is never turned on with a way in that does not work.
                AppLock.authenticate(
                    activity, "Nyalakan kunci Saku AI",
                    onSuccess = { onChange(settings.copy(appLock = true)) },
                    onFailure = { lockNote = it },
                )
            }
        }
    }
    lockNote?.let { Text(it, Modifier.padding(top = 8.dp), color = Saku.Coral, fontSize = 12.sp) }

    Text("Cadangan riwayat chat", Modifier.padding(top = 22.dp), fontSize = 15.sp, fontWeight = FontWeight.Bold)
    Text(
        "Simpan semua percakapan ke satu file (di HP, kartu memori, atau Drive lewat pemilih file), " +
            "lalu pulihkan di HP baru. Memulihkan hanya menambah chat yang belum ada.",
        Modifier.padding(top = 4.dp), color = Saku.TextMuted, fontSize = 12.sp, lineHeight = 17.sp,
    )
    Row(Modifier.padding(top = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoiceChip("Cadangkan", false, Modifier.weight(1f)) { save.launch("saku-ai-cadangan-${LocalDate.now()}.json") }
        ChoiceChip("Pulihkan", false, Modifier.weight(1f)) {
            open.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
        }
    }
    backupStatus?.let {
        val failed = it.startsWith("Gagal")
        Text(it, Modifier.padding(top = 8.dp), color = if (failed) Saku.Coral else Saku.TextSoft, fontSize = 12.sp)
    }
}

/** A round color sample; the chosen one gets a ring and a check. */
@Composable
private fun Swatch(accent: Accent, selected: Boolean, onClick: () -> Unit) {
    val color = paletteOf(Saku.palette.dark, accent).accent
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(48.dp).clip(CircleShape)
                .border(2.dp, if (selected) Saku.Text else Color.Transparent, CircleShape)
                .padding(4.dp).clip(CircleShape).background(color)
                .clickable(role = Role.RadioButton, onClick = onClick)
                .semantics { contentDescription = "Aksen ${accent.label}" },
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Text("✓", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
        Text(
            accent.label, Modifier.padding(top = 4.dp),
            color = if (selected) Saku.Text else Saku.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
        )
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
