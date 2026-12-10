package com.ald.sakuai.ui.scan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ald.sakuai.R
import com.ald.sakuai.ui.SetupState
import com.ald.sakuai.ui.components.Badge
import com.ald.sakuai.ui.components.ChoiceChip
import com.ald.sakuai.ui.components.Heading
import com.ald.sakuai.ui.components.PrimaryButton
import com.ald.sakuai.ui.components.ScreenScaffold
import com.ald.sakuai.ui.components.StatTile
import com.ald.sakuai.ui.components.TopBar
import com.ald.sakuai.ui.theme.Saku
import kotlin.math.roundToInt

private val classNames = listOf("Dasar", "Cukup", "Menengah", "Tinggi", "Sangat tinggi")

@Composable
fun DeviceScanScreen(
    state: SetupState,
    onBack: () -> Unit,
    onBrand: (String) -> Unit,
    onChipName: (String) -> Unit,
    onRam: (Int) -> Unit,
    onReset: () -> Unit,
    onNext: () -> Unit,
) {
    val profile = state.profile
    ScreenScaffold(footer = { PrimaryButton("Lihat usulan model", onClick = onNext) }) {
        TopBar("Langkah 1 dari 3", R.drawable.ic_back, onBack)
        Heading("Kenali HP Anda", "Chip dan RAM menentukan seberapa besar AI yang bisa jalan.")

        val shape = RoundedCornerShape(20.dp)
        Column(
            Modifier.padding(top = 14.dp).fillMaxWidth().clip(shape).background(Saku.Card)
                .border(1.dp, Saku.Line, shape).padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_phone), contentDescription = null, tint = Saku.Cyan)
                Text(profile.deviceName, Modifier.weight(1f).padding(start = 10.dp), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                when {
                    state.manual -> Badge("Manual", Saku.Lavender)
                    profile.recognised -> Badge("Terdeteksi", Saku.Green)
                    else -> Badge("Perkiraan", Saku.Amber)
                }
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("CHIP", profile.chipName.ifBlank { "?" }, Modifier.weight(1f))
                StatTile("RAM", "${profile.ramGb} GB", Modifier.weight(1f))
            }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("JATAH UNTUK AI", "± ${state.budgetGb} GB", Modifier.weight(1f))
                StatTile("SISA PENYIMPANAN", "${profile.storageFreeGb.roundToInt()} GB", Modifier.weight(1f))
            }
            if (!profile.recognised && !state.manual) {
                Text(
                    "Chip ini belum ada di daftar, jadi angkanya perkiraan aman. Isi manual di bawah bila tahu serinya.",
                    Modifier.padding(top = 10.dp), color = Saku.Amber, fontSize = 12.sp, lineHeight = 17.sp,
                )
            }
            if (profile.measuredGbs != null) {
                Text(
                    "Kecepatan di bawah memakai hasil ukur nyata dari HP ini, bukan perkiraan.",
                    Modifier.padding(top = 10.dp), color = Saku.Green, fontSize = 12.sp, lineHeight = 17.sp,
                )
            }
            Row(Modifier.padding(top = 14.dp)) {
                Text("Kelas AI", Modifier.weight(1f), color = Saku.TextMuted, fontSize = 13.sp)
                Text(classNames[state.aiClass - 1], fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(5) { index ->
                    Box(
                        Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                            .background(if (index < state.aiClass) Saku.Cyan else Saku.Line),
                    )
                }
            }
        }

        Text(
            "SALAH DETEKSI? ISI MANUAL", Modifier.padding(top = 16.dp).fillMaxWidth(),
            color = Saku.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )

        Label("Merek chip")
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("MediaTek" to 1.2f, "Snapdragon" to 1.5f, "Exynos" to 1f, "Lain" to 0.7f).forEach { (brand, width) ->
                ChoiceChip(brand, profile.chipBrand == brand, Modifier.weight(width)) { onBrand(brand) }
            }
        }

        Label("Seri chip")
        OutlinedTextField(
            value = profile.chipName,
            onValueChange = onChipName,
            modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
            placeholder = { Text("mis. Snapdragon 7s Gen 3") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Saku.Card,
                focusedContainerColor = Saku.Card,
                unfocusedBorderColor = Saku.Line,
            ),
        )

        Label("RAM")
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(4, 6, 8, 12, 16).forEach { ram ->
                ChoiceChip(if (ram == 16) "16+ GB" else "$ram GB", profile.ramGb == ram, Modifier.weight(1f)) { onRam(ram) }
            }
        }
        if (state.manual) {
            TextButton(onClick = onReset) { Text("Kembali ke hasil deteksi", color = Saku.Lavender) }
        }
    }
}

@Composable
private fun Label(text: String) =
    Text(text, Modifier.padding(top = 12.dp), color = Saku.TextSoft, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
