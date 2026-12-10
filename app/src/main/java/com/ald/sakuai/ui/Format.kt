package com.ald.sakuai.ui

import com.ald.sakuai.domain.model.Fit
import com.ald.sakuai.ui.theme.Saku
import java.util.Locale
import kotlin.math.roundToInt

private val indonesian = Locale.forLanguageTag("id-ID")

fun gb(value: Double): String = String.format(indonesian, "%.1f GB", value)

fun speed(value: Double): String = "± ${value.roundToInt()} tok/s"

fun Fit.label() = when (this) {
    Fit.GOOD -> "Cocok"
    Fit.HEAVY -> "Berat"
    Fit.TOO_BIG -> "Tidak muat"
}

fun Fit.color() = when (this) {
    Fit.GOOD -> Saku.Green
    Fit.HEAVY -> Saku.Amber
    Fit.TOO_BIG -> Saku.Coral
}
