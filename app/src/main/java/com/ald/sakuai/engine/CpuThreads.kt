package com.ald.sakuai.engine

import java.io.File

/** Number of threads to write with: the fast cores only, because slow cores hold the others back. */
object CpuThreads {
    fun recommended(maxFrequencies: List<Long>, coreCount: Int): Int {
        val slowest = maxFrequencies.minOrNull()
        val fast = if (slowest == null) 0 else maxFrequencies.count { it > slowest }
        return (if (fast > 0) fast else coreCount / 2).coerceIn(2, 8)
    }

    fun detect(): Int {
        val cores = Runtime.getRuntime().availableProcessors()
        val frequencies = (0 until cores).mapNotNull { core ->
            runCatching {
                File("/sys/devices/system/cpu/cpu$core/cpufreq/cpuinfo_max_freq").readText().trim().toLong()
            }.getOrNull()
        }
        return recommended(frequencies, cores)
    }
}
