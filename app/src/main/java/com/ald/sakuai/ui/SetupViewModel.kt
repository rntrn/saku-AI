package com.ald.sakuai.ui

import androidx.lifecycle.ViewModel
import com.ald.sakuai.data.model.CatalogRepository
import com.ald.sakuai.device.ModelAdvisor
import com.ald.sakuai.domain.model.ChipClass
import com.ald.sakuai.domain.model.DeviceProfile
import com.ald.sakuai.domain.model.Fit
import com.ald.sakuai.domain.model.ModelInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ModelOption(val model: ModelInfo, val fit: Fit, val tokensPerSecond: Double)

data class SetupState(
    val profile: DeviceProfile,
    val manual: Boolean,
    val budgetGb: Int,
    val aiClass: Int,
    val recommended: ModelOption,
    val others: List<ModelOption>,
)

/**
 * The phone profile behind the suggestion, shared by the setup and model screens.
 * The phone is still a fixed sample; the real scan is Fase 4.
 */
@HiltViewModel
class SetupViewModel @Inject constructor(
    private val catalog: CatalogRepository,
    private val advisor: ModelAdvisor,
) : ViewModel() {

    private val sample = DeviceProfile("Tecno Pova 6 Pro", "MediaTek", "Dimensity 6080", ChipClass.MID, 17.1, 12)

    private val _state = MutableStateFlow(stateFor(sample, manual = false))
    val state = _state.asStateFlow()

    fun setBrand(brand: String) = changeProfile(_state.value.profile.copy(chipBrand = brand))

    fun setChipName(name: String) {
        val known = catalog.chipsets.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
        val profile = _state.value.profile
        changeProfile(
            profile.copy(
                chipName = name,
                chipBrand = known?.brand ?: profile.chipBrand,
                // Unknown chips are treated as mid-range so the suggestion stays safe.
                chipClass = known?.chipClass ?: ChipClass.MID,
                bandwidthGbs = known?.bandwidthGbs ?: sample.bandwidthGbs,
            ),
        )
    }

    fun setRam(ramGb: Int) = changeProfile(_state.value.profile.copy(ramGb = ramGb))

    private fun changeProfile(profile: DeviceProfile) {
        _state.value = stateFor(profile, manual = true)
    }

    private fun stateFor(profile: DeviceProfile, manual: Boolean): SetupState {
        fun option(model: ModelInfo) =
            ModelOption(model, advisor.fit(model, profile), advisor.tokensPerSecond(model, profile))

        val best = advisor.recommend(profile, catalog.models)
        return SetupState(
            profile = profile,
            manual = manual,
            budgetGb = advisor.budgetGb(profile),
            aiClass = advisor.aiClass(profile),
            recommended = option(best),
            others = catalog.models.filter { it.id != best.id }.map(::option),
        )
    }
}
