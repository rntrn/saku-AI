package com.ald.sakuai.device

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.ald.sakuai.data.model.CatalogRepository
import com.ald.sakuai.data.settings.DeviceOverrides
import com.ald.sakuai.domain.estimateChip
import com.ald.sakuai.domain.matchChip
import com.ald.sakuai.domain.model.ChipInfo
import com.ald.sakuai.domain.model.DeviceProfile
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Reads what the phone says about itself. Nothing here leaves the device. */
@Singleton
class DeviceScanner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val catalog: CatalogRepository,
    private val overrides: DeviceOverrides,
) {
    fun scan(): DeviceProfile {
        val saved = overrides.read()
        val ramGb = saved.ramGb ?: roundedRamGb()
        val socModel = property(Build.SOC_MODEL)
        // The user's own correction wins: they can see the phone, the app can only guess.
        val chip = saved.chipName?.let { named(it, saved.chipBrand) }
            ?: matchChip(socModel, catalog.chipsets)
            ?: estimateChip(socModel, property(Build.SOC_MANUFACTURER), maxFrequencyKhz(), ramGb)

        return DeviceProfile(
            deviceName = "${Build.MANUFACTURER.replaceFirstChar(Char::uppercase)} ${Build.MODEL}".trim(),
            chipBrand = chip.brand,
            chipName = chip.name,
            chipClass = chip.chipClass,
            bandwidthGbs = chip.bandwidthGbs,
            ramGb = ramGb,
            storageFreeGb = freeStorageGb(),
            recognised = saved.chipName != null || matchChip(socModel, catalog.chipsets) != null,
            measuredGbs = overrides.measuredGbs(),
        )
    }

    /** A chip the user typed: use the catalog entry if we know it, else keep their words. */
    private fun named(name: String, brand: String?): ChipInfo {
        val known = matchChip(name, catalog.chipsets)
        if (known != null) return known
        return estimateChip(name, brand.orEmpty(), maxFrequencyKhz(), roundedRamGb()).copy(name = name)
    }

    /** Android reports slightly less RAM than the phone has; round up to what was advertised. */
    private fun roundedRamGb(): Int {
        val memory = ActivityManager.MemoryInfo()
        context.getSystemService(ActivityManager::class.java).getMemoryInfo(memory)
        val exact = memory.totalMem / 1_073_741_824.0
        return listOf(2, 3, 4, 6, 8, 12, 16, 24).firstOrNull { it >= exact - 0.35 } ?: 24
    }

    private fun freeStorageGb(): Double = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        stat.availableBytes / 1_000_000_000.0
    }.getOrDefault(0.0)

    private fun maxFrequencyKhz(): Long = (0 until Runtime.getRuntime().availableProcessors())
        .mapNotNull { core ->
            runCatching {
                File("/sys/devices/system/cpu/cpu$core/cpufreq/cpuinfo_max_freq").readText().trim().toLong()
            }.getOrNull()
        }
        .maxOrNull() ?: 0L

    private fun property(value: String?) = value.orEmpty().takeIf { it != Build.UNKNOWN }.orEmpty()
}
