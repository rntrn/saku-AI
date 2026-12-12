package com.ald.sakuai.ui.settings

import androidx.lifecycle.ViewModel
import com.ald.sakuai.data.settings.SettingsRepository
import com.ald.sakuai.device.DeviceStats
import com.ald.sakuai.domain.model.Settings
import com.ald.sakuai.engine.CpuThreads
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** What this phone can sensibly be offered. */
data class PhoneLimits(val automaticThreads: Int, val cores: Int, val ramGb: Double) {
    val threadChoices: List<Int> get() = listOf(2, 4, 6, 8).filter { it <= cores }

    /** 8K of context needs extra memory that smaller phones do not have to spare. */
    val contextChoices: List<Int> get() = if (ramGb >= 7.0) listOf(2048, 4096, 8192) else listOf(2048, 4096)
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    device: DeviceStats,
) : ViewModel() {
    val settings = repository.settings
    val limits = PhoneLimits(CpuThreads.detect(), Runtime.getRuntime().availableProcessors(), device.totalRamGb())

    fun save(settings: Settings) = repository.save(settings)

    /** Back to the automatic engine choices; the look and the lock the user picked stay. */
    fun reset() {
        val current = settings.value
        repository.save(Settings(theme = current.theme, accent = current.accent, appLock = current.appLock))
    }
}
