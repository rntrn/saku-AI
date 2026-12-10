package com.ald.sakuai.device

import com.ald.sakuai.domain.model.ChipClass
import com.ald.sakuai.domain.model.DeviceProfile
import com.ald.sakuai.domain.model.Fit
import com.ald.sakuai.domain.model.ModelInfo
import javax.inject.Inject

/**
 * Pure Kotlin. The recommendation follows the "tabel saran awal" in the technical design;
 * the 50% RAM / 3 tok/s rule is only used for the fit label.
 * All speeds are estimates until measured on a real phone (Fase 2).
 */
class ModelAdvisor @Inject constructor() {

    fun recommendedId(profile: DeviceProfile): String {
        val flagship = profile.chipClass == ChipClass.FLAGSHIP
        return when {
            profile.ramGb < 6 -> "qwen3.5-0.8b-q4"
            profile.ramGb < 8 -> "qwen3.5-2b-q4"
            profile.ramGb < 12 -> if (flagship) "qwen3.5-4b-q4" else "qwen3.5-2b-q4"
            else -> if (flagship) "qwen3.5-9b-q4" else "qwen3.5-4b-q4"
        }
    }

    fun recommend(profile: DeviceProfile, catalog: List<ModelInfo>): ModelInfo {
        val id = recommendedId(profile)
        return catalog.first { it.id == id }
    }

    fun tokensPerSecond(model: ModelInfo, profile: DeviceProfile): Double {
        val gbPerSecond = profile.measuredGbs ?: (profile.bandwidthGbs * EFFECTIVE_BANDWIDTH)
        return gbPerSecond / model.readGb
    }

    fun budgetGb(profile: DeviceProfile): Int = profile.ramGb / 2

    fun fit(model: ModelInfo, profile: DeviceProfile): Fit {
        // Gemma RAM use is unknown until Fase 0; fall back to the weights read per token.
        val ram = model.ramGb ?: model.readGb
        return when {
            ram > profile.ramGb * MAX_RAM_SHARE -> Fit.TOO_BIG
            ram > profile.ramGb * 0.5 || tokensPerSecond(model, profile) < MIN_TOKENS -> Fit.HEAVY
            else -> Fit.GOOD
        }
    }

    /** "Kelas AI" bar, 1..5. */
    fun aiClass(profile: DeviceProfile): Int =
        if (profile.chipClass == ChipClass.FLAGSHIP) {
            if (profile.ramGb >= 12) 5 else 4
        } else {
            when {
                profile.ramGb >= 12 -> 3
                profile.ramGb >= 8 -> 2
                else -> 1
            }
        }

    private companion object {
        const val EFFECTIVE_BANDWIDTH = 0.65 // 17 GB/s -> about 11 GB/s
        const val MAX_RAM_SHARE = 0.65
        const val MIN_TOKENS = 3.0
    }
}
