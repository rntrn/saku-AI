package com.ald.sakuai.domain.model

import kotlinx.serialization.Serializable

/** One catalog entry from assets/models.json. */
@Serializable
data class ModelInfo(
    val id: String,
    val name: String,
    val vendor: String,
    val family: String,
    val sizeGb: Double? = null,
    val ramGb: Double? = null,
    /** Estimated weights read per token; drives the speed estimate. */
    val readGb: Double,
    val abilities: List<String>,
    val chatTemplate: String,
    val file: String? = null,
    /** Exact size of [file]; also how a copy already on the phone is recognized. */
    val bytes: Long? = null,
    val url: String? = null,
    val sha256: String? = null,
    /** Vision encoder for models with "image" in [abilities]; null when the model is text-only. */
    val mmprojFile: String? = null,
    val mmprojBytes: Long? = null,
    val mmprojUrl: String? = null,
    val mmprojSha256: String? = null,
) {
    /** This model's own fields replaced by its vision encoder's, to download/verify it the same way. */
    fun asMmproj(): ModelInfo = copy(file = mmprojFile, bytes = mmprojBytes, url = mmprojUrl, sha256 = mmprojSha256)
}

enum class ChipClass { MID, FLAGSHIP }

@Serializable
data class ChipInfo(
    val name: String,
    val brand: String,
    val chipClass: ChipClass,
    val bandwidthGbs: Double,
    /** What Build.SOC_MODEL reports for this chip, e.g. "MT6835". */
    val codes: List<String> = emptyList(),
)

data class DeviceProfile(
    val deviceName: String,
    val chipBrand: String,
    val chipName: String,
    val chipClass: ChipClass,
    val bandwidthGbs: Double,
    val ramGb: Int,
    val storageFreeGb: Double = 0.0,
    /** False when the chip is not in the catalog, so the numbers are a guess. */
    val recognised: Boolean = true,
    /**
     * Writing speed actually measured on this phone, as GB of weights read per second.
     * Replaces the estimate from [bandwidthGbs] once a model has really run.
     */
    val measuredGbs: Double? = null,
)

/** Cocok / Berat / Tidak muat. */
enum class Fit { GOOD, HEAVY, TOO_BIG }
