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
)

enum class ChipClass { MID, FLAGSHIP }

@Serializable
data class ChipInfo(
    val name: String,
    val brand: String,
    val chipClass: ChipClass,
    val bandwidthGbs: Double,
)

data class DeviceProfile(
    val deviceName: String,
    val chipBrand: String,
    val chipName: String,
    val chipClass: ChipClass,
    val bandwidthGbs: Double,
    val ramGb: Int,
)

/** Cocok / Berat / Tidak muat. */
enum class Fit { GOOD, HEAVY, TOO_BIG }
