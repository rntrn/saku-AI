package com.ald.sakuai.device

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Debug
import android.os.PowerManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Live numbers for the stats bar. */
class DeviceStats @Inject constructor(@ApplicationContext private val context: Context) {
    /** Memory used by this app, model included. */
    fun appRamGb(): Double = Debug.MemoryInfo().also(Debug::getMemoryInfo).totalPss / 1_048_576.0

    /** Android's own overheating level, 0 (none) to 6; many phones always report 0. */
    fun thermalStatus(): Int = context.getSystemService(PowerManager::class.java).currentThermalStatus

    /** Total RAM of the phone. */
    fun totalRamGb(): Double {
        val memory = ActivityManager.MemoryInfo()
        context.getSystemService(ActivityManager::class.java).getMemoryInfo(memory)
        return memory.totalMem / 1_073_741_824.0
    }

    /** Battery temperature; Android does not give apps the CPU temperature. */
    fun batteryCelsius(): Double? {
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)?.takeIf { it > 0 }?.div(10.0)
    }
}
