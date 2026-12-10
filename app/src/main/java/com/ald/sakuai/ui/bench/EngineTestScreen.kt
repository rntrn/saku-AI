package com.ald.sakuai.ui.bench

import android.content.ClipData
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ald.sakuai.R
import com.ald.sakuai.ui.components.ChoiceChip
import com.ald.sakuai.ui.components.Heading
import com.ald.sakuai.ui.components.PrimaryButton
import com.ald.sakuai.ui.components.QuietButton
import com.ald.sakuai.ui.components.ScreenScaffold
import com.ald.sakuai.ui.components.TopBar
import com.ald.sakuai.ui.theme.Saku
import java.io.File
import kotlinx.coroutines.launch

@Composable
fun EngineTestScreen(
    state: EngineTestState,
    onBack: () -> Unit,
    onImport: (android.net.Uri) -> Unit,
    onSelect: (File) -> Unit,
    onThreads: (Int) -> Unit,
    onPrompt: (String) -> Unit,
    onRun: () -> Unit,
    onStop: () -> Unit,
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(onImport) }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    // Keep the screen on while measuring: Android slows the CPU down when it is off.
    val view = LocalView.current
    DisposableEffect(state.busy) {
        view.keepScreenOn = state.busy
        onDispose { view.keepScreenOn = false }
    }

    ScreenScaffold(
        footer = {
            if (state.busy) {
                QuietButton("Stop", onStop)
            } else if (state.selected != null) {
                PrimaryButton("Jalankan uji", onClick = onRun)
            } else {
                PrimaryButton("Pilih file GGUF") { picker.launch(arrayOf("*/*")) }
            }
        },
    ) {
        TopBar("", R.drawable.ic_back, onBack)
        Heading("Uji mesin", "Pilih file model dari HP. File yang dipilih juga dipakai Chat.")

        Label("File model")
        if (state.files.isEmpty()) {
            Text("Belum ada. Unduh file .gguf, lalu pilih di sini.", color = Saku.TextMuted, fontSize = 13.sp)
        }
        state.files.forEach { file ->
            ChoiceChip(file.name, file == state.selected, Modifier.fillMaxWidth().padding(top = 8.dp)) { onSelect(file) }
        }
        TextButton(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !state.busy) { Text("+ Tambah file") }

        Label("Thread CPU")
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(2, 4, 6, 8).forEach { count ->
                ChoiceChip("$count", state.threads == count, Modifier.weight(1f)) { onThreads(count) }
            }
        }

        Label("Pertanyaan")
        OutlinedTextField(state.prompt, onPrompt, Modifier.padding(top = 8.dp).fillMaxWidth(), enabled = !state.busy)

        if (state.status.isNotEmpty()) {
            Text(state.status, Modifier.padding(top = 16.dp), color = Saku.Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        if (state.answer.isNotEmpty()) {
            Text(state.answer, Modifier.padding(top = 8.dp), fontSize = 15.sp, lineHeight = 22.sp)
        }
        state.report?.let { report ->
            TextButton(onClick = { scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("benchmark", report))) } }) {
                Text("Salin hasil ukur")
            }
        }
    }
}

@Composable
private fun Label(text: String) =
    Text(text, Modifier.padding(top = 16.dp), color = Saku.TextSoft, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
