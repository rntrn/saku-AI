package com.ald.sakuai.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ald.sakuai.R
import com.ald.sakuai.ui.components.Heading
import com.ald.sakuai.ui.components.ScreenScaffold
import com.ald.sakuai.ui.components.StatTile
import com.ald.sakuai.ui.components.TopBar
import com.ald.sakuai.ui.theme.Saku

/** Placeholder; the controls and DataStore arrive in Fase 5. */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    ScreenScaffold {
        TopBar("", R.drawable.ic_back, onBack)
        Heading("Pengaturan", "Pengaturan bisa diubah mulai Fase 5.")
        Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("THREAD CPU", "PANJANG KONTEKS", "TEMPERATURE", "BATAS SUHU").forEach {
                StatTile(it, "Otomatis", Modifier.fillMaxWidth(), Saku.Card)
            }
        }
    }
}
