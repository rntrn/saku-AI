package com.ald.sakuai.ui

import androidx.lifecycle.ViewModel
import com.ald.sakuai.data.model.CatalogRepository
import com.ald.sakuai.data.settings.DeviceOverrides
import com.ald.sakuai.data.settings.Overrides
import com.ald.sakuai.device.DeviceScanner
import com.ald.sakuai.device.ModelAdvisor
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
    private val scanner: DeviceScanner,
    private val overrides: DeviceOverrides,
) : ViewModel() {

    private val _state = MutableStateFlow(stateFor(scanner.scan()))
    val state = _state.asStateFlow()

    /** Call when a setup screen appears: a measured speed may have arrived since. */
    fun refresh() {
        _state.value = stateFor(scanner.scan())
    }

    fun reset() {
        overrides.clear()
        refresh()
    }

    fun setBrand(brand: String) = correct { it.copy(chipBrand = brand) }

    fun setChipName(name: String) = correct { it.copy(chipName = name) }

    fun setRam(ramGb: Int) = correct { it.copy(ramGb = ramGb) }

    private fun correct(change: (Overrides) -> Overrides) {
        overrides.save(change(overrides.read()))
        refresh()
    }

    private fun stateFor(profile: DeviceProfile): SetupState {
        fun option(model: ModelInfo) =
            ModelOption(model, advisor.fit(model, profile), advisor.tokensPerSecond(model, profile))

        val best = advisor.recommend(profile, catalog.models)
        return SetupState(
            profile = profile,
            manual = overrides.read() != Overrides(),
            budgetGb = advisor.budgetGb(profile),
            aiClass = advisor.aiClass(profile),
            recommended = option(best),
            others = catalog.models.filter { it.id != best.id }.map(::option),
        )
    }
}
