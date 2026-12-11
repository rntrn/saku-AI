package com.ald.sakuai.ui.models

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ald.sakuai.R
import com.ald.sakuai.domain.InstalledModel
import com.ald.sakuai.domain.model.Fit
import com.ald.sakuai.domain.model.ModelInfo
import com.ald.sakuai.ui.ModelOption
import com.ald.sakuai.ui.color
import com.ald.sakuai.ui.components.Badge
import com.ald.sakuai.ui.components.Heading
import com.ald.sakuai.ui.components.PrimaryButton
import com.ald.sakuai.ui.components.ScreenScaffold
import com.ald.sakuai.ui.components.TopBar
import com.ald.sakuai.ui.label
import com.ald.sakuai.ui.speed
import com.ald.sakuai.ui.theme.Saku

@Composable
fun ModelManagerScreen(
    state: ModelsState,
    options: List<ModelOption>,
    onBack: () -> Unit,
    onUse: (InstalledModel) -> Unit,
    onDelete: (InstalledModel) -> Unit,
    onDeleteCopies: (InstalledModel) -> Unit,
    onDownload: (ModelInfo, Boolean) -> Unit,
    onDownloadPhoto: (ModelInfo) -> Unit,
    onCancel: () -> Unit,
    onImport: (android.net.Uri) -> Unit,
    onChat: () -> Unit,
    onEngineTest: () -> Unit,
) {
    var toDelete by remember { mutableStateOf<InstalledModel?>(null) }
    var toDownload by remember { mutableStateOf<ModelInfo?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(onImport) }

    ScreenScaffold(footer = { if (state.active != null) PrimaryButton("Mulai chat", onClick = onChat) }) {
        TopBar("", R.drawable.ic_back, onBack)
        Heading(
            "Model",
            when (state.installed.size) {
                0 -> "Belum ada model di HP."
                1 -> "1 model sudah ada di HP, tidak perlu diunduh lagi."
                else -> "${state.installed.size} model di HP. Pilih yang dipakai untuk chat."
            },
        )
        state.message?.let { Text(it, Modifier.padding(top = 8.dp), color = Saku.Amber, fontSize = 13.sp) }

        Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.download?.let { DownloadCard(it, onCancel) }
            state.installed.forEach { model ->
                InstalledCard(
                    state, model,
                    onUse = { onUse(model) },
                    onDelete = { toDelete = model },
                    onDeleteCopies = { onDeleteCopies(model) },
                    onDownloadPhoto = onDownloadPhoto,
                )
            }
            if (!state.canReadDownloads) ScanDownloadsCard()
        }

        val missing = options.filter { state.find(it.model) == null && state.download?.model?.id != it.model.id }
        if (missing.isNotEmpty()) {
            Text(
                "Bisa diunduh", Modifier.padding(top = 22.dp, bottom = 10.dp),
                color = Saku.TextSoft, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                missing.forEach { option ->
                    CatalogCard(option, canDownload = state.download == null) {
                        if (state.active == null) onDownload(option.model, false) else toDownload = option.model
                    }
                }
            }
        }

        TextButton(onClick = { picker.launch(arrayOf("*/*")) }, Modifier.padding(top = 14.dp)) {
            Text("+ Tambah file lain (disalin ke aplikasi)", color = Saku.Lavender)
        }
        TextButton(onClick = onEngineTest) { Text("Uji mesin (pengembangan)", color = Saku.TextFaint) }
    }

    toDelete?.let { model ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Hapus ${state.name(model)}?") },
            text = {
                Text(
                    "${gbOf(model.bytes + model.wastedBytes)} akan dikosongkan." +
                        (if (model.shared) " File di folder Download juga ikut dihapus." else "") +
                        " Untuk memakainya lagi, model harus diunduh ulang.",
                )
            },
            confirmButton = {
                TextButton(onClick = { onDelete(model); toDelete = null }) { Text("Hapus", color = Saku.Coral) }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Batal") } },
        )
    }
    toDownload?.let { model ->
        AddOrReplaceDialog(state, model, onDownload = { onDownload(model, it) }) { toDownload = null }
    }
}

@Composable
private fun InstalledCard(
    state: ModelsState,
    model: InstalledModel,
    onUse: () -> Unit,
    onDelete: () -> Unit,
    onDeleteCopies: () -> Unit,
    onDownloadPhoto: (ModelInfo) -> Unit,
) {
    val active = model.file.absolutePath == state.activePath
    val photoPart = state.catalog.firstOrNull { it.bytes == model.bytes && it.id in state.photoMissing }
    SakuCard(if (active) Saku.Green else Saku.Line) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(state.name(model), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                val place = if (model.shared) "di folder Download" else "di aplikasi"
                Text("${gbOf(model.bytes)} · $place", color = Saku.TextMuted, fontSize = 12.sp)
            }
            if (active) Badge("Aktif", Saku.Green)
        }
        if (model.copies.isNotEmpty()) {
            Text(
                "Ada salinan ganda yang memakan ${gbOf(model.wastedBytes)}.",
                Modifier.padding(top = 8.dp), color = Saku.Amber, fontSize = 12.sp,
            )
        }
        if (photoPart != null) {
            TextButton(onClick = { onDownloadPhoto(photoPart) }, enabled = state.download == null) {
                Text("Unduh bagian foto (${gbOf(photoPart.mmprojBytes ?: 0L)})", color = Saku.Cyan)
            }
        }
        Row {
            if (!active) TextButton(onClick = onUse) { Text("Pakai", color = Saku.Lavender) }
            if (model.copies.isNotEmpty()) {
                TextButton(onClick = onDeleteCopies) { Text("Hapus salinan", color = Saku.Amber) }
            }
            TextButton(onClick = onDelete) { Text("Hapus", color = Saku.Coral) }
        }
    }
}

@Composable
private fun CatalogCard(option: ModelOption, canDownload: Boolean, onDownload: () -> Unit) {
    val model = option.model
    SakuCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(model.name, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${model.bytes?.let(::gbOf)} · ${speed(option.tokensPerSecond)}",
                    color = Saku.TextMuted, fontSize = 12.sp,
                )
            }
            Badge(option.fit.label(), option.fit.color())
            if (option.fit != Fit.TOO_BIG) {
                TextButton(onClick = onDownload, enabled = canDownload) { Text("Unduh") }
            }
        }
    }
}
