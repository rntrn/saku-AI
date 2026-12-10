package com.ald.sakuai.ui.models

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ald.sakuai.R
import com.ald.sakuai.ui.SetupState
import com.ald.sakuai.ui.components.Heading
import com.ald.sakuai.ui.components.ScreenScaffold
import com.ald.sakuai.ui.components.TopBar

/** Read-only list for now; download, activate and delete arrive in Fase 4. */
@Composable
fun ModelManagerScreen(state: SetupState, onBack: () -> Unit) {
    ScreenScaffold {
        TopBar("", R.drawable.ic_back, onBack)
        Heading("Model", "Unduh, aktifkan, dan hapus model akan tersedia di Fase 4.")
        Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            (listOf(state.recommended) + state.others).forEach { ModelRow(it, state.recommended.tokensPerSecond) }
        }
    }
}
