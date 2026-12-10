package com.ald.sakuai.domain

import com.ald.sakuai.domain.model.ChipClass
import com.ald.sakuai.domain.model.ChipInfo

/** Phones report a code ("MT6835"), a marketing name, or nothing useful at all. */
private fun key(text: String) = text.lowercase().filter(Char::isLetterOrDigit)

/** The chip from the catalog that [socModel] names, or null. */
fun matchChip(socModel: String, chips: List<ChipInfo>): ChipInfo? {
    val wanted = key(socModel)
    if (wanted.isEmpty() || wanted == "unknown") return null
    return chips.firstOrNull { chip ->
        chip.codes.any { key(it) == wanted } || key(chip.name) == wanted
    } ?: chips.firstOrNull { chip ->
        // "Dimensity 6080 5G" or "Qualcomm Snapdragon 8 Gen 3" still name a chip we know.
        key(chip.name).length >= 6 && wanted.contains(key(chip.name))
    }
}

private val brands = listOf(
    "mediatek" to "MediaTek", "mt" to "MediaTek",
    "qualcomm" to "Snapdragon", "snapdragon" to "Snapdragon", "sm" to "Snapdragon",
    "samsung" to "Exynos", "exynos" to "Exynos",
    "google" to "Google", "unisoc" to "Lain", "spreadtrum" to "Lain",
)

/**
 * A safe guess for a chip the catalog does not know. The bandwidth is deliberately
 * on the low side, so the app suggests a model that is too small rather than too slow.
 */
fun estimateChip(socModel: String, socManufacturer: String, maxFrequencyKhz: Long, ramGb: Int): ChipInfo {
    val text = key("$socManufacturer $socModel")
    val brand = brands.firstOrNull { text.startsWith(key(it.first)) || text.contains(key(it.first)) }?.second ?: "Lain"
    // Flagship chips pair a fast core with plenty of memory; one on its own is not enough.
    val flagship = maxFrequencyKhz >= 2_800_000 && ramGb >= 8
    return ChipInfo(
        name = socModel.takeIf { it.isNotBlank() && key(it) != "unknown" } ?: "",
        brand = brand,
        chipClass = if (flagship) ChipClass.FLAGSHIP else ChipClass.MID,
        bandwidthGbs = if (flagship) 50.0 else if (ramGb >= 8) 17.1 else 12.8,
    )
}
